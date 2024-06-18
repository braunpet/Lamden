package org.lamden.treelang

import org.lamden.treemodel.Node
import org.lamden.treemodel.NodeCollection

class MergeSubtreesCommand: AbstractCommand() {
    private var targetTree = Node()

    override fun execute(tree: Node): Node {
        mergeSubtreeIntoTargetTree(tree, targetTree)
        return targetTree
    }

    private fun mergeSubtreeIntoTargetTree( sourceTree: Node, targetTree : Node ) {
        for( e in sourceTree.edges ){
            val node = e.value
            if( node is Node ) {
               val nextTargetNode = targetTree.edge(e.key)
                mergeSubtreeIntoTargetTree(node, nextTargetNode)
            }else if ( node is NodeCollection){
                for( i in 0 until node.size() ) {
                   val nextTargetNode = targetTree.edges(e.key)[i]
                    mergeSubtreeIntoTargetTree(node[i], nextTargetNode)
                }
            }
        }
        targetTree.value = sourceTree.value
    }
}