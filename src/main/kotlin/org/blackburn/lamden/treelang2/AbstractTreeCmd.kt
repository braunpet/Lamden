package org.blackburn.lamden.treelang2

import org.blackburn.lamden.treemodel.Node

abstract class AbstractTreeCmd
{
    var type: TreeCmdType = TreeCmdType.MOVE
        set(value)
        {
            field = value
            selectStrategy()
        }

    var sourceEdgeName = ""
    var targetEdgeName = ""
        get() {
            return if( type == TreeCmdType.MOVE ) sourceEdgeName else field
        }

    abstract fun execute(source: Node, target: Node, path : MutableList<AbstractTreeCmd>, executor : TreeCmdChain )

    protected abstract fun selectStrategy()
}
