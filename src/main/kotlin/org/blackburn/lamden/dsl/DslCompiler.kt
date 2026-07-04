package org.blackburn.lamden.dsl

import org.blackburn.lamden.dsl.ast.*
import org.blackburn.lamden.treemodel.AbstractNode
import org.blackburn.lamden.treemodel.CollectionMergeStrategy
import org.blackburn.lamden.treemodel.Node
import org.blackburn.lamden.transform.PathExpr
import org.blackburn.lamden.transform.RuleSource
import org.blackburn.lamden.transform.Scope
import org.blackburn.lamden.transform.ScopeRoot
import org.blackburn.lamden.transform.TransformRule

internal class DslCompiler(private val registry: FunctionRegistry) {

    /**
     * Aliases visible at the current point of compilation, innermost last. Pushed when entering
     * a `from ... as alias { ... }` block and popped when leaving it again, so nested blocks see
     * every alias bound by an enclosing block, and siblings never see each other's aliases.
     */
    private val knownAliases = mutableListOf<String>()

    fun compile(statements: List<AstStatement>): List<TransformRule> {
        val result = mutableListOf<TransformRule>()
        // Flat-Zuweisungen werden für Rückwärts-Kompatibilität per groupRules verarbeitet.
        // CollectionBlöcke werden direkt kompiliert, in der Reihenfolge ihres Auftretens.
        val pending = mutableListOf<AstStatement.Assignment>()

        for (stmt in statements) {
            when (stmt) {
                is AstStatement.Assignment -> pending += stmt
                is AstStatement.CollectionBlock -> {
                    result += groupRules(pending)
                    pending.clear()
                    result += compileCollectionBlock(stmt)
                }
            }
        }
        result += groupRules(pending)
        return result
    }

    // -------------------------------------------------------------------------
    // Block-Syntax: direkte Kompilierung
    // -------------------------------------------------------------------------

    private fun compileCollectionBlock(block: AstStatement.CollectionBlock): TransformRule {
        val targetStep = PathExpr.CollectionStep(block.target.name, block.target.filter?.let { makeFilter(it) })
        return when (val src = block.source) {
            is AstBlockSource.Simple  -> compileSimpleCollectionBlock(targetStep, src, block.body)
            is AstBlockSource.FlatMap -> compileFlatMapCollectionBlock(targetStep, src, block.body)
        }
    }

    private fun compileSimpleCollectionBlock(
        targetStep: PathExpr.CollectionStep,
        src: AstBlockSource.Simple,
        body: List<AstStatement>
    ): TransformRule {
        // Die Source-Collection (inkl. ihres Filters) liegt außerhalb des neuen Alias-Scopes:
        // der Alias bindet erst innerhalb des Blockkörpers, nicht schon in seinem eigenen `from`.
        val sourcePath = compileCollectionSource(src.expr)

        val alias = src.alias
        if (alias != null) validateAliasDeclaration(alias)
        if (alias != null) knownAliases += alias
        try {
            val subRules = compile(body).toMutableList()
            return TransformRule(targetStep, RuleSource.Single(sourcePath), subRules, appendToTarget = true, alias = alias)
        } finally {
            if (alias != null) knownAliases.removeAt(knownAliases.lastIndex)
        }
    }

    /**
     * `.outer[*] as outer flatMap .inner[*] as inner { ... }`: the outer alias is pushed before
     * the inner collection (and its filter) are compiled, since the inner side may already
     * reference it (e.g. a predicate filter argument like `order.customerType`). The inner
     * alias is only pushed afterwards, and only for compiling the block body — filtering tests
     * candidates before they have a scope of their own, so `.field` inside the inner filter
     * always means "the candidate being tested", never the inner alias.
     *
     * Both aliases go through [validateAliasDeclaration] in outer-then-inner order, so the
     * generic shadowing check (`alias in knownAliases`) also catches an inner alias that
     * repeats the outer one — no separate special case needed.
     */
    private fun compileFlatMapCollectionBlock(
        targetStep: PathExpr.CollectionStep,
        src: AstBlockSource.FlatMap,
        body: List<AstStatement>
    ): TransformRule {
        val outerStep = PathExpr.CollectionStep(src.outer.name, src.outer.filter?.let { makeFilter(it) })

        val outerAlias = src.outerAlias
        if (outerAlias != null) validateAliasDeclaration(outerAlias)
        if (outerAlias != null) knownAliases += outerAlias
        try {
            val innerStep = PathExpr.CollectionStep(src.inner.name, src.inner.filter?.let { makeFilter(it) })

            val innerAlias = src.innerAlias
            if (innerAlias != null) validateAliasDeclaration(innerAlias)
            if (innerAlias != null) knownAliases += innerAlias
            try {
                val subRules = compile(body).toMutableList()
                val ruleSource = RuleSource.FlatMap(outerStep, outerAlias, innerStep, innerAlias)
                return TransformRule(targetStep, ruleSource, subRules, appendToTarget = true)
            } finally {
                if (innerAlias != null) knownAliases.removeAt(knownAliases.lastIndex)
            }
        } finally {
            if (outerAlias != null) knownAliases.removeAt(knownAliases.lastIndex)
        }
    }

    /**
     * Reservierte Alias-Namen: `root`/`parent` (Scope-Referenzen), Bool-Literale, und die
     * eingebauten Missing-Value-Konstrukte `required`/`optional`/`default` (auch wenn sie über
     * die [FunctionRegistry] nicht registrierbar sind, siehe [FunctionRegistry], soll ein Alias
     * gleichen Namens erst gar nicht möglich sein).
     */
    private val reservedAliasNames = setOf("root", "parent", "true", "false", "required", "optional", "default")

    private fun validateAliasDeclaration(alias: String) {
        if (alias in reservedAliasNames || registry.isRegistered(alias)) {
            error("Alias '$alias' ist reserviert und darf nicht als Alias verwendet werden")
        }
        if (alias in knownAliases) {
            error("Alias '$alias' verdeckt einen bereits gebundenen Alias aus einem äußeren Block (Shadowing ist nicht erlaubt)")
        }
    }

    private fun requireKnownAlias(name: String) {
        if (name !in knownAliases) error("Unbekannter Alias: '$name'")
    }

    // -------------------------------------------------------------------------
    // Flat-Zuweisung: Gruppierungs-Algorithmus (Rückwärts-Kompatibilität)
    // -------------------------------------------------------------------------

    private fun groupRules(assignments: List<AstStatement.Assignment>): List<TransformRule> {
        val result = mutableListOf<TransformRule>()

        // Leaf-Regeln: kein Collection-Step im Ziel
        assignments.filter { a -> a.target.none { it is AstStep.Collection } }
            .forEach { result += compileLeafAssignment(it) }

        // Collection-Regeln: erster Ziel-Step ist eine Collection
        assignments.filter { a -> a.target.first() is AstStep.Collection }
            .groupBy { a ->
                val tColl = a.target.first() as AstStep.Collection
                Pair(tColl.name to tColl.filter?.toString(), sourceCollKey(a.source))
            }
            .forEach { (key, group) ->
                val (nameFilter, _) = key
                val tColl = group.first().target.first() as AstStep.Collection

                val sourcePath = compileCollectionSource(group.first().source)

                val stripped = group.mapNotNull { a ->
                    val newTarget = a.target.drop(1)
                    val newSource = stripSourceCollection(a.source)
                    if (newTarget.isEmpty() || newSource == null) null
                    else AstStatement.Assignment(newTarget, newSource)
                }

                result += TransformRule(
                    target   = PathExpr.CollectionStep(tColl.name, tColl.filter?.let { makeFilter(it) }),
                    source   = RuleSource.Single(sourcePath),
                    subRules = if (stripped.isEmpty()) mutableListOf()
                               else groupRules(stripped).toMutableList()
                )
            }

        return result
    }

    private fun compileLeafAssignment(a: AstStatement.Assignment): TransformRule {
        val targetPath = compileEdgePath(a.target.map { it as AstStep.Edge })
        val targetDescription = "." + a.target.joinToString(".") { (it as AstStep.Edge).name }
        val source = compileLeafSource(a.source, targetDescription)
        return TransformRule(targetPath, source)
    }

    /** Wie [compileSource], aber mit Zielbeschreibung für `required(...)`-Fehlermeldungen. */
    private fun compileLeafSource(expr: AstExpr, targetDescription: String): RuleSource = when (expr) {
        is AstExpr.Required -> compileGuarded(RuleSource.Guarded.Mode.REQUIRED, expr.expr, null, targetDescription)
        is AstExpr.Optional -> compileGuarded(RuleSource.Guarded.Mode.OPTIONAL, expr.expr, null, targetDescription)
        is AstExpr.Default  -> compileGuarded(RuleSource.Guarded.Mode.DEFAULT, expr.expr, expr.fallback, targetDescription)
        else                -> compileSource(expr)
    }

    /**
     * Kompiliert das innere `expr` (und ggf. `fallback`) von `required`/`optional`/`default` über
     * [compileSource] — dieselbe Funktion, die auch gewöhnliche Leaf-Quellen kompiliert. Eine
     * Verschachtelung (`required(optional(...))`) fällt dabei automatisch auf compileSource's
     * generischen `else`-Zweig und wird dort mit einer klaren Fehlermeldung abgelehnt; es braucht
     * dafür keinen eigenen Sonderfall.
     */
    private fun compileGuarded(
        mode: RuleSource.Guarded.Mode,
        innerExpr: AstExpr,
        fallbackExpr: AstExpr?,
        targetDescription: String
    ): RuleSource.Guarded {
        val inner = compileSource(innerExpr)
        val fallback = fallbackExpr?.let { compileSource(it) }
        return RuleSource.Guarded(mode, inner, fallback, targetDescription, renderExpr(innerExpr))
    }

    // -------------------------------------------------------------------------
    // Quell-Ausdruck kompilieren
    // -------------------------------------------------------------------------

    private fun compileSource(expr: AstExpr): RuleSource = when (expr) {
        is AstExpr.Literal  -> RuleSource.Single(PathExpr.Literal(expr.value))
        is AstExpr.Path     -> RuleSource.Single(compilePath(expr))
        is AstExpr.FuncCall -> compileFuncCall(expr)
        else                -> error("Ungültiger Leaf-Source: $expr")
    }

    private fun compileFuncCall(func: AstExpr.FuncCall): RuleSource =
        if (func.args.size > 1) compileMultiArgFn(func)
        else                    peelFunctions(func)

    /** Mehrstellige Funktion: alle Argumente werden zu Pfaden kompiliert. */
    private fun compileMultiArgFn(func: AstExpr.FuncCall): RuleSource.Multi {
        val paths = func.args.map { compileSinglePathExpr(it) }
        return RuleSource.Multi(paths, registry.getMulti(func.name))
    }

    /** Pipeline einstelliger Funktionen: von außen nach innen schälen. */
    private fun peelFunctions(func: AstExpr.FuncCall): RuleSource.Single {
        val transforms = mutableListOf<(Any?) -> Any?>()
        var current: AstExpr = func
        while (true) {
            val fc = current as? AstExpr.FuncCall ?: break
            require(fc.args.size == 1) { "Nur einstellige Funktionen in Pipeline: '${fc.name}'" }
            transforms.add(registry.getSingle(fc.name))
            current = fc.args.single()
        }
        transforms.reverse()
        val basePath = compileSinglePathExpr(current)
        return RuleSource.Single(basePath, transforms)
    }

    private fun compileSinglePathExpr(expr: AstExpr): PathExpr = when (expr) {
        is AstExpr.Literal  -> PathExpr.Literal(expr.value)
        is AstExpr.Path     -> compilePath(expr)
        else -> error("Nur Pfade und Literale als Funktionsargumente zulässig: $expr")
    }

    // -------------------------------------------------------------------------
    // Hilfsmethoden (Pfad-Kompilierung, Gruppierung)
    // -------------------------------------------------------------------------

    private fun compileEdgePath(steps: List<AstStep.Edge>): PathExpr = when {
        steps.size == 1 -> PathExpr.EdgeStep(steps.single().name)
        else            -> PathExpr.Chain(steps.map { PathExpr.EdgeStep(it.name) })
    }

    private fun compileCollectionSource(source: AstExpr): PathExpr = when (source) {
        is AstExpr.Path -> {
            val step = source.steps.first { it is AstStep.Collection } as AstStep.Collection
            PathExpr.CollectionStep(step.name, step.filter?.let { makeFilter(it) })
        }
        is AstExpr.FuncCall -> compileCollectionSource(source.args.single())
        is AstExpr.Concat   -> {
            val parts = flattenConcat(source)
                .map { compileCollectionSource(it) as PathExpr.CollectionStep }
            PathExpr.CombinedStep(parts, CollectionMergeStrategy.Concat)
        }
        is AstExpr.Join -> {
            val left  = compileCollectionSource(source.left)  as PathExpr.CollectionStep
            val right = compileCollectionSource(source.right) as PathExpr.CollectionStep
            val strategy: CollectionMergeStrategy = when (source.key) {
                null    -> CollectionMergeStrategy.Auto
                "id"    -> CollectionMergeStrategy.ById
                "index" -> CollectionMergeStrategy.ByIndex
                else    -> CollectionMergeStrategy.ByKey { it.edge(source.key).value }
            }
            PathExpr.CombinedStep(listOf(left, right), strategy)
        }
        is AstExpr.Required -> compileCollectionSource(source.expr)
        is AstExpr.Optional -> compileCollectionSource(source.expr)
        is AstExpr.Default  -> compileCollectionSource(source.expr)
        else -> error("Kann Collection-Quelle nicht aus $source ableiten")
    }

    private fun stripSourceCollection(source: AstExpr): AstExpr? = when (source) {
        is AstExpr.Path -> {
            val idx = source.steps.indexOfFirst { it is AstStep.Collection }
            if (idx < 0) null else {
                val remaining = source.steps.drop(idx + 1)
                if (remaining.isEmpty()) null else AstExpr.Path(remaining, source.root)
            }
        }
        is AstExpr.FuncCall -> {
            if (source.args.size == 1) {
                stripSourceCollection(source.args.single())
                    ?.let { AstExpr.FuncCall(source.name, listOf(it)) }
            } else null
        }
        is AstExpr.Required -> stripSourceCollection(source.expr)?.let { AstExpr.Required(it) }
        is AstExpr.Optional -> stripSourceCollection(source.expr)?.let { AstExpr.Optional(it) }
        is AstExpr.Default  -> stripSourceCollection(source.expr)?.let { AstExpr.Default(it, source.fallback) }
        else -> null
    }

    private fun sourceCollKey(source: AstExpr): Any = when (source) {
        is AstExpr.Path -> {
            val idx = source.steps.indexOfFirst { it is AstStep.Collection }
            if (idx < 0) source else AstExpr.Path(source.steps.take(idx + 1), source.root)
        }
        is AstExpr.FuncCall -> if (source.args.size == 1) sourceCollKey(source.args.single()) else source
        is AstExpr.Required -> sourceCollKey(source.expr)
        is AstExpr.Optional -> sourceCollKey(source.expr)
        is AstExpr.Default  -> sourceCollKey(source.expr)
        else -> source
    }

    /**
     * Kompiliert einen Pfadausdruck inklusive seiner Wurzel: das aktuelle Element (Default),
     * der Transformations-Root (`root()`), der Parent-Scope (`parent()`) oder ein benannter
     * Außenscope (`alias`). Ein nicht-aktueller Root wird zu einem [PathExpr.ScopeRef] als
     * erstem Schritt einer [PathExpr.Chain]; unbekannte Aliase werden hier sofort — also zur
     * Kompilierzeit, mit dem zu diesem Zeitpunkt gültigen [knownAliases]-Stand — abgelehnt.
     */
    private fun compilePath(path: AstExpr.Path): PathExpr {
        val rootExpr: PathExpr? = when (val root = path.root) {
            AstPathRoot.Current -> null
            AstPathRoot.Root    -> PathExpr.ScopeRef(ScopeRoot.Root)
            AstPathRoot.Parent  -> PathExpr.ScopeRef(ScopeRoot.Parent)
            is AstPathRoot.Alias -> {
                requireKnownAlias(root.name)
                PathExpr.ScopeRef(ScopeRoot.Alias(root.name))
            }
        }
        val stepExprs = path.steps.map { s ->
            when (s) {
                is AstStep.Edge       -> PathExpr.EdgeStep(s.name)
                is AstStep.Collection -> PathExpr.CollectionStep(s.name, s.filter?.let { makeFilter(it) })
            }
        }
        val all = listOfNotNull(rootExpr) + stepExprs
        return if (all.size == 1) all.single() else PathExpr.Chain(all)
    }

    private fun makeFilter(f: AstFilterExpr): (Node, Scope) -> Boolean = when (f) {
        is AstFilterExpr.Compare -> { node, _ ->
            val actual = node.edge(f.field).value
            compareValues(actual, f.op, f.value)
        }
        is AstFilterExpr.Exists -> { node, _ ->
            node.hasEdge(f.field) != f.negated
        }
        is AstFilterExpr.Predicate -> {
            // Alias-Referenzen in den Argumenten sofort validieren (Kompilierzeit), damit ein
            // unbekannter Alias nicht erst tief in der Auswertung als unklarer Fehler auftaucht.
            f.args.forEach { arg -> if (arg is AstFilterArg.AliasPath) requireKnownAlias(arg.alias) }
            val args = f.args
            { node, scope ->
                val resolved = if (args.isEmpty()) listOf(node) else args.map { resolveFilterArg(it, node, scope) }
                registry.getPredicate(f.fnName)(resolved)
            }
        }
    }

    /** Löst ein Prädikats-Argument gegen [candidate] (aktuelles Filter-Element) und [scope] auf. */
    private fun resolveFilterArg(arg: AstFilterArg, candidate: Node, scope: Scope): Any? = when (arg) {
        is AstFilterArg.Path       -> walkFilterPath(candidate, arg.steps)
        is AstFilterArg.RootPath   -> walkFilterPath(scope.root, arg.steps)
        is AstFilterArg.ParentPath -> walkFilterPath(
            scope.parent ?: error("parent() ist hier nicht verfügbar: kein umschließender Collection-Scope"),
            arg.steps
        )
        is AstFilterArg.AliasPath  -> walkFilterPath(
            scope.aliases[arg.alias] ?: error("Unbekannter Alias: '${arg.alias}'"),
            arg.steps
        )
        is AstFilterArg.Scalar     -> arg.value
    }

    private fun walkFilterPath(start: Node, steps: List<String>): Any? =
        steps.fold(start as AbstractNode?) { acc, step -> (acc as? Node)?.findChild(step) }
            ?.let { if (it is Node && it.isLeaf()) it.value else it }

    private fun compareValues(a: Any?, op: String, b: Any): Boolean = when (op) {
        "==" -> a == b
        "!=" -> a != b
        "<"  -> compareOrdered(a, b) < 0
        "<=" -> compareOrdered(a, b) <= 0
        ">"  -> compareOrdered(a, b) > 0
        ">=" -> compareOrdered(a, b) >= 0
        else -> error("Unbekannter Operator: $op")
    }

    private fun compareOrdered(a: Any?, b: Any): Int = when {
        a == null              -> -1
        a is Number && b is Number -> a.toDouble().compareTo(b.toDouble())
        else                   -> a.toString().compareTo(b.toString())
    }

    /**
     * Rendert einen [AstExpr] als lesbaren `.lam`-ähnlichen Text für Fehlermeldungen, insbesondere
     * für `required(...)`, wenn die Auflösung fehlschlägt (siehe [RuleSource.Guarded.exprDescription]).
     * Muss nicht exakt der Originalsyntax entsprechen — nur so aussagekräftig, dass Ziel und
     * fehlender Quellpfad in der Fehlermeldung erkennbar sind.
     */
    private fun renderExpr(expr: AstExpr): String = when (expr) {
        is AstExpr.Literal  -> if (expr.value is String) "\"${expr.value}\"" else expr.value.toString()
        is AstExpr.Path     -> renderPath(expr)
        is AstExpr.FuncCall -> "${expr.name}(${expr.args.joinToString(", ") { renderExpr(it) }})"
        is AstExpr.Concat   -> "${renderExpr(expr.left)} + ${renderExpr(expr.right)}"
        is AstExpr.Join     -> "${renderExpr(expr.left)} join ${renderExpr(expr.right)}"
        is AstExpr.Required -> "required(${renderExpr(expr.expr)})"
        is AstExpr.Optional -> "optional(${renderExpr(expr.expr)})"
        is AstExpr.Default  -> "default(${renderExpr(expr.expr)}, ${renderExpr(expr.fallback)})"
    }

    private fun renderPath(p: AstExpr.Path): String {
        val stepsStr = p.steps.joinToString(".") { s ->
            when (s) {
                is AstStep.Edge       -> s.name
                is AstStep.Collection -> "${s.name}[*]"
            }
        }
        return when (val root = p.root) {
            AstPathRoot.Current  -> ".$stepsStr"
            AstPathRoot.Root     -> if (stepsStr.isEmpty()) "root()" else "root().$stepsStr"
            AstPathRoot.Parent   -> if (stepsStr.isEmpty()) "parent()" else "parent().$stepsStr"
            is AstPathRoot.Alias -> "${root.name}.$stepsStr"
        }
    }

    private fun flattenConcat(expr: AstExpr): List<AstExpr> = when (expr) {
        is AstExpr.Concat -> flattenConcat(expr.left) + flattenConcat(expr.right)
        else              -> listOf(expr)
    }
}
