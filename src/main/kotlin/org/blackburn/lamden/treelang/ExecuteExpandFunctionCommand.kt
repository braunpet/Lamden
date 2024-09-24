package org.blackburn.lamden.treelang

import org.blackburn.lamden.treemodel.Node

class ExecuteExpandFunctionCommand(private val context: Map<String, Int>, private vararg val dimensions: Node) :
    AbstractCommand()
{
    private var listOfDimensions: List<Node> = listOf()

    override fun execute(tree: Node): Node
    {
        if (tree.isLeaf())
        {
            val returnValue = Node()
            executeInternal(returnValue, tree, 0)
            return returnValue
        } else
        {
            throw IllegalArgumentException("Leaf is not a node collection")
        }
    }

    private fun executeInternal(returnValue: Node, tree: Node, dimIndex: Int)
    {
        if (dimIndex == dimensions.size )
        {
            returnValue.edge("hidden").value = tree.value
        } else
        {
            for (i in 0..<size(dimIndex))
            {
                executeInternal( returnValue.edges("hidden")[i], tree, dimIndex+1)
            }
        }
    }

    private fun size(dimIndex: Int): Int
    {
        val dimParam = dimensions[dimIndex]
        when (dimParam.value)
        {
            is Int ->
            {
                return dimParam.value as Int
            }

            is String ->
            {
                val s = dimParam.value as String
                return s.toIntOrNull() ?: context.getOrDefault(s, 0)
            }

            else ->
            {
                return 0
            }
        }
    }
}
