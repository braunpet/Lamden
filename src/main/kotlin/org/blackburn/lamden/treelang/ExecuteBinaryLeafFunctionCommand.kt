package org.blackburn.lamden.treelang

import org.blackburn.lamden.treemodel.Node

class ExecuteBinaryLeafFunctionCommand(private val rightTree: Node, val function: (Node, Node) -> Node) :
    AbstractCommand() {
    override fun execute(tree: Node): Node {
        val targetTree = Node()
        executeInternal(tree, rightTree, targetTree)
        return targetTree
    }

    private fun executeInternal(leftTree: Node, rightTree: Node, targetTree: Node) {
        if (leftTree.isLeaf() && rightTree.isLeaf()) {
            targetTree.value = function(leftTree, rightTree).value
        } else if (leftTree.isLeaf() && !rightTree.isLeaf()) {
            val rightEdges = rightTree.allEdges()
            if (rightEdges.size > 1) {
                throw IllegalArgumentException("Right tree must have only one edge")
            }

            if (rightTree.hasSimpleEdge(rightEdges[0])) {
                val rightEdge = rightTree.edge(rightEdges[0])
                val targetEdge = targetTree.edge(rightEdges[0])
                executeInternal(leftTree, rightEdge, targetEdge)
            } else if (rightTree.hasCollectionEdge(rightEdges[0])) {
                val rightEdge = rightTree.edges(rightEdges[0])
                val targetEdge = targetTree.edges(rightEdges[0])
                for (i in 0 until rightEdge.size()) {
                    executeInternal(leftTree, rightEdge[i], targetEdge[i])
                }
            } else {
                throw IllegalArgumentException("Both trees must have the same type of edge")
            }
        } else if (!leftTree.isLeaf() && rightTree.isLeaf()) {
            val leftEdges = leftTree.allEdges()

            if (leftEdges.size > 1 ) {
                throw IllegalArgumentException("Left tree must have only one edge")
            }

            if (leftTree.hasSimpleEdge(leftEdges[0])) {
                val leftEdge = leftTree.edge(leftEdges[0])
                val targetEdge = targetTree.edge(leftEdges[0])
                executeInternal(leftEdge, rightTree, targetEdge)
            } else if (leftTree.hasCollectionEdge(leftEdges[0]) ) {
                val leftEdge = leftTree.edges(leftEdges[0])
                val targetEdge = targetTree.edges(leftEdges[0])
                for (i in 0 until leftEdge.size()) {
                    executeInternal(leftEdge[i], rightTree, targetEdge[i])
                }
            } else {
                throw IllegalArgumentException("Both trees must have the same type of edge")
            }

        } else {
            val leftEdges = leftTree.allEdges()
            val rightEdges = rightTree.allEdges()

            if (leftEdges.size > 1 || rightEdges.size > 1) {
                throw IllegalArgumentException("Both trees must have only one edge")
            }

            if (leftTree.hasSimpleEdge(leftEdges[0]) && rightTree.hasSimpleEdge(rightEdges[0])) {
                val leftEdge = leftTree.edge(leftEdges[0])
                val rightEdge = rightTree.edge(rightEdges[0])
                val targetEdge = targetTree.edge(leftEdges[0])
                executeInternal(leftEdge, rightEdge, targetEdge)
            } else if (leftTree.hasCollectionEdge(leftEdges[0]) && rightTree.hasCollectionEdge(rightEdges[0])) {
                val leftEdge = leftTree.edges(leftEdges[0])
                val rightEdge = rightTree.edges(rightEdges[0])
                val targetEdge = targetTree.edges(leftEdges[0])
                for (i in 0 until leftEdge.size()) {
                    executeInternal(leftEdge[i], rightEdge[i], targetEdge[i])
                }
            } else {
                throw IllegalArgumentException("Both trees must have the same type of edge")
            }
        }
    }
}