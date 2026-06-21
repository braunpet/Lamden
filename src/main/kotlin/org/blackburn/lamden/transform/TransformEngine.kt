package org.blackburn.lamden.transform

import org.blackburn.lamden.treemodel.*

internal object TransformEngine {

    fun evaluate(source: Node, rules: List<TransformRule>): Node {
        val result = Node()
        for (rule in rules) applyRule(source, rule, result)
        return result
    }

    private fun applyRule(source: Node, rule: TransformRule, target: Node) {
        val value = resolveSource(source, rule.source) ?: return
        val steps = when (val t = rule.target) {
            is PathExpr.Chain -> t.steps
            else              -> listOf(t)
        }
        writeToTarget(value, steps, rule, target)
    }

    private fun resolveSource(source: AbstractNode, path: PathExpr): Any? {
        return when (path) {
            is PathExpr.Literal        -> path.value
            is PathExpr.EdgeStep       -> (source as? Node)?.findChild(path.name)
            is PathExpr.CollectionStep -> resolveCollection(source, path)
            is PathExpr.CombinedStep   -> resolveCombined(source, path)
            is PathExpr.Chain          -> {
                var current: Any? = source
                for (step in path.steps) {
                    current = (current as? Node)?.let { resolveSource(it, step) }
                    if (current == null) return null
                }
                current
            }
        }
    }

    private fun resolveCollection(source: AbstractNode, step: PathExpr.CollectionStep): NodeCollection? {
        val col = (source as? Node)?.findChild(step.name) as? NodeCollection ?: return null
        if (step.filter == null) return col
        val filtered = NodeCollection().also { it.name = col.name }
        col.toList().filter { step.filter.invoke(it) }.forEach { filtered.addNode(it.deepCopy()) }
        return filtered
    }

    private fun resolveCombined(source: AbstractNode, path: PathExpr.CombinedStep): NodeCollection {
        val parts = path.parts.mapNotNull { resolveCollection(source, it) }
        if (parts.isEmpty()) return NodeCollection()
        if (path.strategy is CollectionMergeStrategy.Concat || parts.size == 1) {
            val result = NodeCollection()
            parts.forEach { col -> col.toList().forEach { result.addNode(it.deepCopy()) } }
            return result
        }
        // Non-Concat strategy: merge element-wise using mergeWith with unified name
        return parts.drop(1).fold(parts[0].deepCopy() as AbstractNode) { acc, next ->
            val a = (acc as NodeCollection).also { it.name = "_" }
            val b = next.deepCopy().also { it.name = "_" }
            a.mergeWith(b, path.strategy)
        } as NodeCollection
    }

    private fun writeToTarget(value: Any?, steps: List<PathExpr>, rule: TransformRule, current: Node) {
        val step      = steps.first()
        val remaining = steps.drop(1)
        when {
            step is PathExpr.CollectionStep -> {
                val col = value as? NodeCollection ?: return
                val targetCol = NodeCollection().also { it.name = step.name }
                for (element in col.toList()) {
                    val mapped = if (rule.subRules.isNotEmpty()) evaluate(element, rule.subRules)
                                 else element.deepCopy()
                    targetCol.addNode(mapped)
                }
                current.addChild(targetCol)
            }
            step is PathExpr.EdgeStep && remaining.isEmpty() ->
                placeAtEdge(value, step.name, rule, current)
            step is PathExpr.EdgeStep ->
                writeToTarget(value, remaining, rule, current.edge(step.name))
        }
    }

    private fun placeAtEdge(value: Any?, targetName: String, rule: TransformRule, target: Node) {
        val resolved = if (rule.nodeTransform != null && value is Node) rule.nodeTransform!!(value) else value
        when (resolved) {
            is Node -> when {
                resolved.isLeaf() -> {
                    var leafVal = resolved.value
                    for (t in rule.valueTransforms) leafVal = t(leafVal)
                    target.edge(targetName).value = leafVal
                }
                rule.subRules.isNotEmpty() ->
                    target.addChild(evaluate(resolved, rule.subRules).also { it.name = targetName })
                else ->
                    target.addChild(resolved.deepCopy().also { it.name = targetName })
            }
            is NodeCollection ->
                target.addChild(resolved.deepCopy().also { it.name = targetName })
            null -> return
            else -> {
                var leafVal: Any? = resolved
                for (t in rule.valueTransforms) leafVal = t(leafVal)
                target.edge(targetName).value = leafVal
            }
        }
    }
}

fun Node.transform(init: TransformBuilder.() -> Unit): Node {
    val builder = TransformBuilder()
    builder.init()
    return TransformEngine.evaluate(this, builder.rules).also { it.name = this.name }
}
