package org.blackburn.lamden.treelang2.selector.sourceselector

import org.apache.commons.jexl3.JexlBuilder
import org.apache.commons.jexl3.MapContext
import org.blackburn.lamden.treemodel.Node
import org.blackburn.lamden.treemodel.NodeCollection

class SourceSelector
{
    var type: SourceSelectorType = SourceSelectorType.ALL
    var startIndex = 0
    var steps = 1
    var lastIndex = -1
    var hasPropertyName = ""
    var selectExpression = ""

    fun select(nodeCollection: NodeCollection): List<Int>
    {
        return when (type)
        {
            SourceSelectorType.ALL -> createAll(nodeCollection)
            SourceSelectorType.SLICE -> createSlice(nodeCollection)
            SourceSelectorType.HAS -> createHas(nodeCollection)
            SourceSelectorType.SELECT -> createSelect(nodeCollection)
            else -> emptyList()
        }
    }

    private fun createSelect(nodeCollection: NodeCollection): List<Int>
    {
        if( selectExpression.isEmpty() )
        {
            return emptyList()
        }

        val returnValue = mutableListOf<Int>()
        val jexlEngine = JexlBuilder().create()
        val jexlExpression = jexlEngine.createExpression(selectExpression)

        for (i in 0..<nodeCollection.size())
        {
            var jexlContext = createMapContext(nodeCollection[i])
            if( jexlExpression.evaluate( jexlContext ) as Boolean )
            {
                returnValue.add(i)
            }
        }

        return returnValue
    }

    private fun createMapContext(node: Node): MapContext
    {
        val returnValue = MapContext()
        for( key in node.allEdges() )
        {
            returnValue.set(key, node.edge(key).value )
        }
        return returnValue
    }

    // TODO das muss noch getestet werden
    private fun createHas(nodeCollection: NodeCollection): List<Int>
    {
        val returnValue = mutableListOf<Int>()
        for (i in 0..<nodeCollection.nodes.size)
        {
            if (nodeCollection[i].hasEdge(hasPropertyName))
            {
                returnValue.add(i)
            }
        }
        return returnValue
    }

    private fun createAll(nodeCollection: NodeCollection): List<Int>
    {
        return (0..<nodeCollection.size()).toList()
    }

    /* TODO nutze die schreibweise aus JQ für Slices */
    private fun createSlice(nodeCollection: NodeCollection): List<Int>
    {
        val stop = if (lastIndex == -1) nodeCollection.size() - 1 else lastIndex
        return (startIndex..stop step steps).toList()
    }

    private fun sliceIndices(start: Int?, stop: Int?, step: Int?, length: Int): Sequence<Int> {
        require(step != 0) { "Step must not be zero" }

        val effectiveStep = step ?: 1
        val effectiveStart = start?.let { if (it < 0) it + length else it } ?: if (effectiveStep > 0) 0 else length - 1
        val effectiveStop = stop?.let { if (it < 0) it + length else it } ?: if (effectiveStep > 0) length else -1

        return sequence {
            var current = effectiveStart
            if (effectiveStep > 0) {
                while (current in 0 until length && current < effectiveStop) {
                    yield(current)
                    current += effectiveStep
                }
            } else {
                while (current in 0 until length && current > effectiveStop) {
                    yield(current)
                    current += effectiveStep
                }
            }
        }
    }
}
