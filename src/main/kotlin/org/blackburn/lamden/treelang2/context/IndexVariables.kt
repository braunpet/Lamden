package org.blackburn.lamden.treelang2.context

class IndexVariables
{
    private var variableToIndexValue = mutableMapOf<String, Int>()

    fun set( variableName : String, indexValue : Int )
    {
        variableToIndexValue[variableName] = indexValue
    }

    fun get( variableName : String ): Int
    {
        return variableToIndexValue[ variableName ] ?: -1
    }

    fun clear()
    {
        variableToIndexValue = mutableMapOf()
    }
}
