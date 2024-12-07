package org.blackburn.lamden.treelang2.executor.last

import org.apache.commons.jexl3.JexlBuilder
import org.apache.commons.jexl3.MapContext
import org.blackburn.lamden.treelang2.AbstractTreeCmd
import org.blackburn.lamden.treelang2.LastTreeCmd
import org.blackburn.lamden.treelang2.TreeCmdChain
import org.blackburn.lamden.treelang2.executor.IExecutorStrategy
import org.blackburn.lamden.treemodel.Node

interface IExecutorLastStrategy: IExecutorStrategy<LastTreeCmd>
{
    override fun execute(
        treeCommand: LastTreeCmd,
        source: Node,
        target: Node,
        path: MutableList<AbstractTreeCmd>,
        executor: TreeCmdChain
    )

    fun evaluateValueExpression( treeCommand: LastTreeCmd, node: Node, sourceEdgeName : String ) : Any?
    {
        if( treeCommand.valueExpression.isNotEmpty() )
        {
            val jexlExpression = JexlBuilder().create().createExpression(treeCommand.valueExpression)
            return jexlExpression.evaluate(createContextMap(node, sourceEdgeName))
        }
        else
        {
            return node.edge(sourceEdgeName).value
        }
    }

    private fun createContextMap( node: Node, sourceEdgeName: String ): MapContext
    {
        val context = MapContext()

        if( sourceEdgeName.isNotEmpty() )
        {
            context.set("it", node.edge(sourceEdgeName).value )
        }
        else
        {
            for( e in node.allEdges() )
            {
                context.set( e, node.edge(e).value )
            }
        }

        return context
    }
}
