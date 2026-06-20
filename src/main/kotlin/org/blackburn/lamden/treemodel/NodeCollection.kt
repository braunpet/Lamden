package org.blackburn.lamden.treemodel

class NodeCollection : AbstractNode() {
    private val nodes = mutableListOf<Node>()

    fun size(): Int = nodes.size

    fun toList(): List<Node> = nodes.toList()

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

    internal fun addNode(node: Node) {
        node.parentNode = this.parentNode
        nodes.add(node)
    }

    fun deepCopy(): NodeCollection {
        val copy = NodeCollection()
        copy.id = id
        copy.name = name
        for (node in nodes) {
            copy.nodes.add(node.deepCopy())
        }
        return copy
    }
}
