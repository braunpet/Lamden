package org.blackburn.lamden.treelang

import org.blackburn.lamden.treemodel.Node
import org.blackburn.lamden.treemodel.NodeCollection

/**
 * MergeSubtreesCommand merges a subtree into a target tree at a specified treeCmdChain.
 * The treeCmdChain is optional and if specified it defines if collections are added or overwritten.
 */
class MergeSubtreesCommand() : AbstractCommand() {
    private var mapLabeltoNextFreePosition = hashMapOf<String,Int>()
    var path: Path = Path()
    private var targetTree = Node()

    override fun execute(tree: Node): Node {
        mergeSubtreeIntoTargetTree(tree, targetTree, path.pattern)
        return targetTree
    }

    fun nextPositionOf( label : String ) : Int {
        return mapLabeltoNextFreePosition[label] ?: 0
    }

    fun allNextPositions() : Map<String,Int>
    {
        return mapLabeltoNextFreePosition.clone() as Map<String,Int>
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
                setLastUsedIndex(path, nextTargetIndex + node.size()  )
            }
        }
        targetTree.value = sourceTree.value
    }

    private fun dropEdgePattern(path: List<EdgePattern>): List<EdgePattern> {
        return if (path.size > 1) path.drop(1) else emptyList()
    }

    private fun setLastUsedIndex(path : List<EdgePattern>, newValue : Int ) {
        if( path.size > 1 )
        {
            var p = path.first()
            if (p.saveLastIndexAsLabel != null && p.saveLastIndexAsLabel.isNotEmpty())
            {
                this.mapLabeltoNextFreePosition[p.saveLastIndexAsLabel] = newValue
            }
        }
    }

    private fun getNextTargetIndex(path: List<EdgePattern>, nodeCollection: NodeCollection): Int {
        if (path.isNotEmpty() ) {
            val p = path.first()
            if( p.arrayOperation == ArrayOperation.ADD || p.arrayOperation == ArrayOperation.NEXT_FREE ) {
                return nodeCollection.size()
            } else if ( p.arrayOperation == ArrayOperation.START_AT_INDEX ) {
                return p.startAtIndex
            } else if( p.arrayOperation == ArrayOperation.START_AT_LABEL ) {
                return this.mapLabeltoNextFreePosition[ p.startAtLabel ]!!
            } else {
                return 0
            }
        } else {
            return 0
        }
    }
}
