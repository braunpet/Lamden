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
}
