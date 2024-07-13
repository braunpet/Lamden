package org.blackburn.lamden.treelang

import org.blackburn.lamden.treemodel.Node

class ExecuteSizeFunctionCommand() : AbstractCommand() {
    override fun execute(tree: Node): Node {
        return executeInternal(tree)
    }

    private fun executeInternal( tree : Node ) : Node {
        if( tree.isLeaf() ){
            throw IllegalArgumentException("Leaf is not a node collection")
        } else {
            val edges = tree.allEdges()

            if( edges.size > 1 ) {
                throw IllegalArgumentException("Tree must have only one edge")
            }

            if( tree.hasSimpleEdge(edges[0] )  ) {
                val edge = tree.edge(edges[0])
                return executeInternal(edge)
            } else {
                val returnValue = Node()
                returnValue.value = tree.edges(edges[0]).nodes.size
                return returnValue
            }
        }
    }
}