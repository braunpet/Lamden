package org.blackburn.lamden.treelang2.executor.last

import org.blackburn.lamden.treelang2.AbstractTreeCmd
import org.blackburn.lamden.treelang2.LastTreeCmd
import org.blackburn.lamden.treelang2.TreeCmdChain
import org.blackburn.lamden.treemodel.Node

class FinalMoveCommand: IExecutorLastStrategy
{
    override fun execute(treeCommand: LastTreeCmd, source: Node, target: Node, path : MutableList<AbstractTreeCmd>, executor : TreeCmdChain)
    {
        val sourceEdgeName = treeCommand.sourceEdgeName
        target.edge(sourceEdgeName).value = evaluateValueExpression(treeCommand,source, sourceEdgeName)
    }
}
