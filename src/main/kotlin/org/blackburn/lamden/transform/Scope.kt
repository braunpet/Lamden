package org.blackburn.lamden.transform

import org.blackburn.lamden.treemodel.Node

/**
 * Resolution context threaded through [TransformEngine] evaluation.
 *
 * Gives path expressions access to the transformation root ([root]), the node the current
 * collection was selected from ([parent]), and any outer scopes bound via `as alias`
 * ([aliases]) — in addition to the ordinary current element ([current]).
 */
class Scope private constructor(
    val root: Node,
    val current: Node,
    val parent: Node?,
    val aliases: Map<String, Node>
) {
    /**
     * Returns the child scope entered when iterating into a collection element: [element]
     * becomes the new [current], today's [current] becomes the new [parent], and — if [alias]
     * is given — [element] is additionally bound under that name for this and all nested scopes.
     */
    fun child(element: Node, alias: String?): Scope {
        val newAliases = if (alias == null) aliases else aliases + (alias to element)
        return Scope(root, element, current, newAliases)
    }

    companion object {
        /** The initial scope for a whole transformation: no parent, no aliases. */
        fun top(root: Node): Scope = Scope(root, root, null, emptyMap())
    }
}
