package org.blackburn.lamden.transform

/** Selects which node a [PathExpr.ScopeRef] resolves to within the active [Scope]. */
sealed class ScopeRoot {
    /** The original source node the whole transformation started from. */
    object Root : ScopeRoot()

    /** The node the enclosing collection was selected from. */
    object Parent : ScopeRoot()

    /** A named outer scope bound via `as alias` in a collection block. */
    data class Alias(val name: String) : ScopeRoot()
}
