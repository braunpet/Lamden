package org.blackburn.lamden.treelang

import org.blackburn.lamden.treemodel.Node

class ExecuteUnaryLeafFunctionCommand(val function : (Node) -> Node)  : AbstractCommand() {
    override fun execute(tree: Node ): Node {
        val targetTree = Node()
        executeInternal(tree, targetTree)
        return targetTree
    }

    private fun executeInternal(tree : Node, targetTree: Node) {
        if(tree.isLeaf() ) {
            targetTree.value = function(tree).value
        } else {
            val edges = tree.allEdges()

            if( edges.size > 1 ) {
                throw IllegalArgumentException("Tree must have only one edge")
            }

            if( tree.hasSimpleEdge(edges[0] )  ) {
                val edge = tree.edge(edges[0])
                val targetEdge = targetTree.edge(edges[0])
                executeInternal(edge, targetEdge)
            } else if( tree.hasCollectionEdge(edges[0] ) ) {
                val edge = tree.edges(edges[0])
                val targetEdge = targetTree.edges(edges[0])
                for( i in 0 until edge.size() ) {
                    executeInternal(edge[i],  targetEdge[i])
                }
            } else {
                throw IllegalArgumentException("Both trees must have the same type of edge")
            }
        }
    }
}