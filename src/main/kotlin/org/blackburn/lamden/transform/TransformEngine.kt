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
 *         applyRule(scope, rule, target)
 *           ├── resolve source path  →  raw value (Node / NodeCollection / scalar / null)
 *           ├── if null → skip rule silently  (null-skip)
 *           └── writeToTarget(value, targetSteps, rule, target)
 *                 ├── CollectionStep  → iterate elements, apply sub-rules per element
 *                 └── EdgeStep        → placeAtEdge (apply transforms / nodeTransform)
 * ```
 *
 * ## Scope
 *
 * Every step of the walk carries a [Scope]: the transformation root, the current element, the
 * node the current collection was selected from (`parent`), and any `as alias` bindings from
 * enclosing collection blocks. Entering a collection element creates a child [Scope] via
 * [Scope.child]; this is what makes `root()`, `parent()`, and named aliases resolvable from the
 * external DSL. Filters on [PathExpr.CollectionStep] receive the *outer* scope (the one active
 * where the collection is resolved), since the candidate elements have no scope of their own yet.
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
 * This differs from an invalid *scope* (unknown alias, or `parent()` without a parent scope),
 * which is a programming error in the script and throws immediately instead of skipping.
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
     * [source] also becomes the [Scope.root] for the whole evaluation — `root()` in the external
     * DSL always resolves back to this node, regardless of how deeply rules are nested.
     */
    fun evaluate(source: Node, rules: List<TransformRule>): Node = evaluate(Scope.top(source), rules)

    /** Applies [rules] against [scope], recursing with a child [Scope] for nested collection elements. */
    private fun evaluate(scope: Scope, rules: List<TransformRule>): Node {
        val result = Node()
        for (rule in rules) applyRule(scope, rule, result)
        return result
    }

    /**
     * Applies a single rule within [scope] and writes the result into [target].
     *
     * Dispatches on [RuleSource]:
     * - [RuleSource.Single]: resolves one path, then calls [writeToTarget].
     * - [RuleSource.Multi]: resolves each path to its leaf value, calls the combiner function,
     *   then calls [writeToTarget] with the combined result.
     * - [RuleSource.FlatMap]: delegates entirely to [applyFlatMapRule], which writes its result
     *   directly rather than going through [writeToTarget] (see there for why).
     * - [RuleSource.Guarded]: delegates to [applyGuardedRule] (`required`/`optional`/`default`).
     *
     * A `null` result from either resolution or the combiner function causes the rule to be
     * skipped silently (null-skip).
     */
    private fun applyRule(scope: Scope, rule: TransformRule, target: Node) {
        val steps = when (val t = rule.target) {
            is PathExpr.Chain -> t.steps
            else              -> listOf(t)
        }
        when (val src = rule.source) {
            is RuleSource.Single -> {
                val value = resolveSource(scope, scope.current, src.path) ?: return
                writeToTarget(scope, value, steps, rule, target)
            }
            is RuleSource.Multi -> {
                val args  = src.paths.map { resolveLeafValue(scope, it) }
                val value = src.fn(args) ?: return
                writeToTarget(scope, value, steps, rule, target)
            }
            is RuleSource.FlatMap -> applyFlatMapRule(scope, rule, src, steps, target)
            is RuleSource.Guarded -> applyGuardedRule(scope, rule, src, steps, target)
        }
    }

    /**
     * Applies a `required(...)` / `optional(...)` / `default(..., fallback)` rule.
     *
     * Resolves [RuleSource.Guarded.inner] via [resolveGuardedSource]. On [GuardResult.Missing]:
     * - [RuleSource.Guarded.Mode.REQUIRED] throws, naming the target and the source expression —
     *   this propagates all the way out of the transformation (no `try`/`catch` anywhere in the
     *   recursive [evaluate] call chain swallows it), so a single missing required value aborts
     *   the whole transform rather than just skipping the element it was found on.
     * - [RuleSource.Guarded.Mode.OPTIONAL] returns without writing anything — ordinary null-skip,
     *   just spelled out explicitly in the script.
     * - [RuleSource.Guarded.Mode.DEFAULT] resolves [RuleSource.Guarded.fallback] instead; if the
     *   fallback is itself [GuardResult.Missing], the assignment is skipped (nothing sensible to
     *   write), matching the same null-skip default.
     */
    private fun applyGuardedRule(scope: Scope, rule: TransformRule, src: RuleSource.Guarded, steps: List<PathExpr>, target: Node) {
        val value = resolveGuardedValue(scope, src) ?: return
        writeToTarget(scope, value, steps, rule, target)
    }

    /**
     * Resolves a top-level [RuleSource.Guarded] to its final value, or `null` if the rule should
     * be skipped ([RuleSource.Guarded.Mode.OPTIONAL] / [RuleSource.Guarded.Mode.DEFAULT] with an
     * unresolved fallback). [RuleSource.Guarded.Mode.REQUIRED] throws instead of returning `null`.
     *
     * Factored out of [applyGuardedRule] so [resolveKeyValue] (`sortBy`/`groupBy` key expressions)
     * can reuse the exact same required/optional/default semantics without writing to a target.
     */
    private fun resolveGuardedValue(scope: Scope, src: RuleSource.Guarded): Any? =
        when (val result = resolveGuardedSource(scope, src.inner)) {
            is GuardResult.Value -> result.value
            GuardResult.Missing -> when (src.mode) {
                RuleSource.Guarded.Mode.REQUIRED ->
                    error("Required source expression ${src.exprDescription} could not be resolved while assigning target ${src.targetDescription}.")
                RuleSource.Guarded.Mode.OPTIONAL -> null
                RuleSource.Guarded.Mode.DEFAULT -> {
                    val fallback = src.fallback ?: error("default(...) benötigt einen Fallback-Ausdruck")
                    when (val fallbackResult = resolveGuardedSource(scope, fallback)) {
                        is GuardResult.Value -> fallbackResult.value
                        GuardResult.Missing  -> null
                    }
                }
            }
        }

    /**
     * Resolves any compiled `sortBy`/`groupBy` key expression ([SortKeySpec.source] /
     * [GroupBySpec.keySource] — a [RuleSource.Single], [RuleSource.Multi], or [RuleSource.Guarded])
     * to a plain value-or-`null`. Missing plain paths/functions become `null` (sorts last /
     * skips the element from grouping); `required(...)` still throws, `default(...)` still falls
     * back — the same rules as an ordinary assignment, just without writing anything.
     */
    private fun resolveKeyValue(scope: Scope, source: RuleSource): Any? = when (source) {
        is RuleSource.Guarded -> resolveGuardedValue(scope, source)
        else -> when (val result = resolveGuardedSource(scope, source)) {
            is GuardResult.Value -> result.value
            GuardResult.Missing  -> null
        }
    }

    /**
     * Resolves a [RuleSource] used inside `required(...)` / `optional(...)` / `default(...)` to a
     * [GuardResult], distinguishing "resolved to a value" from "could not be resolved" instead of
     * collapsing both into a silent `null` the way ordinary rule evaluation does.
     *
     * [RuleSource.Multi] is the one place this genuinely differs from the unguarded path: a plain
     * `.label = concat(.firstName, .lastName)` still joins around a missing argument (existing
     * behavior, unchanged). But `required(concat(.firstName, .lastName))` must fail if either
     * argument is missing — so here, the combiner function is only invoked once every argument
     * has resolved; any missing argument makes the whole call [GuardResult.Missing] without
     * calling [RuleSource.Multi.fn] at all.
     */
    private fun resolveGuardedSource(scope: Scope, source: RuleSource): GuardResult = when (source) {
        is RuleSource.Single -> {
            val raw = resolveSource(scope, scope.current, source.path)
            if (raw == null) GuardResult.Missing
            else {
                val nodeTransform = source.nodeTransform
                val resolved = if (nodeTransform != null && raw is Node) nodeTransform(raw) else raw
                val finalValue: Any? = when (resolved) {
                    is Node -> if (resolved.isLeaf()) {
                        var r: Any? = resolved.value
                        for (t in source.transforms) r = t(r)
                        r
                    } else resolved
                    is NodeCollection -> resolved
                    else -> {
                        var r: Any? = resolved
                        for (t in source.transforms) r = t(r)
                        r
                    }
                }
                if (finalValue == null) GuardResult.Missing else GuardResult.Value(finalValue)
            }
        }
        is RuleSource.Multi -> {
            val argValues = source.paths.map { resolveLeafValue(scope, it) }
            if (argValues.any { it == null }) GuardResult.Missing
            else {
                val result = source.fn(argValues)
                if (result == null) GuardResult.Missing else GuardResult.Value(result)
            }
        }
        is RuleSource.FlatMap -> error("flatMap kann nicht als Argument von required/optional/default verwendet werden")
        is RuleSource.Guarded -> error("required/optional/default dürfen nicht ineinander verschachtelt werden")
    }

    /**
     * Applies a `flatMap` rule: iterates [RuleSource.FlatMap.outer], and for each of its
     * elements resolves [RuleSource.FlatMap.inner] relative to that element, flattening every
     * inner element from every outer element into a single target collection.
     *
     * Unlike an ordinary [PathExpr.CollectionStep] — where every element shares the same
     * [Scope.parent] (the enclosing scope's current node) — each flattened element here has a
     * *different* parent (its own outer element). That is why this cannot reuse
     * [writeToTarget]'s generic per-element [Scope.child] call, which assumes one shared
     * ambient scope for every element of the resolved collection.
     *
     * Null-skip semantics: a missing/absent outer collection skips the whole rule (no target
     * collection is created at all, matching [RuleSource.Single]). A missing inner collection
     * for one particular outer element only skips that element's contribution — the rule as a
     * whole still runs, and other outer elements are unaffected.
     *
     * [rule.groupBy]/[rule.sortBy] (if present) run against the flattened `(outer, inner)` stream
     * exactly as [SourceFrame]s built here — see [applyGroupBy]/[applySortBy].
     */
    private fun applyFlatMapRule(scope: Scope, rule: TransformRule, src: RuleSource.FlatMap, steps: List<PathExpr>, target: Node) {
        val step = steps.first() as? PathExpr.CollectionStep
            ?: error("flatMap-Regeln benötigen eine Collection als Ziel")
        val outerCol = resolveCollection(scope, scope.current, src.outer) ?: return

        val targetCol = targetCollectionFor(step.name, rule.appendToTarget, target)
        val frames = mutableListOf<SourceFrame>()
        for (outerElement in outerCol.toList()) {
            val outerScope = scope.child(outerElement, src.outerAlias)
            val innerCol = resolveCollection(outerScope, outerElement, src.inner) ?: continue
            for (innerElement in innerCol.toList()) {
                val innerScope = outerScope.child(innerElement, src.innerAlias)
                frames += SourceFrame(innerScope, innerElement)
            }
        }
        mapFramesToTargetCollection(applyPipeline(scope, rule, frames), rule, targetCol)
    }

    /**
     * One source element ready to be mapped: [scope] is the fully-formed child scope it should be
     * evaluated in (current/parent/aliases already resolved as they would be for the mapping
     * block body), and [node] is the element itself — used for the no-sub-rules deep-copy
     * fallback in [mapFramesToTargetCollection], and as the `.`/current element when a `sortBy`
     * or `groupBy` key expression is resolved against [scope].
     */
    private class SourceFrame(val scope: Scope, val node: Node)

    /**
     * Applies `groupBy` (if present) and then `sortBy` (if present) to [frames], in that order —
     * matching the spec: filter (already applied when [frames] was built) → groupBy → sortBy →
     * mapping block. [ambientScope] is the scope active *before* iterating this collection at
     * all (i.e. the `scope` parameter of [writeToTarget]/[applyFlatMapRule]) — this is what a
     * group node's own scope is built from, so `parent()` inside a group block resolves to the
     * enclosing block's current element, not to any individual (outer) source element the group's
     * members happened to come from.
     */
    private fun applyPipeline(ambientScope: Scope, rule: TransformRule, frames: List<SourceFrame>): List<SourceFrame> {
        var result = frames
        rule.groupBy?.let { result = applyGroupBy(ambientScope, it, result) }
        if (rule.sortBy.isNotEmpty()) result = applySortBy(rule.sortBy, result)
        return result
    }

    /**
     * Groups [frames] by [GroupBySpec.keySource], preserving each group's first-occurrence order.
     * A frame whose key does not resolve is silently dropped from every group (not an error,
     * unless the key expression is itself `required(...)`, which throws before it can even reach
     * here). Each resulting group becomes one new [SourceFrame] whose node is a synthetic node
     * with `key`, `count`, and `items[*]` children, and whose scope binds [GroupBySpec.groupAlias]
     * to that synthetic node — built from [ambientScope], not from any member's own scope, so
     * `parent()` in the group block is the enclosing block's scope, consistent for every group
     * regardless of which (possibly different, in the `flatMap` case) source elements it contains.
     */
    private fun applyGroupBy(ambientScope: Scope, groupBy: GroupBySpec, frames: List<SourceFrame>): List<SourceFrame> {
        val groups = LinkedHashMap<Any, MutableList<SourceFrame>>()
        for (frame in frames) {
            val key = resolveKeyValue(frame.scope, groupBy.keySource) ?: continue
            groups.getOrPut(key) { mutableListOf() }.add(frame)
        }
        return groups.map { (key, members) ->
            val groupNode = buildGroupNode(key, members)
            SourceFrame(ambientScope.child(groupNode, groupBy.groupAlias), groupNode)
        }
    }

    /** Builds the synthetic `group` node: `key`, `count`, and `items[*]` (deep-copied members). */
    private fun buildGroupNode(key: Any, members: List<SourceFrame>): Node {
        val group = Node()
        group.edge("key").value = key
        group.edge("count").value = members.size
        val items = group.edges("items")
        for (member in members) items.addNode(member.node.deepCopy())
        return group
    }

    /**
     * Sorts [frames] by [SortKeySpec.source] (evaluated per frame's own scope), applying each key
     * in order until one comparison is non-zero, and stable otherwise (`sortedWith` — [frames] in
     * their original relative order is preserved for fully-equal keys). Each frame's key values
     * are resolved once up front, not per comparison, so a `required(...)` key throws exactly once
     * per missing element rather than repeatedly during the sort.
     */
    private fun applySortBy(sortKeys: List<SortKeySpec>, frames: List<SourceFrame>): List<SourceFrame> {
        val decorated = frames.map { frame -> frame to sortKeys.map { resolveKeyValue(frame.scope, it.source) } }
        return decorated.sortedWith { (_, a), (_, b) ->
            for (i in sortKeys.indices) {
                val cmp = compareForSort(a[i], b[i], sortKeys[i].direction)
                if (cmp != 0) return@sortedWith cmp
            }
            0
        }.map { it.first }
    }

    /**
     * Compares two resolved sort-key values. A missing key (`null`) always sorts after any
     * present value, regardless of [direction] — "ans Ende sortiert" is unconditional, not
     * reversed by `desc`. Only when both values are present does [direction] flip the sign.
     */
    private fun compareForSort(a: Any?, b: Any?, direction: SortDirection): Int {
        if (a == null && b == null) return 0
        if (a == null) return 1
        if (b == null) return -1
        val cmp = compareScalars(a, b)
        return if (direction == SortDirection.DESC) -cmp else cmp
    }

    /** String, Number (compared as [Double]), and Boolean (`false < true`) — else a clear error. */
    private fun compareScalars(a: Any, b: Any): Int = when {
        a is Boolean && b is Boolean -> a.compareTo(b)
        a is Number && b is Number   -> a.toDouble().compareTo(b.toDouble())
        a is String && b is String   -> a.compareTo(b)
        else -> error(
            "sortBy: inkompatible Typen '$a' (${a::class.simpleName}) und '$b' (${b::class.simpleName}) " +
                "können nicht verglichen werden"
        )
    }

    /** Maps each frame through the rule's sub-rules (or deep-copies its node) and appends it. */
    private fun mapFramesToTargetCollection(frames: List<SourceFrame>, rule: TransformRule, targetCol: NodeCollection) {
        for (frame in frames) {
            val mapped = if (rule.subRules.isNotEmpty()) evaluate(frame.scope, rule.subRules) else frame.node.deepCopy()
            targetCol.addNode(mapped)
        }
    }

    /**
     * Returns the named target [NodeCollection] under [current], creating it if necessary.
     *
     * `appendToTarget = true` (block syntax): reuses an existing collection with this name, so
     * multiple `from`-blocks (or a `flatMap` block among them) for the same target accumulate
     * elements in order. `appendToTarget = false` (flat syntax): always creates a fresh one.
     */
    private fun targetCollectionFor(name: String, appendToTarget: Boolean, current: Node): NodeCollection =
        if (appendToTarget) {
            (current.findChild(name) as? NodeCollection) ?: NodeCollection().also { it.name = name; current.addChild(it) }
        } else {
            NodeCollection().also { it.name = name; current.addChild(it) }
        }

    /**
     * Resolves a [PathExpr] against [cursor] and returns the raw result:
     * a [Node], [NodeCollection], scalar, or `null` (if any step fails to resolve).
     *
     * [cursor] is the current position in the tree — normally [Scope.current], but a candidate
     * element while evaluating a collection filter, or an intermediate node while folding a
     * [PathExpr.Chain]. [scope] never changes during that fold; it is only consulted by
     * [PathExpr.ScopeRef] steps, which ignore [cursor] and jump to the root, parent, or an
     * aliased node instead.
     *
     * - [PathExpr.Literal]: returns the constant value directly.
     * - [PathExpr.ScopeRef]: resolves against [scope] instead of [cursor] (see [resolveScopeRef]).
     * - [PathExpr.EdgeStep]: looks up the named child via [Node.findChild].
     * - [PathExpr.CollectionStep]: delegates to [resolveCollection]; applies filter if present.
     * - [PathExpr.CombinedStep]: delegates to [resolveCombined] (join / concat).
     * - [PathExpr.Chain]: folds [resolveSource] over the steps left-to-right; short-circuits on
     *   `null`. Only the first step may be a [PathExpr.ScopeRef] — every later step navigates
     *   from the previous step's result like any ordinary path.
     *
     * **Chains must not mix [PathExpr.CollectionStep] and [PathExpr.EdgeStep].** Each iteration
     * of the fold casts the current result to [Node] (`current as? Node`). A [NodeCollection]
     * is not a [Node], so the cast returns `null` and the rule is silently skipped. In practice
     * this never occurs because neither the internal DSL nor [DslCompiler] produce such chains:
     * collection steps always become their own [TransformRule] with sub-rules, and the edge steps
     * following them run as those sub-rules against individual collection elements.
     */
    private fun resolveSource(scope: Scope, cursor: AbstractNode, path: PathExpr): Any? {
        return when (path) {
            is PathExpr.Literal        -> path.value
            is PathExpr.ScopeRef       -> resolveScopeRef(scope, path.ref)
            is PathExpr.EdgeStep       -> (cursor as? Node)?.findChild(path.name)
            is PathExpr.CollectionStep -> resolveCollection(scope, cursor, path)
            is PathExpr.CombinedStep   -> resolveCombined(scope, cursor, path)
            is PathExpr.Chain          -> {
                var current: Any? = cursor
                for (step in path.steps) {
                    current = (current as? Node)?.let { resolveSource(scope, it, step) }
                    if (current == null) return null
                }
                current
            }
        }
    }

    /**
     * Resolves a [PathExpr.ScopeRef] against [scope].
     *
     * `root()` and a bound alias always succeed (a missing alias would already have been
     * rejected at compile time by `DslCompiler`, but resolving it defensively here still throws
     * a clear error rather than a confusing `NullPointerException`). `parent()` throws if
     * [scope] has no enclosing collection — e.g. used at the top level of a script.
     */
    private fun resolveScopeRef(scope: Scope, ref: ScopeRoot): Node = when (ref) {
        is ScopeRoot.Root   -> scope.root
        is ScopeRoot.Parent -> scope.parent
            ?: error("parent() ist hier nicht verfügbar: kein umschließender Collection-Scope")
        is ScopeRoot.Alias  -> scope.aliases[ref.name]
            ?: error("Unbekannter Alias: '${ref.name}'")
    }

    /**
     * Resolves a path and extracts its leaf value for use as a [RuleSource.Multi] argument.
     *
     * If the resolved result is a non-leaf [Node], the node itself is returned (the combiner
     * function can then inspect its children). Leaf nodes are unwrapped to their scalar value.
     */
    private fun resolveLeafValue(scope: Scope, path: PathExpr): Any? =
        when (val resolved = resolveSource(scope, scope.current, path)) {
            is Node -> if (resolved.isLeaf()) resolved.value else resolved
            else    -> resolved
        }

    /**
     * Resolves a [PathExpr.CollectionStep] to a [NodeCollection], applying the element filter
     * if one is present.
     *
     * Returns `null` if the named child does not exist or is not a [NodeCollection].
     * A filter creates a shallow copy of the collection containing only matching elements;
     * the original collection is not modified. The filter receives [scope] as it was when the
     * collection itself was resolved — candidate elements are tested before any child scope for
     * them exists, so `root()`/`parent()`/aliases inside a predicate filter resolve against the
     * *enclosing* scope, while a plain `.field` argument resolves against the candidate.
     */
    private fun resolveCollection(scope: Scope, cursor: AbstractNode, step: PathExpr.CollectionStep): NodeCollection? {
        val col = (cursor as? Node)?.findChild(step.name) as? NodeCollection ?: return null
        if (step.filter == null) return col
        val filtered = NodeCollection().also { it.name = col.name }
        col.toList().filter { step.filter.invoke(it, scope) }.forEach { filtered.addNode(it.deepCopy()) }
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
    private fun resolveCombined(scope: Scope, cursor: AbstractNode, path: PathExpr.CombinedStep): NodeCollection {
        val parts = path.parts.mapNotNull { resolveCollection(scope, cursor, it) }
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
     *   Each element is passed through [evaluate] with a child [Scope] (see [Scope.child]) and
     *   the rule's sub-rules (if any), or deep-copied as-is. The child scope is what makes
     *   `parent()` and `rule.alias` (from `as alias`) resolvable inside the sub-rules.
     * - **[PathExpr.EdgeStep]** (last step): delegates to [placeAtEdge].
     * - **[PathExpr.EdgeStep]** (intermediate): recurses into the named child node, creating
     *   it implicitly via [Node.edge] if it does not exist yet.
     */
    private fun writeToTarget(scope: Scope, value: Any?, steps: List<PathExpr>, rule: TransformRule, current: Node) {
        val step      = steps.first()
        val remaining = steps.drop(1)
        when {
            step is PathExpr.CollectionStep -> {
                val col = value as? NodeCollection ?: return
                val targetCol = targetCollectionFor(step.name, rule.appendToTarget, current)
                val frames = col.toList().map { element -> SourceFrame(scope.child(element, rule.alias), element) }
                mapFramesToTargetCollection(applyPipeline(scope, rule, frames), rule, targetCol)
            }
            step is PathExpr.EdgeStep && remaining.isEmpty() ->
                placeAtEdge(scope, value, step.name, rule, current)
            step is PathExpr.EdgeStep ->
                writeToTarget(scope, value, remaining, rule, current.edge(step.name))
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
    private fun placeAtEdge(scope: Scope, value: Any?, targetName: String, rule: TransformRule, target: Node) {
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
                    target.addChild(evaluate(scope.child(resolved, rule.alias), rule.subRules).also { it.name = targetName })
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
