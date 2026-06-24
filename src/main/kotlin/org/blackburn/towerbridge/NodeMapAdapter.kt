package org.blackburn.towerbridge

import org.blackburn.lamden.treemodel.AbstractNode
import org.blackburn.lamden.treemodel.Node
import org.blackburn.lamden.treemodel.NodeCollection

/**
 * Converts a Lamden [AbstractNode] tree to a FreeMarker-compatible data model.
 *
 * - Leaf [Node] (value != null): returns the scalar value (String, Int, Boolean, …)
 * - Non-leaf [Node]: returns [Map<String, Any>] — each named edge becomes a key
 * - [NodeCollection]: returns [List<Any>] — each element converted recursively
 */
fun AbstractNode.toMap(): Any = when (this) {
    is NodeCollection -> toList().map { it.toMap() }
    is Node -> when {
        value != null -> value!!
        else -> allEdges().associate { edgeName -> edgeName to findChild(edgeName)!!.toMap() }
    }
    else -> error("Unknown node type: ${this::class.simpleName}")
}
