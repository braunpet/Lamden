package org.blackburn.lamden.treelang2.context

class CollectionMapping
{
    private var sourceToTargetMapping = mutableMapOf<Int, Int>()

    fun add(source: Int, target: Int)
    {
        sourceToTargetMapping[source] = target
    }

    fun get( source: Int ) : Int
    {
        return sourceToTargetMapping[source] ?: -1
    }
}
