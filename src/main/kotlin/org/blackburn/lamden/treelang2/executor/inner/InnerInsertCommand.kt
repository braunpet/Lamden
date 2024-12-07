package org.blackburn.lamden.treelang2.executor.inner

import org.blackburn.lamden.treelang2.AbstractTreeCmd
import org.blackburn.lamden.treelang2.EdgeType
import org.blackburn.lamden.treelang2.InnerTreeCmd
import org.blackburn.lamden.treelang2.TreeCmdChain
import org.blackburn.lamden.treemodel.Node

class InnerInsertCommand: IExecutorInnerStrategy
{
    override fun execute(
        treeCommand: InnerTreeCmd,
        source: Node,
        target: Node,
        path: MutableList<AbstractTreeCmd>,
        executor: TreeCmdChain
    )
    {
        if( treeCommand.targetType == EdgeType.SCALAR )
        {
            val nextTarget = target.edge(treeCommand.targetEdgeName)
            executor.executeIter(path, source, nextTarget)
        }
        else if( treeCommand.targetType == EdgeType.VECTOR )
        {
            val nextTarget = target.edges(treeCommand.targetEdgeName)[0] // TODO Targetselector benutzen
            executor.executeIter(path, source, nextTarget)
        }
        else
        {
            throw IllegalStateException()
        }
    }
}
