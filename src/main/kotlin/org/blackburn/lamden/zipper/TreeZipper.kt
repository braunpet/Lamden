package org.blackburn.lamden.zipper

import org.blackburn.lamden.treemodel.Node
import org.blackburn.lamden.treemodel.Tree

class TreeZipper(
    val currentNode: Node
)
{
    companion object {
        fun fromTree(tree: Tree): TreeZipper {
            return TreeZipper(tree.root)
        }
    }

    // Navigation nach unten zu einem Kind-Knoten
    fun down(edgeName: String): TreeZipper? {
        if (!currentNode.hasSimpleEdge(edgeName)) {
            return null
        }
        val childNode = currentNode.edge(edgeName)
        return TreeZipper(childNode)
    }

    // Navigation nach unten zu einer NodeCollection
    fun downToCollection(edgeName: String): CollectionZipper? {
        if (!currentNode.hasCollectionEdge(edgeName)) {
            return null
        }
        val collection = currentNode.edges(edgeName)
        if (collection.size() == 0) {
            return null
        }
        return CollectionZipper(collection)
    }

    // Navigation nach oben zum Eltern-Knoten
    fun up(): TreeZipper? {
        val parent = currentNode.parentNode ?: return null
        return TreeZipper(parent)
    }

    // Navigation zur Wurzel
    fun root(): TreeZipper {
        return if (currentNode.parentNode == null) {
            this
        } else {
            up()?.root() ?: this
        }
    }

    // Prüft, ob dies die Wurzel ist
    fun isRoot(): Boolean {
        return currentNode.parentNode == null
    }

    // Prüft, ob dies ein Blatt-Knoten ist
    fun isLeaf(): Boolean {
        return currentNode.isLeaf()
    }

    // Gibt den aktuellen Pfad als Liste von Edge-Namen zurück
    fun getPath(): List<String> {
        val path = mutableListOf<String>()
        var current = currentNode
        var parent = current.parentNode

        while (parent != null) {
            // Finde den Edge-Namen, der von parent zu current führt
            val edgeName = parent.children.entries.find { it.value == current }?.key
            if (edgeName != null) {
                path.add(0, edgeName)
            }
            current = parent
            parent = current.parentNode
        }

        return path
    }

    // Aktualisiert den aktuellen Knoten und gibt einen neuen Zipper zurück
    fun update(newNode: Node): TreeZipper {
        return TreeZipper(newNode)
    }

    // Navigiert zu einem Geschwister-Knoten (falls vorhanden)
    fun sibling(edgeName: String): TreeZipper? {
        return up()?.down(edgeName)
    }

    // Gibt alle verfügbaren Kanten vom aktuellen Knoten zurück
    fun availableEdges(): List<String> {
        return currentNode.allEdges()
    }

    // Findet einen Knoten anhand eines Pfades
    fun find(pathSegments: List<String>): TreeZipper? {
        var current: TreeZipper? = this
        for (segment in pathSegments) {
            current = current?.down(segment)
            if (current == null) return null
        }
        return current
    }

    // Convenience-Methode für Pfade mit varargs
    fun find(vararg pathSegments: String): TreeZipper? {
        return find(pathSegments.toList())
    }
}
