package org.blackburn.lamden.dsl

import org.blackburn.lamden.dsl.ast.*
import org.blackburn.lamden.treemodel.AbstractNode
import org.blackburn.lamden.treemodel.CollectionMergeStrategy
import org.blackburn.lamden.treemodel.Node
import org.blackburn.lamden.transform.PathExpr
import org.blackburn.lamden.transform.RuleSource
import org.blackburn.lamden.transform.TransformRule

internal class DslCompiler(private val registry: FunctionRegistry) {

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
        val sourcePath = compileCollectionSource(block.source)
        val subRules   = compile(block.body).toMutableList()
        return TransformRule(targetStep, RuleSource.Single(sourcePath), subRules, appendToTarget = true)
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
        val source     = compileSource(a.source)
        return TransformRule(targetPath, source)
    }

    // -------------------------------------------------------------------------
    // Quell-Ausdruck kompilieren
    // -------------------------------------------------------------------------

    private fun compileSource(expr: AstExpr): RuleSource = when (expr) {
        is AstExpr.Literal  -> RuleSource.Single(PathExpr.Literal(expr.value))
        is AstExpr.Path     -> RuleSource.Single(compilePath(expr.steps))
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
        is AstExpr.Path     -> compilePath(expr.steps)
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
        else -> error("Kann Collection-Quelle nicht aus $source ableiten")
    }

    private fun stripSourceCollection(source: AstExpr): AstExpr? = when (source) {
        is AstExpr.Path -> {
            val idx = source.steps.indexOfFirst { it is AstStep.Collection }
            if (idx < 0) null else {
                val remaining = source.steps.drop(idx + 1)
                if (remaining.isEmpty()) null else AstExpr.Path(remaining)
            }
        }
        is AstExpr.FuncCall -> {
            if (source.args.size == 1) {
                stripSourceCollection(source.args.single())
                    ?.let { AstExpr.FuncCall(source.name, listOf(it)) }
            } else null
        }
        else -> null
    }

    private fun sourceCollKey(source: AstExpr): Any = when (source) {
        is AstExpr.Path -> {
            val idx = source.steps.indexOfFirst { it is AstStep.Collection }
            if (idx < 0) source else AstExpr.Path(source.steps.take(idx + 1))
        }
        is AstExpr.FuncCall -> if (source.args.size == 1) sourceCollKey(source.args.single()) else source
        else -> source
    }

    private fun compilePath(steps: List<AstStep>): PathExpr {
        val exprs = steps.map { s ->
            when (s) {
                is AstStep.Edge       -> PathExpr.EdgeStep(s.name)
                is AstStep.Collection -> PathExpr.CollectionStep(s.name, s.filter?.let { makeFilter(it) })
            }
        }
        return if (exprs.size == 1) exprs.single() else PathExpr.Chain(exprs)
    }

    private fun makeFilter(f: AstFilterExpr): (Node) -> Boolean = when (f) {
        is AstFilterExpr.Compare -> { node ->
            val actual = node.edge(f.field).value
            compareValues(actual, f.op, f.value)
        }
        is AstFilterExpr.Exists -> { node ->
            node.hasEdge(f.field) != f.negated
        }
        is AstFilterExpr.Predicate -> { node ->
            val args = if (f.args.isEmpty()) {
                listOf(node)
            } else {
                f.args.map { arg ->
                    when (arg) {
                        is AstFilterArg.Path -> arg.steps
                            .fold(node as AbstractNode?) { acc, step ->
                                (acc as? Node)?.findChild(step)
                            }
                            ?.let { if (it is Node && it.isLeaf()) it.value else it }
                        is AstFilterArg.Scalar -> arg.value
                    }
                }
            }
            registry.getPredicate(f.fnName)(args)
        }
    }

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

    private fun flattenConcat(expr: AstExpr): List<AstExpr> = when (expr) {
        is AstExpr.Concat -> flattenConcat(expr.left) + flattenConcat(expr.right)
        else              -> listOf(expr)
    }
}
