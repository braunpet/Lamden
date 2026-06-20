package org.blackburn.lamden.optics

import org.blackburn.lamden.treemodel.AbstractNode
import org.blackburn.lamden.treemodel.Node
import org.blackburn.lamden.treemodel.NodeCollection

class Zipper private constructor(private val focus: AbstractNode) {

    // --- Navigation ---

    fun down(name: String): Zipper {
        val node = focus as? Node ?: error("down() nicht möglich: Fokus ist eine NodeCollection")
        return Zipper(node.findChild(name) ?: error("Kein Kind '$name' gefunden"))
    }

    fun downOrNull(name: String): Zipper? {
        val node = focus as? Node ?: return null
        return node.findChild(name)?.let { Zipper(it) }
    }

    fun at(index: Int): Zipper {
        val col = focus as? NodeCollection ?: error("at() nicht möglich: Fokus ist kein NodeCollection")
        return Zipper(col.toList().getOrElse(index) { error("Index $index nicht vorhanden in '${col.name}'") })
    }

    fun atOrNull(index: Int): Zipper? {
        val col = focus as? NodeCollection ?: return null
        return col.toList().getOrNull(index)?.let { Zipper(it) }
    }

    fun up(): Zipper =
        Zipper(focus.parentNode ?: error("Bereits an der Wurzel"))

    // --- Modifikationen auf Node ---

    fun insertLevel(name: String): Zipper {
        val node = focus as? Node ?: error("insertLevel nicht möglich: Fokus ist eine NodeCollection")
        check(node.value == null) { "insertLevel nicht möglich auf einem Value-Knoten" }
        val intermediate = Node().also { it.name = name }
        node.transferChildrenTo(intermediate)
        node.addChild(intermediate)
        return this
    }

    fun addEdge(name: String): Zipper {
        val node = focus as? Node ?: error("addEdge nicht möglich: Fokus ist eine NodeCollection")
        node.edge(name)
        return this
    }

    fun setValue(value: Any?): Zipper {
        val node = focus as? Node ?: error("setValue nicht möglich: Fokus ist eine NodeCollection")
        node.value = value
        return this
    }

    fun rename(newName: String): Zipper {
        focus.name = newName
        return this
    }

    // Entfernt den fokussierten Node. Falls Parent ein Node ist, wird removeEdge aufgerufen;
    // falls Parent eine NodeCollection, wird das Element aus der Liste entfernt.
    // Cursor bewegt sich in beiden Fällen zum Parent.
    fun remove(): Zipper {
        val node = focus as? Node ?: error("remove() nicht möglich: Fokus ist eine NodeCollection")
        val parent = node.parentNode ?: error("Kann die Wurzel nicht löschen")
        return when (parent) {
            is Node -> {
                parent.removeEdge(node.name ?: error("Kann unbenannten Knoten nicht löschen"))
                Zipper(parent)
            }
            is NodeCollection -> {
                val index = parent.toList().indexOf(node)
                require(index >= 0) { "Knoten nicht in Collection gefunden" }
                parent.remove(index)
                Zipper(parent)
            }
            else -> error("Unbekannter Parent-Typ")
        }
    }

    // --- Modifikationen auf NodeCollection ---

    // Fügt ein neues Element am Ende hinzu und setzt den Cursor auf das neue Element.
    fun add(): Zipper {
        val col = focus as? NodeCollection ?: error("add() nicht möglich: Fokus ist kein NodeCollection")
        return Zipper(col.add())
    }

    // Fügt ein neues Element an der angegebenen Position ein und setzt den Cursor auf das neue Element.
    fun addAt(index: Int): Zipper {
        val col = focus as? NodeCollection ?: error("addAt() nicht möglich: Fokus ist kein NodeCollection")
        return Zipper(col.addAt(index))
    }

    // Wendet action auf jeden Element-Zipper an; Cursor bleibt auf der Collection.
    fun forEach(action: (Zipper) -> Unit): Zipper {
        val col = focus as? NodeCollection ?: error("forEach nicht möglich: Fokus ist kein NodeCollection")
        col.toList().forEach { action(Zipper(it)) }
        return this
    }

    // Entfernt das Element am angegebenen Index; Cursor bleibt auf der Collection.
    fun remove(index: Int): Zipper {
        val col = focus as? NodeCollection ?: error("remove(index) nicht möglich: Fokus ist kein NodeCollection")
        col.remove(index)
        return this
    }

    // Entfernt alle Elemente, für die das Prädikat true liefert; Cursor bleibt auf der Collection.
    fun removeIf(predicate: (Node) -> Boolean): Zipper {
        val col = focus as? NodeCollection ?: error("removeIf nicht möglich: Fokus ist kein NodeCollection")
        col.toList().indices.reversed()
            .filter { predicate(col.toList()[it]) }
            .forEach { col.remove(it) }
        return this
    }

    // --- Extraktion ---

    fun node(): Node = focus as? Node ?: error("Fokus ist eine NodeCollection, nicht ein Node")

    fun current(): AbstractNode = focus

    fun root(): Node {
        var current: AbstractNode = focus
        while (current.parentNode != null) current = current.parentNode!!
        return current as Node
    }

    companion object {
        operator fun invoke(root: Node): Zipper = Zipper(root as AbstractNode)
    }
}
