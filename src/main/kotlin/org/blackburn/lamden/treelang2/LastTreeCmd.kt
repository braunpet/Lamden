package org.blackburn.lamden.treelang2

import org.blackburn.lamden.treelang2.executor.last.*
import org.blackburn.lamden.treemodel.Node

class LastTreeCmd : AbstractTreeCmd()
{
    var valueExpression = ""
    private var executorStrategy : IExecutorLastStrategy = FinalMoveCommand()

    override fun execute(source: Node, target: Node, path : MutableList<AbstractTreeCmd>, executor : TreeCmdChain )
    {
        return executorStrategy.execute(this, source, target, path, executor)
    }

    override fun selectStrategy()
    {
        executorStrategy = when( type )
        {
            TreeCmdType.MOVE -> FinalMoveCommand()
            TreeCmdType.DELETE -> FinalRemoveCommand()
            TreeCmdType.RENAME -> FinalRenameCommand()
            TreeCmdType.INSERT -> FinalInsertCommand()
        }
    }
}
