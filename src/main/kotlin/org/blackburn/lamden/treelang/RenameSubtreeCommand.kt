package org.blackburn.lamden.treelang

import org.blackburn.lamden.treemodel.Node

/**
 * This class renames the edges of a subtree according to a given treeCmdChain.
 */
class RenameSubtreeCommand (private val path: Path) : AbstractCommand() {
    override fun execute(tree: Node): Node {
        val resultTree = Node()
        executeInternal(tree, resultTree, path.pattern)
        return resultTree
    }

    private fun executeInternal(sourceTree: Node, target: Node, path: List<EdgePattern>) {
        var currentSourceNode = sourceTree
        var currentTargetNode = target

        if( path.isNotEmpty() ){
            val firstPathElement = path[0]
            if( firstPathElement.edgeOperation == EdgeOperation.ADD_TO_PATH ){
                currentTargetNode = currentTargetNode.edge(firstPathElement.varNamePattern)
                executeInternal(sourceTree, currentTargetNode, path.drop(1))
            } else if( firstPathElement.edgeOperation == EdgeOperation.REMOVE_FROM_PATH ){
                currentSourceNode = currentSourceNode.edge(firstPathElement.varNamePattern)
                executeInternal(currentSourceNode, currentTargetNode, path.drop(1))
            } else {
                val allEdgeNamesOfSourceNode = sourceTree.allEdges()
                if (allEdgeNamesOfSourceNode.size == 1) {
                    val sourceEdgeName = allEdgeNamesOfSourceNode[0]
                    if (currentSourceNode.hasCollectionEdge(sourceEdgeName)) {
                        val currentSourceNodeCollection = currentSourceNode.edges(sourceEdgeName)
                        val currentTargetNodeCollection = currentTargetNode.edges(firstPathElement.varNamePattern)
                        for (i in 0 until currentSourceNodeCollection.size()) {
                            executeInternal(
                                currentSourceNodeCollection[i],
                                currentTargetNodeCollection[i],
                                path.drop(1)
                            )
                        }
                    } else {
                        val nextSourceNode = currentSourceNode.edge(sourceEdgeName)
                        val nextTargetNode = currentTargetNode.edge(firstPathElement.varNamePattern)
                        executeInternal(nextSourceNode, nextTargetNode, path.drop(1))
                    }
                } else {
                    throw IllegalArgumentException("TreeCmdChain is not unique in source tree")
                }
            }
        }

        currentTargetNode.value = currentSourceNode.value
    }
}
