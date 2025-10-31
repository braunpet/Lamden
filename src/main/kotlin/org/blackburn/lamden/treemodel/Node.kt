package org.blackburn.lamden.treemodel

class Node() : AbstractNode() {
    var edges = mutableMapOf<String, AbstractNode>()
    var value : Any? = null
    var parentNode: Node? = null

    constructor(parentNode: Node) : this()
    {
        this.parentNode = parentNode
    }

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

    fun removeEdge( name : String ) {
        edges -= name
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

    fun toMap(): Map<String, Any> {
        val map = mutableMapOf<String, Any>()
        edges.forEach { (key, value) ->
            if( value is Node ) {
                if( value.isLeaf() && value.value != null ) {
                    map[key] = value.value as Any
                } else {
                    map[key] = value.toMap()
                }
            } else if( value is NodeCollection ) {
                val collection = mutableListOf<Map<String, Any>>()
                for( i in 0 until value.size() ) {
                    collection.add(value[i].toMap())
                }
                map[key] = collection
            }
        }
        return map
    }
}
