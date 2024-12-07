package org.blackburn.lamden.treelang2.selector.targetselector

import org.blackburn.lamden.treemodel.Node
import org.blackburn.lamden.treemodel.NodeCollection

class TargetInsertIterator(
    private val targetCollection: NodeCollection,
    private val targetSelector: TargetSelector
) : AbstractTargetSelectorIterator(targetCollection, targetSelector)
{
    private var nextIndexToInsertAt = targetSelector.startIndex

    override fun hasNext(): Boolean
    {
        return true
    }

    override fun next(): Int
    {
        targetCollection.nodes.add(nextIndexToInsertAt, Node() )
        return nextIndexToInsertAt++
    }
}
