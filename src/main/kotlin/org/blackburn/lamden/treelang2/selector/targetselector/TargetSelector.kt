package org.blackburn.lamden.treelang2.selector.targetselector

import org.blackburn.lamden.treemodel.NodeCollection

class TargetSelector
{
    var type: TargetSelectorType = TargetSelectorType.APPEND
    var startIndex = 0
    var steps = 1
    var lastIndex = -1

    fun iterator(targetCollection: NodeCollection): AbstractTargetSelectorIterator
    {
        return when (type)
        {
            TargetSelectorType.APPEND -> TargetAppendIterator(targetCollection, this)
            TargetSelectorType.OVERWRITE_SLICE -> TargetOverwriteSliceIterator(targetCollection, this )
            TargetSelectorType.INSERT -> TargetInsertIterator(targetCollection, this )
            else -> TargetVanishIterator(targetCollection, this )
        }
    }
}
