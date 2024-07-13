package org.blackburn.lamden.treelang

import org.blackburn.lamden.treemodel.Node

/**
 * This class copies a subtree from a source tree to a target tree.
 */
class CopySubtreeCommand(private val path: Path) : AbstractCommand() {
    override fun execute(tree: Node): Node {
        val resultTree = Node()
        executeInternal(tree, resultTree, path.pattern)
        return resultTree
    }

    private fun executeInternal(sourceTree: Node, target: Node, path: List<EdgePattern>) {
        var currentSourceNode = sourceTree
        var currentTargetNode = target

        if( path.isNotEmpty() ){
            val edge = path[0]
            if (currentSourceNode.hasEdge(edge.varNamePattern)) {
                if (currentSourceNode.hasCollectionEdge(edge.varNamePattern)) {
                    val currentSourceNodeCollection = currentSourceNode.edges(edge.varNamePattern)
                    val currentTargetNodeCollection = currentTargetNode.edges(edge.varNamePattern)
                    for (i in 0 until currentSourceNodeCollection.size()) {
                        if( edge.filter.invoke(currentSourceNodeCollection[i])) {
                            executeInternal(
                                currentSourceNodeCollection[i],
                                currentTargetNodeCollection[i],
                                path.drop(1)
                            )
                        }
                    }
                } else {
                    currentTargetNode = currentTargetNode.edge(edge.varNamePattern)
                    currentSourceNode = currentSourceNode.edge(edge.varNamePattern)
                    executeInternal(currentSourceNode, currentTargetNode, path.drop(1))
                }
            } else {
                //throw IllegalArgumentException("Edge ${edge.varNamePattern} not found in source tree")
            }
        }

        currentTargetNode.value = currentSourceNode.value
    }
}