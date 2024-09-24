package org.blackburn.lamden.treelang

import org.blackburn.lamden.treemodel.Node

class ExecuteSplitFunctionCommand : AbstractCommand()
{
    override fun execute(tree: Node): Node
    {
        return executeInternal(tree)
    }

    private fun executeInternal(tree: Node): Node
    {
        if (tree.isLeaf())
        {
            val theValues = tree.value.toString().split(",")
            val result = Node()
            for (i in theValues.indices)
            {
                result.edges("hidden")[i].edge("hidden").value = theValues[i]
            }
            return result
        } else
        {
            val edges = tree.allEdges()
            if (edges.size > 1)
            {
                throw IllegalArgumentException("Tree must have only one edge")
            }

            if (tree.hasSimpleEdge(edges[0]))
            {
                return executeInternal(tree.edge(edges[0]))
            } else
            {
                throw IllegalArgumentException("Tree has a collection edge")
            }
        }
    }
}
