package org.blackburn.lamden.treelang2.selector.targetselector

import org.blackburn.lamden.treemodel.NodeCollection

class TargetOverwriteSliceIterator(
    private val targetCollection: NodeCollection,
    private val targetSelector: TargetSelector
) : AbstractTargetSelectorIterator(targetCollection, targetSelector)
{
    private var indexSliceIterator: Sequence<Int>
    private var iterator : Iterator<Int>

    init
    {
        indexSliceIterator = createSequence(targetSelector)
        iterator = indexSliceIterator.iterator()
    }

    override fun hasNext(): Boolean
    {
        return iterator.hasNext()
    }

    override fun next(): Int
    {
        return iterator.next()
    }

    private fun createSequence(targetSelector: TargetSelector): Sequence<Int>
    {
        return intRangeSequence(targetSelector.startIndex, targetSelector.lastIndex, targetSelector.steps)
    }

    private fun intRangeSequence(start: Int, stop: Int, step: Int): Sequence<Int> = sequence {
        var current = start
        while (stop == -1 || current < stop)
        {
            yield(current)
            current += step
        }
    }
}
