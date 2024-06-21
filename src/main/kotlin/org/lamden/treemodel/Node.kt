package org.lamden.treemodel

class Node : AbstractNode() {
    var edges = mapOf<String, AbstractNode>()
    var value : Any? = null

    fun isLeaf(): Boolean {
        return edges.isEmpty()
    }

    fun allEdges() : List<String> {
        return edges.keys.toList()
    }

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

    fun addEdge( name: String, node : Node ) {
        edges += name to node
    }

    fun edge(name: String): Node {
        if (!edges.containsKey(name)) {
            val node = Node()
            edges += name to node
            return node
        }
        return edges[name]!! as Node
    }

    fun edges(name: String): NodeCollection {
        if (!edges.containsKey(name)) {
            val node = NodeCollection()
            edges += name to node
            return node
        }
        return edges[name]!! as NodeCollection
    }
}