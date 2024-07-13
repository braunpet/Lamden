package org.blackburn.lamden.treemodel

class NodeCollection : AbstractNode() {
    var nodes = listOf<Node>()

    fun size(): Int {
        return nodes.size
    }

    operator fun get(i: Int): Node {
        if( i >= nodes.size ) {
            for( j in nodes.size..i ) {
                nodes += Node()
            }
        }
        return nodes[i]
    }
}