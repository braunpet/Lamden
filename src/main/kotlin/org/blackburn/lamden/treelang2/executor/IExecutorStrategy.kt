package org.blackburn.lamden.treelang2.executor

import org.blackburn.lamden.treelang2.AbstractTreeCmd
import org.blackburn.lamden.treelang2.TreeCmdChain
import org.blackburn.lamden.treemodel.Node

interface IExecutorStrategy<in T : AbstractTreeCmd>
{
    fun execute(treeCommand: T, source: Node, target: Node, path : MutableList<AbstractTreeCmd>, executor : TreeCmdChain )
}
