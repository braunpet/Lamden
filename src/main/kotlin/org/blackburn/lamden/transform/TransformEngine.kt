package org.blackburn.lamden.transform

import org.blackburn.lamden.treemodel.*

/**
 * Core evaluation engine for tree transformations.
 *
 * TransformEngine walks a list of [TransformRule]s and builds a new [Node] from a source [Node].
 * It is a pure function over immutable data: the source tree is never modified, and each call to
 * [evaluate] produces an independent result.
 *
 * ## Execution model
 *
 * ```
 * evaluate(source, rules)
 *   └── for each rule
 *         applyRule(source, rule, target)
 *           ├── resolve source path  →  raw value (Node / NodeCollection / scalar / null)
 *           ├── if null → skip rule silently  (null-skip)
 *           └── writeToTarget(value, targetSteps, rule, target)
 *                 ├── CollectionStep  → iterate elements, apply sub-rules per element
 *                 └── EdgeStep        → placeAtEdge (apply transforms / nodeTransform)
 * ```
 *
 * ## Null-skip
 *
 * If [resolveSource] returns `null` for a [RuleSource.Single] (edge absent, path broken, or
 * literal-less), the rule is silently skipped. This enables optional source paths:
 *
 * ```
 * .returnType.name     = .returnType.typeName   // skipped when .returnType is absent
 * .returnType.nullable = .returnType.nullable   // skipped when .returnType is absent
 * ```
 *
 * ## Whitelist semantics
 *
 * Only fields explicitly mentioned in a rule appear in the result. The engine never copies
 * fields that have no corresponding rule.
 *
 * ## Collection append
 *
 * [TransformRule.appendToTarget] controls whether a collection rule creates a fresh
 * [NodeCollection] (`false`, default) or appends to an existing one with the same name
 * (`true`). Block-syntax rules set this flag, which is how multiple `from`-blocks for the
 * same target accumulate elements in order.
 *
 * ## Entry point
 *
 * Use the extension function [Node.transform] rather than calling [evaluate] directly:
 *
 * ```kotlin
 * val result = airport.transform {
 *     edge("code") from edge("iata")
 *     edges("flights").from(edges("aircraft")) {
 *         edge("model") from edge("type")
 *     }
 * }
 * ```
 */
internal object TransformEngine {

    /**
     * Builds and returns a new [Node] by applying [rules] to [source].
     *
     * The result node inherits the name of [source] (set by the [Node.transform] extension).
     * Sub-rules for collection elements are applied recursively via this same method.
     */
    fun evaluate(source: Node, rules: List<TransformRule>): Node {
        val result = Node()
        for (rule in rules) applyRule(source, rule, result)
        return result
    }

    /**
     * Applies a single rule to [source] and writes the result into [target].
     *
     * Dispatches on [RuleSource]:
     * - [RuleSource.Single]: resolves one path, then calls [writeToTarget].
     * - [RuleSource.Multi]: resolves each path to its leaf value, calls the combiner function,
     *   then calls [writeToTarget] with the combined result.
     *
     * A `null` result from either resolution or the combiner function causes the rule to be
     * skipped silently (null-skip).
     */
    private fun applyRule(source: Node, rule: TransformRule, target: Node) {
        val steps = when (val t = rule.target) {
            is PathExpr.Chain -> t.steps
            else              -> listOf(t)
        }
        when (val src = rule.source) {
            is RuleSource.Single -> {
                val value = resolveSource(source, src.path) ?: return
                writeToTarget(value, steps, rule, target)
            }
            is RuleSource.Multi -> {
                val args  = src.paths.map { resolveLeafValue(source, it) }
                val value = src.fn(args) ?: return
                writeToTarget(value, steps, rule, target)
            }
        }
    }

    /**
     * Resolves a [PathExpr] against [source] and returns the raw result:
     * a [Node], [NodeCollection], scalar, or `null` (if any step fails to resolve).
     *
     * - [PathExpr.Literal]: returns the constant value directly.
     * - [PathExpr.EdgeStep]: looks up the named child via [Node.findChild].
     * - [PathExpr.CollectionStep]: delegates to [resolveCollection]; applies filter if present.
     * - [PathExpr.CombinedStep]: delegates to [resolveCombined] (join / concat).
     * - [PathExpr.Chain]: folds [resolveSource] over the steps left-to-right; short-circuits on `null`.
     *
     * **Chains must not mix [PathExpr.CollectionStep] and [PathExpr.EdgeStep].** Each iteration
     * of the fold casts the current result to [Node] (`current as? Node`). A [NodeCollection]
     * is not a [Node], so the cast returns `null` and the rule is silently skipped. In practice
     * this never occurs because neither the internal DSL nor [DslCompiler] produce such chains:
     * collection steps always become their own [TransformRule] with sub-rules, and the edge steps
     * following them run as those sub-rules against individual collection elements.
     */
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

    /**
     * Resolves a path and extracts its leaf value for use as a [RuleSource.Multi] argument.
     *
     * If the resolved result is a non-leaf [Node], the node itself is returned (the combiner
     * function can then inspect its children). Leaf nodes are unwrapped to their scalar value.
     */
    private fun resolveLeafValue(source: Node, path: PathExpr): Any? =
        when (val resolved = resolveSource(source, path)) {
            is Node -> if (resolved.isLeaf()) resolved.value else resolved
            else    -> resolved
        }

    /**
     * Resolves a [PathExpr.CollectionStep] to a [NodeCollection], applying the element filter
     * if one is present.
     *
     * Returns `null` if the named child does not exist or is not a [NodeCollection].
     * A filter creates a shallow copy of the collection containing only matching elements;
     * the original collection is not modified.
     */
    private fun resolveCollection(source: AbstractNode, step: PathExpr.CollectionStep): NodeCollection? {
        val col = (source as? Node)?.findChild(step.name) as? NodeCollection ?: return null
        if (step.filter == null) return col
        val filtered = NodeCollection().also { it.name = col.name }
        col.toList().filter { step.filter.invoke(it) }.forEach { filtered.addNode(it.deepCopy()) }
        return filtered
    }

    /**
     * Resolves a [PathExpr.CombinedStep] (join or concat) to a single [NodeCollection].
     *
     * Each part is resolved independently via [resolveCollection]; parts that return `null`
     * (collection absent) are dropped. The remaining parts are folded using [mergeWith] with
     * the step's [CollectionMergeStrategy]. An empty result is returned when all parts are absent.
     *
     * Using `mergeWith` uniformly for all strategies — including Concat — means there is no
     * special-case code path: the fold handles two-part joins and three-or-more-part concats
     * identically.
     */
    private fun resolveCombined(source: AbstractNode, path: PathExpr.CombinedStep): NodeCollection {
        val parts = path.parts.mapNotNull { resolveCollection(source, it) }
        if (parts.isEmpty()) return NodeCollection()
        return parts.drop(1).fold(parts[0].deepCopy() as AbstractNode) { acc, next ->
            (acc as NodeCollection).also { it.name = "_" }
                .mergeWith(next.deepCopy().also { it.name = "_" }, path.strategy)
        } as NodeCollection
    }

    /**
     * Writes a resolved [value] to the target tree by following the remaining [steps].
     *
     * - **[PathExpr.CollectionStep]** (first step): [value] must be a [NodeCollection].
     *   - `appendToTarget = false` (default, flat syntax): always creates a new collection.
     *   - `appendToTarget = true` (block syntax): reuses an existing collection with the same
     *     name, or creates one if it does not yet exist.
     *   Each element is passed through [evaluate] with the rule's sub-rules (if any), or
     *   deep-copied as-is.
     * - **[PathExpr.EdgeStep]** (last step): delegates to [placeAtEdge].
     * - **[PathExpr.EdgeStep]** (intermediate): recurses into the named child node, creating
     *   it implicitly via [Node.edge] if it does not exist yet.
     */
    private fun writeToTarget(value: Any?, steps: List<PathExpr>, rule: TransformRule, current: Node) {
        val step      = steps.first()
        val remaining = steps.drop(1)
        when {
            step is PathExpr.CollectionStep -> {
                val col = value as? NodeCollection ?: return
                // appendToTarget=true (block syntax): append to existing collection.
                // appendToTarget=false (flat syntax): always create a new collection.
                val targetCol = if (rule.appendToTarget) {
                    (current.findChild(step.name) as? NodeCollection)
                        ?: NodeCollection().also { it.name = step.name; current.addChild(it) }
                } else {
                    NodeCollection().also { it.name = step.name; current.addChild(it) }
                }
                for (element in col.toList()) {
                    val mapped = if (rule.subRules.isNotEmpty()) evaluate(element, rule.subRules)
                                 else element.deepCopy()
                    targetCol.addNode(mapped)
                }
            }
            step is PathExpr.EdgeStep && remaining.isEmpty() ->
                placeAtEdge(value, step.name, rule, current)
            step is PathExpr.EdgeStep ->
                writeToTarget(value, remaining, rule, current.edge(step.name))
        }
    }

    /**
     * Writes a single resolved value to a named edge in [target], applying any value or node
     * transforms defined on the rule's [RuleSource.Single].
     *
     * Processing order:
     * 1. Apply [RuleSource.Single.nodeTransform] (if set) when the value is a non-leaf [Node].
     * 2. For leaf nodes and scalars, run the [RuleSource.Single.transforms] pipeline.
     * 3. Delegate final placement to [writeResult].
     *
     * A `null` result at any stage causes the placement to be skipped silently.
     *
     * [NodeCollection] values (e.g. returned by a multi-arg function registered via
     * [FunctionRegistry.registerMulti]) are inserted as a child subtree without further
     * transformation.
     */
    private fun placeAtEdge(value: Any?, targetName: String, rule: TransformRule, target: Node) {
        val single        = rule.source as? RuleSource.Single
        val transforms    = single?.transforms ?: emptyList()
        val nodeTransform = single?.nodeTransform
        val resolved      = if (nodeTransform != null && value is Node) nodeTransform(value) else value
        when (resolved) {
            is Node -> when {
                resolved.isLeaf() -> {
                    var result: Any? = resolved.value
                    for (t in transforms) result = t(result)
                    writeResult(result, targetName, rule, target)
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
                var result: Any? = resolved
                for (t in transforms) result = t(result)
                writeResult(result, targetName, rule, target)
            }
        }
    }

    /**
     * Writes a scalar, [Node], or [NodeCollection] result to a named edge in [target].
     *
     * - [Node] / [NodeCollection]: inserted as a named child subtree (deep-copied, renamed).
     * - Scalar: assigned as the leaf value of [target]`.edge(targetName)`.
     * - `null`: no-op (null-skip).
     */
    private fun writeResult(result: Any?, targetName: String, rule: TransformRule, target: Node) {
        when (result) {
            is Node           -> target.addChild(result.deepCopy().also { it.name = targetName })
            is NodeCollection -> target.addChild(result.deepCopy().also { it.name = targetName })
            null              -> return
            else              -> target.edge(targetName).value = result
        }
    }
}

/**
 * Transforms this node into a new node using the [TransformBuilder] DSL.
 *
 * The result node's name is set to the source node's name. The source is not modified.
 *
 * ```kotlin
 * val result = airport.transform {
 *     edge("code")  from edge("iata")
 *     edge("city")  from edge("location") / edge("city")
 *     edge("label") from multi(edge("iata"), edge("name")) { args -> "${args[0]} – ${args[1]}" }
 *
 *     edges("flights").from(edges("aircraft")) {
 *         edge("model")   from edge("type")
 *         edge("carrier") from edge("airline")
 *         edge("version") from "v2"
 *     }
 * }
 * ```
 */
fun Node.transform(init: TransformBuilder.() -> Unit): Node {
    val builder = TransformBuilder()
    builder.init()
    return TransformEngine.evaluate(this, builder.rules).also { it.name = this.name }
}
