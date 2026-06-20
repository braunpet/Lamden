package org.blackburn.lamden.optics

import org.blackburn.lamden.treemodel.Node
import org.blackburn.lamden.treemodel.NodeCollection

class Zipper private constructor(private val focus: Node) {

    // --- Navigation ---

    fun down(name: String): Zipper =
        Zipper((focus.findChild(name) as? Node) ?: error("'$name' ist kein Node"))

    fun element(collectionName: String, index: Int): Zipper {
        val col = (focus.findChild(collectionName) as? NodeCollection)
            ?: error("'$collectionName' ist keine NodeCollection")
        return Zipper(col.toList().getOrElse(index) { error("Index $index nicht vorhanden") })
    }

    fun up(): Zipper =
        Zipper(focus.parentNode ?: error("Bereits an der Wurzel"))

    // --- Modifikationen (Cursor bleibt, Baum wird direkt verändert) ---

    // Zieht eine neue Zwischenebene ein: alle Kinder des Cursors wandern in den neuen Knoten.
    fun insertLevel(name: String): Zipper {
        check(focus.value == null) { "insertLevel ist nicht möglich auf einem Value-Knoten" }
        val intermediate = Node().also { it.name = name }
        focus.transferChildrenTo(intermediate)
        focus.addChild(intermediate)
        return this
    }

    fun addEdge(name: String): Zipper {
        focus.edge(name)
        return this
    }

    fun setValue(value: Any?): Zipper {
        focus.value = value
        return this
    }

    fun rename(newName: String): Zipper {
        focus.name = newName
        return this
    }

    // Entfernt den fokussierten Knoten und bewegt den Cursor zum Elternknoten.
    fun remove(): Zipper {
        val parent = focus.parentNode ?: error("Kann die Wurzel nicht löschen")
        parent.removeEdge(focus.name ?: error("Kann unbenannten Knoten nicht löschen"))
        return Zipper(parent)
    }

    // Fügt ein neues Element zur genannten NodeCollection hinzu und bewegt den Cursor dorthin.
    fun addElement(collectionName: String): Zipper {
        val col = (focus.findChild(collectionName) as? NodeCollection)
            ?: error("'$collectionName' ist keine NodeCollection")
        return Zipper(col.add())
    }

    fun removeElement(collectionName: String, index: Int): Zipper {
        val col = (focus.findChild(collectionName) as? NodeCollection)
            ?: error("'$collectionName' ist keine NodeCollection")
        col.remove(index)
        return this
    }

    // --- Extraktion ---

    fun node(): Node = focus

    fun root(): Node {
        var current = focus
        while (current.parentNode != null) current = current.parentNode!!
        return current
    }

    companion object {
        operator fun invoke(root: Node): Zipper = Zipper(root)
    }
}
