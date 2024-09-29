package org.blackburn.lamden.treemodel

class NodeCollection : AbstractNode() {
    var nodes = mutableListOf<Node>()

    fun size(): Int {
        return nodes.size
    }

    fun remove( index : Int )
    {
        this.nodes.removeAt(index)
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
