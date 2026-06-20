package org.blackburn.lamden.treemodel

class Node : AbstractNode() {
    private val children = mutableListOf<AbstractNode>()

    var value: Any? = null
        set(v) {
            check(children.isEmpty()) { "Node '${name}' hat bereits Children und kann keinen Value annehmen" }
            field = v
        }

    fun isLeaf(): Boolean = children.isEmpty()

    fun allEdges(): List<String> = children.mapNotNull { it.name }

    fun hasEdge(name: String): Boolean = children.any { it.name == name }

    fun findChild(name: String): AbstractNode? = children.find { it.name == name }

    internal fun addChild(child: AbstractNode) {
        child.parentNode = this
        children.add(child)
    }

    internal fun transferChildrenTo(target: Node) {
        for (child in children.toList()) {
            child.parentNode = target
            target.children.add(child)
        }
        children.clear()
    }

    fun removeEdge(name: String) {
        children.removeIf { it.name == name }
    }

    fun edge(name: String): Node {
        check(value == null) { "Node '${this.name}' hat bereits einen Value und kann keine Children annehmen" }
        val existing = children.find { it.name == name }
        if (existing != null) {
            check(existing is Node) { "Edge '${name}' existiert bereits als NodeCollection" }
            return existing
        }
        return Node().also {
            it.name = name
            it.parentNode = this
            children.add(it)
        }
    }

    fun edges(name: String): NodeCollection {
        check(value == null) { "Node '${this.name}' hat bereits einen Value und kann keine Children annehmen" }
        val existing = children.find { it.name == name }
        if (existing != null) {
            check(existing is NodeCollection) { "Edge '${name}' existiert bereits als Node" }
            return existing
        }
        return NodeCollection().also {
            it.name = name
            it.parentNode = this
            children.add(it)
        }
    }

    override fun deepCopy(): Node {
        val copy = Node()
        copy.id = id
        copy.name = name
        copy.value = value
        for (child in children) {
            when (child) {
                is Node -> child.deepCopy().also {
                    it.parentNode = copy
                    copy.children.add(it)
                }
                is NodeCollection -> child.deepCopy().also { colCopy ->
                    colCopy.parentNode = copy
                    colCopy.toList().forEach { it.parentNode = colCopy }
                    copy.children.add(colCopy)
                }
            }
        }
        return copy
    }
}
