package org.blackburn.lamden.treelang2

import org.blackburn.lamden.treelang2.executor.inner.IExecutorInnerStrategy
import org.blackburn.lamden.treelang2.executor.inner.InnerInsertCommand
import org.blackburn.lamden.treelang2.executor.inner.InnerMoveOrRenameCommand
import org.blackburn.lamden.treelang2.executor.inner.InnerRemoveCommand
import org.blackburn.lamden.treelang2.selector.sourceselector.SourceSelector
import org.blackburn.lamden.treelang2.selector.targetselector.TargetSelector
import org.blackburn.lamden.treemodel.Node

class InnerTreeCmd : AbstractTreeCmd()
{
    var sourceType: EdgeType = EdgeType.SCALAR
    var sourceSelector = SourceSelector()
    var targetType: EdgeType = EdgeType.SCALAR
    var targetSelector = TargetSelector()
    private var executorStrategy : IExecutorInnerStrategy = InnerMoveOrRenameCommand()

    override fun execute(source: Node, target: Node, path : MutableList<AbstractTreeCmd>, executor : TreeCmdChain )
    {
        executorStrategy.execute(this, source, target, path, executor )
    }

    fun isScalarToScalar() : Boolean
    {
        return sourceType == EdgeType.SCALAR && targetType == EdgeType.SCALAR
    }

    fun isScalarToVector() : Boolean
    {
        return sourceType == EdgeType.SCALAR && targetType == EdgeType.VECTOR
    }

    fun isVectorToScalar() : Boolean
    {
        return sourceType == EdgeType.VECTOR && targetType == EdgeType.SCALAR
    }

    fun isVectorToVector() : Boolean
    {
        return sourceType == EdgeType.VECTOR && targetType == EdgeType.VECTOR
    }

    override fun selectStrategy()
    {
        executorStrategy = when (type)
        {
            TreeCmdType.MOVE -> InnerMoveOrRenameCommand()
            TreeCmdType.RENAME -> InnerMoveOrRenameCommand()
            TreeCmdType.INSERT -> InnerInsertCommand()
            TreeCmdType.DELETE -> InnerRemoveCommand()
        }
    }
}
