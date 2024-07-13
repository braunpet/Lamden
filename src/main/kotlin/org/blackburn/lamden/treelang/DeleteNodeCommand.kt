package org.blackburn.lamden.treelang

import org.blackburn.lamden.treemodel.Node

class DeleteNodeCommand(private val pathPrefix: Path,
                        private val deleteEdge: String,
                        private val pathSuffix : Path ) : AbstractCommand(){
    override fun execute(tree: Node): Node {
        val target = Node()
        executeInternal(tree, target, pathPrefix, deleteEdge,  0 )
        return target
    }

    private fun executeInternal(source: Node, target: Node, path: Path, deleteEdge: String, status : Int) {
        if (path.pattern.isNotEmpty()) {
            val nextEdgePattern = path.pattern[0]
            if (nextEdgePattern.isEdgeCollection) {
                val nextSourceNode = source.edges(nextEdgePattern.varNamePattern)
                val nextTargetNode = target.edges(nextEdgePattern.varNamePattern)
                for (i in 0 until nextSourceNode.size()) {
                    executeInternal(
                        nextSourceNode[i],
                        nextTargetNode[i],
                        Path(path.pattern.drop(1).toMutableList()),
                        deleteEdge,
                        status
                    )
                }
            } else {
                executeInternal(
                    source.edge(nextEdgePattern.varNamePattern),
                    target.edge(nextEdgePattern.varNamePattern),
                    Path(path.pattern.drop(1).toMutableList()),
                    deleteEdge,
                    status
                )
            }
        } else {
            if( status == 0 ) {
                val nextSource = source.edge(deleteEdge)
                executeInternal( nextSource, target, pathSuffix, deleteEdge, 1 )
            } else if ( status == 1 ) {
                target.value = source.value
            }
        }
    }

}