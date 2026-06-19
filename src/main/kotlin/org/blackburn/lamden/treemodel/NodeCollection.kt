package org.blackburn.lamden.treemodel

class NodeCollection : AbstractNode() {
    private val nodes = mutableListOf<Node>()

    fun size(): Int = nodes.size

    fun remove(index: Int) {
        nodes.removeAt(index)
    }

    operator fun get(i: Int): Node {
        while (i >= nodes.size) {
            nodes.add(Node().also { it.parentNode = this.parentNode })
        }
        return nodes[i]
    }

    fun add(): Node {
        val newNode = Node()
        newNode.parentNode = this.parentNode
        nodes.add(newNode)
        return newNode
    }
}
