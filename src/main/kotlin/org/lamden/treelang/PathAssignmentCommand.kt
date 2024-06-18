package org.lamden.treelang

import org.lamden.treemodel.Node

class PathAssignmentCommand : AbstractCommand() {
    var sourceSubtree = Subtree()
    var targetSubtree = Subtree()

    override fun execute(tree: Node): Node {
        val targetTree = Node()
        executeInternal(tree, targetTree , sourceSubtree.pattern, targetSubtree.pattern)
        return targetTree
    }

    private fun executeInternal(tree: Node, target: Node, sourceSubtree: List<EdgePattern>, targetSubtree: List<EdgePattern>) {
        var currentSourceNode = tree
        var currentTargetNode = target
        var sourcePatternIndex = 0
        var targetPatternIndex = 0

        currentTargetNode.value = currentSourceNode.value

        while (sourcePatternIndex < sourceSubtree.size && targetPatternIndex < targetSubtree.size) {
            val sourceEdgePattern = sourceSubtree[sourcePatternIndex]
            val targetEdgePattern = targetSubtree[targetPatternIndex]
            val sourceEdgeName = sourceEdgePattern.varNamePattern
            val targetEdgeName = targetEdgePattern.varNamePattern

            if (sourceEdgePattern.edgeOperation == EdgeOperation.NONE && targetEdgePattern.edgeOperation == EdgeOperation.NONE) {
                if (sourceEdgePattern.isEdgeCollection && targetEdgePattern.isEdgeCollection) {
                    val nextSourceRoot = currentSourceNode.edges(sourceEdgeName)
                    val nextTargetRoot = currentTargetNode.edges(targetEdgeName)

                    for (i in 0..<nextSourceRoot.size()) {
                        val sourceNode = nextSourceRoot[i]
                        val targetNode = nextTargetRoot[i]

                        executeInternal(
                            sourceNode,
                            targetNode,
                            sourceSubtree.drop(sourcePatternIndex+1),
                            targetSubtree.drop(targetPatternIndex+1)
                        )
                    }
                    break
                } else {
                    currentSourceNode = currentSourceNode.edge(sourceEdgeName)
                    currentTargetNode = currentTargetNode.edge(targetEdgeName)
                    currentTargetNode.value = currentSourceNode.value
                    sourcePatternIndex++
                    targetPatternIndex++
                }
            } else if (targetEdgePattern.edgeOperation == EdgeOperation.REMOVE) {
                /* Skip this source edge */
                currentSourceNode = currentSourceNode.edge(sourceEdgeName)
                sourcePatternIndex++
                targetPatternIndex++
            } else if (targetEdgePattern.edgeOperation == EdgeOperation.ADD) {
                /* Insert a new edge in the target tree */
                currentTargetNode = currentTargetNode.edge(targetEdgeName)
                targetPatternIndex++
            }
        }
    }
}