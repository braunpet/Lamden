package org.lamden.treelang

import org.lamden.treemodel.Node

class InsertNodeCommand(private val pathPrefix: Path,
                        private val newEdge: String,
                        private val pushDownEdge: String,
                        private val pathSuffix : Path ) : AbstractCommand() {
    override fun execute(tree: Node): Node {
        val target = Node()
        executeInternal(tree, target, pathPrefix, newEdge, pushDownEdge, 0 )
        return target
    }

    private fun executeInternal(source: Node, target: Node, path: Path, newEdge: String, pushDownEdge: String, status : Int) {
        if (path.pattern.isNotEmpty()) {
            val nextEdgePattern = path.pattern[0]
            if (nextEdgePattern.isEdgeCollection) {
                val nextSourceNode = source.edges(nextEdgePattern.varNamePattern)
                val nextTargetNode = target.edges(nextEdgePattern.varNamePattern)
                for (i in 0 until nextSourceNode.size()) {
                    executeInternal(
                        nextSourceNode[i],
                        nextTargetNode[i],
                        Path(path.pattern.drop(1)),
                        newEdge,
                        pushDownEdge,
                        status
                    )
                }
            } else {
                executeInternal(
                    source.edge(nextEdgePattern.varNamePattern),
                    target.edge(nextEdgePattern.varNamePattern),
                    Path(path.pattern.drop(1)),
                    newEdge,
                    pushDownEdge,
                    status
                )
            }
        } else {
            if( status == 0 ) {
                val nextSource = source.edge(pushDownEdge)
                val nextTarget = target.edge(newEdge).edge(pushDownEdge)
                executeInternal( nextSource, nextTarget, pathSuffix, newEdge, pushDownEdge, 1 )
            } else if ( status == 1 ) {
                target.value = source.value
            }
        }
    }
}