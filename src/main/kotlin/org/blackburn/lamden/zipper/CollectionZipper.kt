package org.blackburn.lamden.zipper

import org.blackburn.lamden.treemodel.Node
import org.blackburn.lamden.treemodel.NodeCollection

class CollectionZipper(
    val collection: NodeCollection,
    val currentIndex: Int = 0
) {
    // Gibt den aktuellen Knoten zurück
    fun current(): Node = collection[currentIndex]

    // Navigation zum nächsten Element in der Collection
    fun next(): CollectionZipper? {
        if (currentIndex + 1 >= collection.size()) return null
        return CollectionZipper(collection, currentIndex + 1)
    }

    // Navigation zum vorherigen Element in der Collection
    fun previous(): CollectionZipper? {
        if (currentIndex == 0) return null
        return CollectionZipper(collection, currentIndex - 1)
    }

    // Navigation zu einem bestimmten Index
    fun toIndex(index: Int): CollectionZipper? {
        if (index < 0 || index >= collection.size()) return null
        return CollectionZipper(collection, index)
    }

    // Navigation zum ersten Element
    fun first(): CollectionZipper {
        return CollectionZipper(collection, 0)
    }

    // Navigation zum letzten Element
    fun last(): CollectionZipper? {
        if (collection.size() == 0) return null
        return CollectionZipper(collection, collection.size() - 1)
    }

    // Konvertiert zu einem TreeZipper am aktuellen Knoten
    fun toTreeZipper(): TreeZipper {
        return TreeZipper(current())
    }

    // Gibt die Größe der Collection zurück
    fun size(): Int = collection.size()

    // Prüft, ob dies das erste Element ist
    fun isFirst(): Boolean = currentIndex == 0

    // Prüft, ob dies das letzte Element ist
    fun isLast(): Boolean = currentIndex == collection.size() - 1

    // Prüft, ob ein nächstes Element existiert
    fun hasNext(): Boolean = currentIndex + 1 < collection.size()

    // Prüft, ob ein vorheriges Element existiert
    fun hasPrevious(): Boolean = currentIndex > 0

    // Gibt den aktuellen Index zurück
    fun index(): Int = currentIndex

    // Navigation nach oben zum Eltern-Knoten der Collection
    fun up(): TreeZipper? {
        val parent = collection.parentNode ?: return null
        return TreeZipper(parent)
    }

    // Iteriert über alle Elemente der Collection
    fun forEach(action: (Node, Int) -> Unit) {
        for (i in 0 until collection.size()) {
            action(collection[i], i)
        }
    }

    // Map-Operation über die Collection
    fun <R> map(transform: (Node, Int) -> R): List<R> {
        val result = mutableListOf<R>()
        for (i in 0 until collection.size()) {
            result.add(transform(collection[i], i))
        }
        return result
    }

    // Filter-Operation über die Collection
    fun filter(predicate: (Node, Int) -> Boolean): List<CollectionZipper> {
        val result = mutableListOf<CollectionZipper>()
        for (i in 0 until collection.size()) {
            if (predicate(collection[i], i)) {
                result.add(CollectionZipper(collection, i))
            }
        }
        return result
    }

    // Findet das erste Element, das ein Prädikat erfüllt
    fun find(predicate: (Node, Int) -> Boolean): CollectionZipper? {
        for (i in 0 until collection.size()) {
            if (predicate(collection[i], i)) {
                return CollectionZipper(collection, i)
            }
        }
        return null
    }
}
