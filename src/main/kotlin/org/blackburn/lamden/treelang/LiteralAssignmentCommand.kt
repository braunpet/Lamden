package org.blackburn.lamden.treelang

import org.blackburn.lamden.treemodel.Node

class LiteralAssignmentCommand(val targetPath: Path) : AbstractCommand() {
    override fun execute(tree: Node): Node {
        val resultTree = Node()
        executeInternal(tree, resultTree, targetPath.pattern)
        return resultTree
    }

    private fun executeInternal(literalValue : Node, target: Node, targetSubtree: List<EdgePattern>) {
        if(targetSubtree.isNotEmpty()) {
            val edge = targetSubtree[0]
            if (edge.isEdgeCollection) {
                val nextNode = target.edges(edge.varNamePattern)
                for( i in 0 until edge.numberOfCollectionElements ){
                    executeInternal(literalValue, nextNode[i], targetSubtree.drop(1))
                }
            } else {
                executeInternal(literalValue, target.edge(edge.varNamePattern), targetSubtree.drop(1))
            }
        }
        target.value = literalValue.value
    }
}