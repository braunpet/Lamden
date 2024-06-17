package org.lamden.treemodel

class Node : AbstractNode() {
    var edges = mapOf<String, AbstractNode>()
    var value : Any? = null

    fun hasEdge(name: String): Boolean {
        return edges.containsKey(name)
    }

    fun hasCollectionEdge(name: String): Boolean {
        return edges.containsKey(name) && edges[name] is NodeCollection
    }

    fun hasValue(): Boolean {
        return value != null
    }

    fun hasSimpleEdge(name: String): Boolean {
        return edges.containsKey(name) && edges[name] is Node
    }

    fun edge(name: String): Node {
        type = NodeType.INNER
        if (!edges.containsKey(name)) {
            val node = Node()
            edges += name to node
            return node
        }
        return edges[name]!! as Node
    }

    fun renameEdge(oldName: String, newName: String) {
        if (edges.containsKey(oldName)) {
            val node = edges[oldName]!!
            edges -= oldName
            edges += newName to node
        }
    }

    fun edges(name: String): NodeCollection {
        type = NodeType.INNER
        if (!edges.containsKey(name)) {
            val node = NodeCollection()
            edges += name to node
            return node
        }
        return edges[name]!! as NodeCollection
    }

}