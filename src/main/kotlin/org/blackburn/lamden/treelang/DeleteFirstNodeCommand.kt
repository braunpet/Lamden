package org.blackburn.lamden.treelang

import org.blackburn.lamden.treemodel.Node

class DeleteFirstNodeCommand : AbstractCommand() {
    override fun execute(tree: Node): Node {
        if( tree.edges.size != 1 ) {
            throw IllegalArgumentException("The tree must have exactly one edge")
        } else {
            val edgeName = tree.edges.keys.first()
            return tree.edge(edgeName)
        }
    }
}