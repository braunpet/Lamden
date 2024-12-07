package org.blackburn.lamden.treelang2.selector.targetselector

import org.blackburn.lamden.treemodel.NodeCollection

class TargetAppendIterator(private val targetCollection : NodeCollection,
                           private val targetSelector: TargetSelector)
    : AbstractTargetSelectorIterator(targetCollection,targetSelector)
{
    override fun hasNext(): Boolean
    {
        return true
    }

    override fun next(): Int
    {
        return targetCollection.size()
    }
}
