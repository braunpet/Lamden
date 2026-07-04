package org.blackburn.lamden.transform

/**
 * Result of resolving the [RuleSource] wrapped by `required(...)` / `optional(...)` /
 * `default(..., fallback)`. Distinguishes "resolved to a usable value" from "the source
 * expression could not be resolved" — the distinction ordinary rule evaluation deliberately
 * collapses into a single null-skip (see [TransformEngine], "Null-skip").
 *
 * [Value.value] is never `null`: a `null` result from a path or function is itself treated as
 * [Missing], consistent with the rest of the engine's null-skip semantics.
 */
internal sealed class GuardResult {
    data class Value(val value: Any) : GuardResult()
    object Missing : GuardResult()
}
