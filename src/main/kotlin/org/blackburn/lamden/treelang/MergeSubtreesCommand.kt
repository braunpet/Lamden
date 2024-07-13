package org.blackburn.lamden.treelang

import org.blackburn.lamden.treemodel.Node
import org.blackburn.lamden.treemodel.NodeCollection

/**
 * MergeSubtreesCommand merges a subtree into a target tree at a specified path.
 * The path is optional and if specified it defines if collections are added or overwritten.
 */
class MergeSubtreesCommand() : AbstractCommand() {
    var path: Path = Path()
    private var targetTree = Node()

    override fun execute(tree: Node): Node {
        mergeSubtreeIntoTargetTree(tree, targetTree, path.pattern)
        return targetTree
    }

    private fun mergeSubtreeIntoTargetTree(sourceTree: Node, targetTree: Node, path: List<EdgePattern>) {
        for (e in sourceTree.edges) {
            val node = e.value
            if (node is Node) {
                val nextTargetNode = targetTree.edge(e.key)
                mergeSubtreeIntoTargetTree(node, nextTargetNode, dropEdgePattern(path))
            } else if (node is NodeCollection) {
                val nextTargetIndex = getNextTargetIndex(path, targetTree.edges(e.key))
                for (i in 0 until node.size()) {
                    val nextTargetNode = targetTree.edges(e.key)[nextTargetIndex+i]
                    mergeSubtreeIntoTargetTree(node[i], nextTargetNode, dropEdgePattern(path))
                }
            }
        }
        targetTree.value = sourceTree.value
    }

    private fun dropEdgePattern(path: List<EdgePattern>): List<EdgePattern> {
        return if (path.size > 1) path.drop(1) else emptyList()
    }

    private fun getNextTargetIndex(path: List<EdgePattern>, nodeCollection: NodeCollection): Int {
        return if (path.isNotEmpty() && path.first().arrayOperation == ArrayOperation.ADD) {
            nodeCollection.size()
        } else {
            0
        }
    }
}