package org.blackburn.lamden.transform

import org.blackburn.lamden.treemodel.Node

@DslMarker
annotation class TransformDsl

@TransformDsl
class TransformBuilder {
    internal val rules = mutableListOf<TransformRule>()

    fun edge(name: String):  PathExpr.EdgeStep       = PathExpr.EdgeStep(name)
    fun edges(name: String): PathExpr.CollectionStep = PathExpr.CollectionStep(name)

    /** Literal-Pfadausdruck für String, Zahl oder Boolean. */
    fun literal(value: Any): PathExpr.Literal = PathExpr.Literal(value)

    // -------------------------------------------------------------------------
    // Einfache Zuweisung
    // -------------------------------------------------------------------------

    infix fun PathExpr.from(source: PathExpr): RuleContext {
        val rule = TransformRule(this, RuleSource.Single(source))
        rules += rule
        return RuleContext(rule)
    }

    /** Kurzform für Literale: edge("kind") from "ENUM_CLASS" */
    infix fun PathExpr.from(value: String):  RuleContext = from(literal(value))
    infix fun PathExpr.from(value: Number):  RuleContext = from(literal(value))
    infix fun PathExpr.from(value: Boolean): RuleContext = from(literal(value))

    /** Mehrstellige Funktion als Quelle: edge("x") from multi(edge("a"), edge("b")) { ... } */
    infix fun PathExpr.from(source: RuleSource): RuleContext {
        val rule = TransformRule(this, source)
        rules += rule
        return RuleContext(rule)
    }

    /**
     * Erzeugt eine mehrstellige RuleSource.
     *
     * ```kotlin
     * edge("fullName") from multi(edge("firstName"), edge("lastName")) { args ->
     *     "${args[0]} ${args[1]}"
     * }
     * ```
     */
    fun multi(vararg sources: PathExpr, fn: (List<Any?>) -> Any?): RuleSource.Multi =
        RuleSource.Multi(sources.toList(), fn)

    // -------------------------------------------------------------------------
    // Collection-Blöcke
    // -------------------------------------------------------------------------

    /** Neue Ziel-Collection für jeden Durchlauf. */
    fun PathExpr.from(source: PathExpr, block: TransformBuilder.() -> Unit): RuleContext {
        val rule = TransformRule(this, RuleSource.Single(source))
        rule.subRules += TransformBuilder().also { it.block() }.rules
        rules += rule
        return RuleContext(rule)
    }

    /**
     * Wie [from] mit Block, aber hängt Elemente an eine bereits vorhandene Ziel-Collection an.
     * Ermöglicht mehrere Quellen für dieselbe Ziel-Collection — analog zur Block-Syntax der
     * externen DSL.
     *
     * ```kotlin
     * edges("params").from(edges("required")) { edge("name") from edge("name") }
     * edges("params").appendFrom(edges("optional")) { edge("name") from edge("name") }
     * ```
     */
    fun PathExpr.appendFrom(source: PathExpr, block: TransformBuilder.() -> Unit): RuleContext {
        val rule = TransformRule(this, RuleSource.Single(source), appendToTarget = true)
        rule.subRules += TransformBuilder().also { it.block() }.rules
        rules += rule
        return RuleContext(rule)
    }
}

class RuleContext internal constructor(private val rule: TransformRule) {
    infix fun then(f: (Any?) -> Any?): RuleContext {
        (rule.source as RuleSource.Single).transforms += f
        return this
    }

    infix fun apply(f: (Node) -> Node): RuleContext {
        (rule.source as RuleSource.Single).nodeTransform = f
        return this
    }
}
