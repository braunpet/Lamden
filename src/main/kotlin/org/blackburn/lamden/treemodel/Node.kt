package org.blackburn.lamden.treemodel

class Node() : AbstractNode() {
    var children = mutableMapOf<String, AbstractNode>()
    var parentNode: Node? = null

    constructor(parentNode: Node) : this()
    {
        this.parentNode = parentNode
    }

    fun isLeaf(): Boolean {
        return children.isEmpty()
    }

    fun allEdges() : List<String> {
        return children.keys.toList()
    }

    fun hasEdge(name: String): Boolean {
        return children.containsKey(name)
    }

    fun hasCollectionEdge(name: String): Boolean {
        return children.containsKey(name) && children[name] is NodeCollection
    }

    fun hasSimpleEdge(name: String): Boolean {
        return children.containsKey(name) && children[name] is Node
    }

    fun hasValueEdge(name: String): Boolean {
        return children.containsKey(name) && children[name] is ValueNode
    }

    fun addEdge( name: String, node : Node ) {
        children += name to node
    }

    fun removeEdge( name : String ) {
        children -= name
    }

    fun set(name: String, value: Any) {
        val valueNode = ValueNode(value)
        valueNode.parentNode = this
        children[name] = valueNode
    }

    fun getValue(name: String): Any? {
        return (children[name] as? ValueNode)?.value
    }

    fun edge(name: String): Node {
        if (!children.containsKey(name)) {
            val node = Node()
            node.parentNode = this
            children += name to node
            return node
        }
        return children[name]!! as Node
    }

    fun edges(name: String): NodeCollection {
        if (!children.containsKey(name)) {
            val node = NodeCollection()
            node.parentNode = this
            children += name to node
            return node
        }
        return children[name]!! as NodeCollection
    }

    fun toMap(): Map<String, Any> {
        val map = mutableMapOf<String, Any>()
        children.forEach { (key, child) ->
            when (child) {
                is ValueNode -> map[key] = child.value
                is Node -> map[key] = child.toMap()
                is NodeCollection -> map[key] = child.nodes.map { it.toMap() }
            }
        }
        return map
    }
}
