package org.blackburn.lamden.transform

import org.blackburn.lamden.treemodel.CollectionMergeStrategy
import org.blackburn.lamden.treemodel.Node

/**
 * Describes where a value comes from (source) or where it goes (target) in a transform rule.
 *
 * PathExpr is a sealed hierarchy — every concrete subclass represents one kind of address in
 * the tree. The internal DSL builds PathExpr instances directly via [TransformBuilder]; the
 * external DSL compiles `.lam` scripts to the same types via [DslCompiler].
 *
 * ## Subclass overview
 *
 * | Subclass          | Internal DSL              | External DSL              | Example                        |
 * |-------------------|---------------------------|---------------------------|--------------------------------|
 * | [EdgeStep]        | `edge("name")`            | `.name`                   | `.city = .location.city`       |
 * | [CollectionStep]  | `edges("name")`           | `.name[*]`                | `.flights[*] from .aircraft[*]`|
 * | [CombinedStep]    | `edges("a") + edges("b")` | `.a[*] + .b[*]`           | Concat or join of two sources  |
 * | [Chain]           | `edge("a") / edge("b")`   | `.a.b` (multi-step path)  | level-flatten / level-insert   |
 * | [Literal]         | `literal(v)` / `from "x"` | `"text"`, `42`, `true`    | `.kind = "ENUM_CLASS"`         |
 *
 * ## Composing with `/`
 *
 * The `/` operator chains any two PathExprs into a [Chain]. In the internal DSL this
 * produces level-flatten (longer source) or level-insert (longer target) effects:
 *
 * ```kotlin
 * // Level-flatten: collapse intermediate "location" node
 * edge("city") from edge("location") / edge("city")
 *
 * // Level-insert: introduce new "geo" node
 * edge("geo") / edge("city") from edge("location") / edge("city")
 * ```
 */
sealed class PathExpr {

    /**
     * Chains `this` and [next] into a [Chain], or extends an existing chain.
     *
     * ```kotlin
     * edge("geo") / edge("city")               // Chain([EdgeStep("geo"), EdgeStep("city")])
     * edge("a") / edge("b") / edge("c")        // Chain([EdgeStep("a"), EdgeStep("b"), EdgeStep("c")])
     * ```
     */
    operator fun div(next: PathExpr): PathExpr {
        val left  = if (this is Chain) steps else listOf(this)
        val right = if (next  is Chain) next.steps else listOf(next)
        return Chain(left + right)
    }

    /**
     * A single named child node (non-collection edge).
     *
     * ```kotlin
     * edge("iata")           // resolves source.findChild("iata")
     * edge("code") from edge("iata")   // rename
     * ```
     *
     * In the external DSL: `.iata`, `.location.city` (multi-step chains produce a [Chain]).
     */
    class EdgeStep(val name: String) : PathExpr()

    /**
     * A named child collection, with an optional element-level filter predicate.
     *
     * ```kotlin
     * edges("aircraft")                               // all elements
     * edges("aircraft") where { it.edge("status").value == "boarding" }  // filtered
     * edges("a") + edges("b")                         // combine two → [CombinedStep]
     * ```
     *
     * In the external DSL: `.aircraft[*]`, `.aircraft[?status=="boarding"]`,
     * `.params[?!defaultValue]` (existence filter).
     *
     * The filter receives the candidate [Node] plus the [Scope] active at the point the
     * collection is resolved, so external-DSL predicate filters can reach `root()`, `parent()`,
     * or an outer `as alias` binding. [where] wraps a plain `(Node) -> Boolean` predicate for
     * the internal DSL, which has no notion of scope.
     *
     * [plus] combines two [CollectionStep]s into a [CombinedStep] (Concat by default).
     */
    class CollectionStep(
        val name: String,
        val filter: ((Node, Scope) -> Boolean)? = null
    ) : PathExpr() {
        /**
         * Returns a copy of this step with [pred] as the element filter.
         *
         * ```kotlin
         * edges("aircraft") where { it.edge("status").value == "boarding" }
         * ```
         */
        infix fun where(pred: (Node) -> Boolean): CollectionStep = CollectionStep(name) { node, _ -> pred(node) }

        /**
         * Combines this collection with [other] into a [CombinedStep] (Concat strategy).
         * Use [CombinedStep.using] to select a different merge strategy:
         *
         * ```kotlin
         * edges("v1") + edges("v2")                              // Concat
         * edges("v1") + edges("v2") using ByKey { it.edge("id").value }  // join by id
         * ```
         */
        operator fun plus(other: CollectionStep): CombinedStep = CombinedStep(listOf(this, other))
    }

    /**
     * Two or more [CollectionStep]s merged with a single [CollectionMergeStrategy].
     *
     * Created by [CollectionStep.plus]; the strategy is set (or changed) via [using]:
     *
     * ```kotlin
     * edges("a") + edges("b")                                    // Concat (default)
     * edges("a") + edges("b") + edges("c")                      // three-way Concat
     * edges("a") + edges("b") using ByKey { it.edge("k").value } // join by field "k"
     * edges("a") + edges("b") using ByIndex                      // pair by position
     * ```
     *
     * In the external DSL: `.a[*] + .b[*]` (Concat), `.a[*] join[key] .b[*]`.
     * In the block syntax: `.target[*] from .a[*] join[key] .b[*] { ... }`.
     *
     * [TransformEngine] resolves this via `resolveCombined`, which calls [mergeWith]
     * on the collected parts.
     */
    class CombinedStep(
        val parts: List<CollectionStep>,
        val strategy: CollectionMergeStrategy = CollectionMergeStrategy.Concat
    ) : PathExpr() {
        /** Appends another [CollectionStep] to the list (same strategy). */
        operator fun plus(other: CollectionStep): CombinedStep = CombinedStep(parts + other, strategy)

        /**
         * Returns a copy with the given merge strategy.
         *
         * ```kotlin
         * edges("prices") + edges("labels") using ByKey { it.edge("code").value }
         * ```
         */
        infix fun using(s: CollectionMergeStrategy): CombinedStep = CombinedStep(parts, s)
    }

    /**
     * A sequence of PathExpr steps evaluated left-to-right, each step applied to the result
     * of the previous one.
     *
     * Not constructed directly — use the `/` operator instead:
     *
     * ```kotlin
     * edge("location") / edge("city")      // Chain([EdgeStep("location"), EdgeStep("city")])
     * ```
     *
     * [TransformEngine] resolves a Chain by folding `resolveSource` over the steps.
     * If any intermediate step returns `null`, the whole chain returns `null` (null-skip).
     */
    class Chain(val steps: List<PathExpr>) : PathExpr()

    /**
     * A constant value used as a source — never resolved against the tree.
     *
     * ```kotlin
     * edge("kind")    from "ENUM_CLASS"    // shorthand for from(literal("ENUM_CLASS"))
     * edge("version") from 42
     * edge("active")  from true
     * edge("pi")      from literal(3.14)   // explicit form
     * ```
     *
     * In the external DSL: `"text"`, `42`, `true` on the right-hand side of an assignment
     * or inside a block body.
     */
    class Literal(val value: Any) : PathExpr()

    /**
     * References a node from the active [Scope] instead of the current resolution cursor:
     * the transformation root, the enclosing collection's parent element, or a named
     * `as alias` binding. Only meaningful as the first step of a [Chain] (or standalone);
     * further steps in the chain then navigate from that node like any other path.
     *
     * In the external DSL: `root()`, `root().iata`, `parent()`, `parent().type`, `alias.field`.
     */
    class ScopeRef(val ref: ScopeRoot) : PathExpr()
}
