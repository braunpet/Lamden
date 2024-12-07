package org.blackburn.lamden.treelang2.selector.targetselector

import org.blackburn.lamden.treemodel.NodeCollection

abstract class AbstractTargetSelectorIterator(private val targetCollection : NodeCollection,
                                              private val targetSelector: TargetSelector)
{
    abstract fun hasNext(): Boolean
    abstract fun next(): Int
}
