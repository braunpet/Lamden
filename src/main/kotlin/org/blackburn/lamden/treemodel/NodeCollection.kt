package org.blackburn.lamden.treemodel

class NodeCollection() : AbstractNode() {
    var nodes = mutableListOf<Node>()
    var parentNode: Node? = null

    constructor( parent : Node ) : this() {
        this.parentNode = parent
    }

    fun size(): Int {
        return nodes.size
    }

    fun remove( index : Int )
    {
        this.nodes.removeAt(index)
    }

    operator fun get(i: Int): Node {
        return nodes[i]
    }

    fun add(): Node {
        val newNode = Node()
        newNode.parentNode = this.parentNode
        nodes += newNode
        return newNode
    }
}
