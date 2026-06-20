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
            nodes.add(Node().also { it.parentNode = this })
        }
        return nodes[i]
    }

    fun add(): Node {
        val newNode = Node()
        newNode.parentNode = this
        nodes.add(newNode)
        return newNode
    }

    fun addAt(index: Int): Node {
        val newNode = Node()
        newNode.parentNode = this
        nodes.add(index, newNode)
        return newNode
    }

    internal fun addNode(node: Node) {
        node.parentNode = this
        nodes.add(node)
    }

    override fun deepCopy(): NodeCollection {
        val copy = NodeCollection()
        copy.id = id
        copy.name = name
        for (node in nodes) {
            copy.nodes.add(node.deepCopy().also { it.parentNode = copy })
        }
        return copy
    }
}
