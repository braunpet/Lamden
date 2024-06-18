package org.lamden.treelang

import org.lamden.treemodel.Node

class CopySubtree(val targetSubtree: Subtree) : AbstractCommand() {
    override fun execute(tree: Node): Node {
        val resultTree = Node()
        executeInternal(tree, resultTree, targetSubtree.pattern)
        return resultTree
    }

    private fun executeInternal(sourceTree: Node, target: Node, targetSubtree: List<EdgePattern>) {
        var currentSourceNode = sourceTree
        var currentTargetNode = target

        if( targetSubtree.isNotEmpty() ){
            val edge = targetSubtree[0]
            if (currentSourceNode.hasEdge(edge.varNamePattern)) {
                if (currentSourceNode.hasCollectionEdge(edge.varNamePattern)) {
                    val currentSourceNodeCollection = currentSourceNode.edges(edge.varNamePattern)
                    val currentTargetNodeCollection = currentTargetNode.edges(edge.varNamePattern)
                    for (i in 0 until currentSourceNodeCollection.size()) {
                        executeInternal(currentSourceNodeCollection[i], currentTargetNodeCollection[i], targetSubtree.drop(1))
                    }
                } else {
                    currentTargetNode = currentTargetNode.edge(edge.varNamePattern)
                    currentSourceNode = currentSourceNode.edge(edge.varNamePattern)
                    executeInternal(currentSourceNode, currentTargetNode, targetSubtree.drop(1))
                }
            } else {
                throw IllegalArgumentException("Edge ${edge.varNamePattern} not found in source tree")
            }
        }

        currentTargetNode.value = currentSourceNode.value
    }
}