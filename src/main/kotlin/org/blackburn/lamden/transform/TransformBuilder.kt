package org.blackburn.lamden.transform

import org.blackburn.lamden.treemodel.Node

@DslMarker
annotation class TransformDsl

@TransformDsl
class TransformBuilder {
    internal val rules = mutableListOf<TransformRule>()

    fun edge(name: String): PathExpr.EdgeStep = PathExpr.EdgeStep(name)
    fun edges(name: String): PathExpr.CollectionStep = PathExpr.CollectionStep(name)

    // Simple rule (no sub-rules): edge("x") from edge("y")
    infix fun PathExpr.from(source: PathExpr): RuleContext {
        val rule = TransformRule(this, source)
        rules += rule
        return RuleContext(rule)
    }

    // Collection rule with nested block: edges("x").from(edges("y")) { ... }
    fun PathExpr.from(source: PathExpr, block: TransformBuilder.() -> Unit): RuleContext {
        val rule = TransformRule(this, source)
        val sub = TransformBuilder()
        sub.block()
        rule.subRules += sub.rules
        rules += rule
        return RuleContext(rule)
    }
}

class RuleContext internal constructor(private val rule: TransformRule) {
    infix fun then(f: (Any?) -> Any?): RuleContext {
        rule.valueTransforms += f
        return this
    }

    infix fun apply(f: (Node) -> Node): RuleContext {
        rule.nodeTransform = f
        return this
    }
}
