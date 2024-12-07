package org.blackburn.lamden.treelang2.executor.inner

import org.blackburn.lamden.treelang2.AbstractTreeCmd
import org.blackburn.lamden.treelang2.InnerTreeCmd
import org.blackburn.lamden.treelang2.TreeCmdChain
import org.blackburn.lamden.treemodel.Node

class InnerRemoveCommand: IExecutorInnerStrategy
{
    override fun execute(treeCommand: InnerTreeCmd, source: Node, target: Node, path : MutableList<AbstractTreeCmd>, executor : TreeCmdChain)
    {
        if( treeCommand.isScalarToScalar() )
        {
            val sourceEdgeName = treeCommand.sourceEdgeName
            val nextSource = source.edge(sourceEdgeName)
            executor.executeIter(path, nextSource, target)
        }
        else
        {
            throw IllegalStateException()
        }
    }
}
