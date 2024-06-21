package org.lamden.treelang

import org.lamden.treemodel.Node

class ExecuteRootFunctionCommand(private val function: (Node) -> Node) : AbstractCommand() {
    override fun execute(tree: Node): Node {
        return function(tree)
    }
}