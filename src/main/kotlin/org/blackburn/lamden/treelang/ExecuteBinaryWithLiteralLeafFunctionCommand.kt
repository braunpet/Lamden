package org.blackburn.lamden.treelang

import org.blackburn.lamden.treemodel.Node

class ExecuteBinaryWithLiteralLeafFunctionCommand(private val literal : Node, val function : (Node, Node) -> Node) : AbstractCommand()  {
    override fun execute( tree : Node ): Node {
        val targetTree = Node()
        executeInternal(tree, literal, targetTree)
        return targetTree
    }

    private fun executeInternal(tree : Node, literal : Node, targetTree: Node) {
        if(tree.isLeaf() ) {
            targetTree.value = function(tree, literal).value
        } else {
            val leftEdges = tree.allEdges()

            if( leftEdges.size > 1 ) {
                throw IllegalArgumentException("Both trees must have only one edge")
            }

            if( tree.hasSimpleEdge(leftEdges[0] ) ) {
                val leftEdge = tree.edge(leftEdges[0])
                val targetEdge = targetTree.edge(leftEdges[0])
                executeInternal(leftEdge, literal, targetEdge)
            } else if( tree.hasCollectionEdge(leftEdges[0] ) ) {
                val leftEdge = tree.edges(leftEdges[0])
                val targetEdge = targetTree.edges(leftEdges[0])
                for( i in 0 until leftEdge.size() ) {
                    executeInternal(leftEdge[i], literal, targetEdge[i])
                }
            } else {
                throw IllegalArgumentException("Both trees must have the same type of edge")
            }
        }
    }
}