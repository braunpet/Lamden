package org.blackburn.lamden.treelang2.executor.inner

import org.blackburn.lamden.treelang2.AbstractTreeCmd
import org.blackburn.lamden.treelang2.InnerTreeCmd
import org.blackburn.lamden.treelang2.TreeCmdChain
import org.blackburn.lamden.treelang2.selector.targetselector.TargetSelectorType
import org.blackburn.lamden.treemodel.Node

class InnerMoveOrRenameCommand : IExecutorInnerStrategy
{
    override fun execute(
        treeCommand: InnerTreeCmd,
        source: Node,
        target: Node,
        path: MutableList<AbstractTreeCmd>,
        executor: TreeCmdChain
    )
    {
        if (treeCommand.isScalarToScalar())
        {
            executeScalarToScalar(treeCommand, source, target, path, executor)
        } else if (treeCommand.isScalarToVector())
        {
            executeScalarToVector(treeCommand, source, target, path, executor)
        } else if (treeCommand.isVectorToScalar())
        {
            executeVectorToScalar(treeCommand, source, target, path, executor)
        } else if (treeCommand.isVectorToVector())
        {
            executeVectorToVector(treeCommand, source, target, path, executor)
        }
    }

    private fun executeScalarToScalar(
        treeCommand: InnerTreeCmd,
        source: Node,
        target: Node,
        path: MutableList<AbstractTreeCmd>,
        executor: TreeCmdChain
    )
    {
        val nextSource = source.edge(treeCommand.sourceEdgeName)
        val nextTarget = target.edge(treeCommand.targetEdgeName)
        executor.executeIter(path, nextSource, nextTarget)
    }

    private fun executeScalarToVector(
        treeCommand: InnerTreeCmd,
        source: Node,
        target: Node,
        path: MutableList<AbstractTreeCmd>,
        executor: TreeCmdChain
    )
    {
        val nextSource = source.edge(treeCommand.sourceEdgeName)
        val nextTarget = target.edges(treeCommand.targetEdgeName)[0] // TODO make use of the selector!
        executor.executeIter(path, nextSource, nextTarget)
    }

    private fun executeVectorToScalar(
        treeCommand: InnerTreeCmd,
        source: Node,
        target: Node,
        path: MutableList<AbstractTreeCmd>,
        executor: TreeCmdChain
    )
    {
        val nextSource = source.edges(treeCommand.sourceEdgeName)[0] // TODO make use of the selector
        val nextTarget = target.edge(treeCommand.targetEdgeName)
        executor.executeIter(path, nextSource, nextTarget)
    }

    private fun executeVectorToVector(
        treeCommand: InnerTreeCmd,
        source: Node,
        target: Node,
        path: MutableList<AbstractTreeCmd>,
        executor: TreeCmdChain
    )
    {
        if (treeCommand.targetSelector.type == TargetSelectorType.OVERWRITE_ID)
        {
            executeVectorToVectorUsingKnownIds(treeCommand, source, target, path, executor)
        } else
        {
            executeVectorToVectorUsingIterator(treeCommand, source, target, path, executor)
        }
    }

    private fun executeVectorToVectorUsingIterator(
        treeCommand: InnerTreeCmd,
        source: Node,
        target: Node,
        path: MutableList<AbstractTreeCmd>,
        executor: TreeCmdChain
    )
    {
        val sourceCollection = source.edges(treeCommand.sourceEdgeName) // TODO make use of the selector!
        val targetCollection = target.edges(treeCommand.targetEdgeName) // TODO make use of the selector!
        val indexMapping = executor.context.vectorVariables.getMapping(treeCommand.sourceEdgeName)

        val targetSelectorIterator = treeCommand.targetSelector.iterator(targetCollection)
        for (i in treeCommand.sourceSelector.select(sourceCollection))
        {
            if (targetSelectorIterator.hasNext())
            {
                val nextTargetIndex = targetSelectorIterator.next()
                indexMapping.add(i, nextTargetIndex)
                executor.executeIter(path, sourceCollection[i], targetCollection[nextTargetIndex])
            }
        }
    }

    private fun executeVectorToVectorUsingKnownIds(
        treeCommand: InnerTreeCmd,
        source: Node,
        target: Node,
        path: MutableList<AbstractTreeCmd>,
        executor: TreeCmdChain
    )
    {
        val sourceCollection = source.edges(treeCommand.sourceEdgeName) // TODO make use of the selector!
        val targetCollection = target.edges(treeCommand.targetEdgeName) // TODO make use of the selector!
        val indexMapping = executor.context.vectorVariables.getMapping(treeCommand.sourceEdgeName)

        for (i in treeCommand.sourceSelector.select(sourceCollection))
        {
            val nextTargetIndex = indexMapping.get(i)
            executor.executeIter(path, sourceCollection[i], targetCollection[nextTargetIndex])
        }
    }
}
