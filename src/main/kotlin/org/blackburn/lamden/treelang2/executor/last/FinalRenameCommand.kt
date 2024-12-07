package org.blackburn.lamden.treelang2.executor.last

import org.blackburn.lamden.treelang2.AbstractTreeCmd
import org.blackburn.lamden.treelang2.LastTreeCmd
import org.blackburn.lamden.treelang2.TreeCmdChain
import org.blackburn.lamden.treemodel.Node

class FinalRenameCommand : IExecutorLastStrategy
{
    override fun execute(treeCommand: LastTreeCmd, source: Node, target: Node, path : MutableList<AbstractTreeCmd>, executor : TreeCmdChain)
    {
        target.edge(treeCommand.targetEdgeName).value = evaluateValueExpression(treeCommand, source, treeCommand.sourceEdgeName )
    }
}
