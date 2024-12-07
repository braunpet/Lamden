package org.blackburn.lamden.treelang2

import org.blackburn.lamden.treelang2.context.Context
import org.blackburn.lamden.treemodel.Node

class TreeCmdChain(vararg cmd: InnerTreeCmd, last: LastTreeCmd, val context : Context = Context() )
{
    private val commandChain : MutableList<AbstractTreeCmd> = mutableListOf()

    init {
        commandChain.addAll( mutableListOf(*cmd))
        commandChain.add( last)
    }

    fun execute(source: Node): Node
    {
        val target = Node()
        executeIter(commandChain, source, target )
        return target
    }

    fun execute( source: Node, target: Node ): Node
    {
        executeIter(commandChain, source, target )
        return target
    }

    fun executeIter( path: MutableList<AbstractTreeCmd>, source : Node, target: Node)
    {
        if( path.size > 0 )
        {
            path.first().execute(source, target, dropFirst( path ), this )
        }
    }

    private fun dropFirst(path: MutableList<AbstractTreeCmd>): MutableList<AbstractTreeCmd>
    {
        return if (path.size > 1) path.drop(1).toMutableList() else mutableListOf()
    }
}
