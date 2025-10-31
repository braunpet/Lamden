package org.blackburn.lamden.zipper

import org.blackburn.lamden.treemodel.Node
import org.blackburn.lamden.treemodel.Tree

class TreeZipper(
    val currentNode: Node,
    private val path: List<Breadcrumb> = emptyList()
)
{
    data class Breadcrumb(
        val parent: Node,
        val edgeName: String
    )

    companion object {
        fun fromTree(tree: Tree): TreeZipper {
            return TreeZipper(tree.root)
        }
    }

    // Navigation nach unten zu einem Kind-Knoten
    fun down(edgeName: String): TreeZipper? {
        if (!currentNode.hasEdge(edgeName)) {
            return null
        }
        val childNode = currentNode.edge(edgeName)
        val breadcrumb = Breadcrumb(currentNode, edgeName)
        return TreeZipper(childNode, path + breadcrumb)
    }

    // Navigation nach oben zum Eltern-Knoten
    fun up(): TreeZipper? {
        if (path.isEmpty()) {
            return null
        }
        val breadcrumb = path.last()
        return TreeZipper(breadcrumb.parent, path.dropLast(1))
    }

    // Navigation zur Wurzel
    fun root(): TreeZipper {
        return if (path.isEmpty()) {
            this
        } else {
            up()?.root() ?: this
        }
    }

    // Prüft, ob dies die Wurzel ist
    fun isRoot(): Boolean {
        return path.isEmpty()
    }

    // Prüft, ob dies ein Blatt-Knoten ist
    fun isLeaf(): Boolean {
        return currentNode.isLeaf()
    }

    // Gibt den aktuellen Pfad als Liste von Edge-Namen zurück
    fun getPath(): List<String> {
        return path.map { it.edgeName }
    }

    // Aktualisiert den aktuellen Knoten und gibt einen neuen Zipper zurück
    fun update(newNode: Node): TreeZipper {
        return TreeZipper(newNode, path)
    }

    // Setzt einen Wert am aktuellen Knoten
    fun setValue(value: Any?): TreeZipper {
        val updatedNode = currentNode.apply { this.value = value }
        return TreeZipper(updatedNode, path)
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
