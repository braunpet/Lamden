package org.blackburn.lamden.treelang

import org.blackburn.lamden.treemodel.Node

/**
 * This class copies a subtree from a source tree to a target tree.
 */
class CopySubtreeCommand(private val path: Path) : AbstractCommand()
{
    override fun execute(tree: Node): Node
    {
        val resultTree = Node()
        executeInternal(tree, resultTree, path.pattern)
        //prune2(resultTree )
        return resultTree
    }

    private fun prune2(source: Node)
    {
        if (source.edges.isEmpty())
        {
            source.prune = source.value == null
        } else if (source.edges.isNotEmpty())
        {
            for (edge in source.allEdges())
            {
                if (source.hasSimpleEdge(edge))
                {
                    prune2( source.edge( edge ) )
                    if( source.edge( edge ).prune )
                    {
                        source.removeEdge(edge)
                    }
                } else if (source.hasCollectionEdge(edge))
                {
                    val nodeCollection = source.edges(edge)
                    val pruneIndices = mutableSetOf<Int>()
                    for (i in 0 until nodeCollection.size())
                    {
                        prune2(nodeCollection[i])
                        if( nodeCollection[i].prune )
                        {
                            pruneIndices += i
                        }
                    }
                    for( i in pruneIndices.sortedDescending() )
                    {
                        nodeCollection.remove(i)
                    }
                    if( nodeCollection.size() == 0 )
                    {
                        source.prune = true
                        source.removeEdge(edge)
                    }
                }
            }
        }
    }

    private fun prune(source: Node, target: Node)
    {
        if (source.isLeaf())
        {
            target.value = source.value
        } else
        {
            val edges = source.allEdges()

            for (edge in edges)
            {
                if (source.hasSimpleEdge(edge))
                {
                    val nextSource = source.edge(edge)
                    if (nextSource.edges.isNotEmpty() || nextSource.value != null)
                    {
                        val nextTarget = target.edge(edge)
                        prune(nextSource, nextTarget)
                    }
                } else if (source.hasCollectionEdge(edge))
                {
                    val nodeCollection = source.edges(edge)
                    var targetIndex = 0
                    for (i in 0 until nodeCollection.size())
                    {
                        val nextSource = nodeCollection[i]
                        if (nextSource.edges.isNotEmpty() || nextSource.value != null)
                        {
                            val nextTarget = target.edges(edge)[targetIndex++]
                            prune(nextSource, nextTarget)
                        }
                    }
                }
            }
        }
    }

    private fun executeInternal(sourceTree: Node, target: Node, path: List<EdgePattern>)
    {
        var currentSourceNode = sourceTree
        var currentTargetNode = target

        if (path.isNotEmpty())
        {
            val edge = path[0]
            if (currentSourceNode.hasEdge(edge.varNamePattern))
            {
                if (currentSourceNode.hasCollectionEdge(edge.varNamePattern))
                {
                    val currentSourceNodeCollection = currentSourceNode.edges(edge.varNamePattern)
                    val currentTargetNodeCollection = currentTargetNode.edges(edge.varNamePattern)
                    var targetIndex = 0
                    for (i in 0 until currentSourceNodeCollection.size())
                    {
                        if (edge.filter.invoke(currentSourceNodeCollection[i]))
                        {
                            executeInternal(
                                currentSourceNodeCollection[i],
                                currentTargetNodeCollection[targetIndex++],
                                path.drop(1)
                            )
                        }
                    }
                } else
                {
                    currentTargetNode = currentTargetNode.edge(edge.varNamePattern)
                    currentSourceNode = currentSourceNode.edge(edge.varNamePattern)
                    executeInternal(currentSourceNode, currentTargetNode, path.drop(1))
                }
            } else
            {
                currentTargetNode.prune = true
            }
        }

        currentTargetNode.value = currentSourceNode.value
    }
}
