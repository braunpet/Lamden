package org.lamden.treelang

import org.lamden.treemodel.Node

abstract class AbstractCommand {
    abstract fun execute(tree: Node): Node
}