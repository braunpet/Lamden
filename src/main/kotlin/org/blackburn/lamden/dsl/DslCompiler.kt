package org.blackburn.lamden.dsl

import org.blackburn.lamden.dsl.ast.*
import org.blackburn.lamden.treemodel.CollectionMergeStrategy
import org.blackburn.lamden.treemodel.Node
import org.blackburn.lamden.transform.PathExpr
import org.blackburn.lamden.transform.TransformRule

internal class DslCompiler(private val registry: FunctionRegistry) {

    fun compile(assignments: List<AstAssignment>): List<TransformRule> = groupRules(assignments)

    // Groups flat assignments into a hierarchical TransformRule list by shared collection scopes.
    private fun groupRules(assignments: List<AstAssignment>): List<TransformRule> {
        val result = mutableListOf<TransformRule>()

        // Leaf rules: target has no Collection steps at all
        assignments.filter { a -> a.target.none { it is AstStep.Collection } }
            .forEach { result += compileLeafAssignment(it) }

        // Collection rules: target's first step is a Collection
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
                    else AstAssignment(newTarget, newSource)
                }

                result += TransformRule(
                    target = PathExpr.CollectionStep(tColl.name, tColl.filter?.let { makeFilter(it) }),
                    source = sourcePath,
                    subRules = if (stripped.isEmpty()) mutableListOf()
                               else groupRules(stripped).toMutableList()
                )
            }

        return result
    }

    // Leaf assignment: target is a sequence of Edge steps.
    private fun compileLeafAssignment(a: AstAssignment): TransformRule {
        val targetPath = compileEdgePath(a.target.map { it as AstStep.Edge })
        val (sourcePath, transforms) = compileLeafSource(a.source)
        return TransformRule(targetPath, sourcePath, transforms.toMutableList())
    }

    private fun compileEdgePath(steps: List<AstStep.Edge>): PathExpr = when {
        steps.size == 1 -> PathExpr.EdgeStep(steps.single().name)
        else            -> PathExpr.Chain(steps.map { PathExpr.EdgeStep(it.name) })
    }

    // Resolve the collection-level PathExpr for a source expression.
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
        else -> error("Cannot derive collection source from $source")
    }

    // Strip the first Collection step from a source expression (returns element-level source).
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
        else -> null  // Concat/Join/Literal: no element-level path
    }

    // Grouping key for the source expression at the collection level.
    private fun sourceCollKey(source: AstExpr): Any = when (source) {
        is AstExpr.Path -> {
            val idx = source.steps.indexOfFirst { it is AstStep.Collection }
            if (idx < 0) source else AstExpr.Path(source.steps.take(idx + 1))
        }
        is AstExpr.FuncCall -> if (source.args.size == 1) sourceCollKey(source.args.single()) else source
        else -> source
    }

    // Compile a leaf-level source to (PathExpr, transforms).
    private fun compileLeafSource(source: AstExpr): Pair<PathExpr, List<(Any?) -> Any?>> = when (source) {
        is AstExpr.Literal  -> Pair(PathExpr.Literal(source.value), emptyList())
        is AstExpr.Path     -> Pair(compilePath(source.steps), emptyList())
        is AstExpr.FuncCall -> peelFunctions(source)
        else                -> error("Unsupported leaf source: $source")
    }

    // Unwrap nested function calls: trim(lowercase(.x)) → (path=.x, transforms=[lowercase, trim])
    private fun peelFunctions(func: AstExpr.FuncCall): Pair<PathExpr, List<(Any?) -> Any?>> {
        val transforms = mutableListOf<(Any?) -> Any?>()
        var current: AstExpr = func
        while (true) {
            val fc = current as? AstExpr.FuncCall ?: break
            require(fc.args.size == 1) { "Nur einstellige Funktionen unterstützt: '${fc.name}'" }
            transforms.add(registry.get(fc.name))
            current = fc.args.single()
        }
        transforms.reverse()  // innermost function first
        val (basePath, baseTransforms) = compileLeafSource(current)
        return Pair(basePath, baseTransforms + transforms)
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

    private fun makeFilter(f: AstFilterExpr): (Node) -> Boolean = { node ->
        val actual = node.edge(f.field).value
        compareValues(actual, f.op, f.value)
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
