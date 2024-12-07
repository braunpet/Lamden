package org.blackburn.lamden.treelang2.executor.inner

import org.blackburn.lamden.treelang2.AbstractTreeCmd
import org.blackburn.lamden.treelang2.InnerTreeCmd
import org.blackburn.lamden.treelang2.TreeCmdChain
import org.blackburn.lamden.treelang2.executor.IExecutorStrategy
import org.blackburn.lamden.treemodel.Node

interface IExecutorInnerStrategy : IExecutorStrategy<InnerTreeCmd>
{
    override fun execute(
        treeCommand: InnerTreeCmd,
        source: Node,
        target: Node,
        path: MutableList<AbstractTreeCmd>,
        executor: TreeCmdChain)
}
