package org.blackburn.lamden.treelang

import org.blackburn.lamden.treemodel.Node

abstract class AbstractCommand {
    abstract fun execute(tree: Node): Node
}