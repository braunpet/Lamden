package org.lamden.treelang

import org.lamden.treemodel.Node

class LiteralAssignmentCommand(val targetSubtree: Subtree) : AbstractCommand() {
    override fun execute(tree: Node): Node {
        val resultTree = Node()
        executeInternal(tree, resultTree, targetSubtree.pattern)
        return resultTree
    }

    private fun executeInternal(literalValue : Node, target: Node, targetSubtree: List<EdgePattern>) {
        var lastNode = target
        for (edge in targetSubtree) {
            if (edge.isEdgeCollection) {
                val nextNode = lastNode.edges(edge.varNamePattern)
                for( i in 0 until edge.numberOfCollectionElements ){
                    executeInternal(literalValue, nextNode[i], targetSubtree.drop(1))
                }
            } else {
                lastNode = lastNode.edge(edge.varNamePattern)
            }
        }
        lastNode.value = literalValue.value
    }
}