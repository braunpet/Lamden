package org.blackburn.lamden.treelang2.context

class VectorVariables
{
    private var collectionMapping = mutableMapOf<String, CollectionMapping>()

    fun getMapping(name:String) : CollectionMapping
    {
        return collectionMapping.getOrPut(name) { CollectionMapping() }
    }

    fun add( name: String, source : Int, target : Int)
    {
        val collectionMapping = getMapping(name)
        collectionMapping.add(source, target)
    }

    fun clear()
    {
        collectionMapping.clear()
    }
}
