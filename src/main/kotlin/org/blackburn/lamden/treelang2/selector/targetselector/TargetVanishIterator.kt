package org.blackburn.lamden.treelang2.selector.targetselector

import org.blackburn.lamden.treemodel.NodeCollection

class TargetVanishIterator(
    private val targetCollection: NodeCollection,
    private val targetSelector: TargetSelector
) : AbstractTargetSelectorIterator(targetCollection, targetSelector)
{
    override fun hasNext(): Boolean
    {
        return false
    }

    override fun next(): Int
    {
        throw IllegalStateException()
    }
}
