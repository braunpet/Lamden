package org.blackburn.lamden.zipper

import org.blackburn.lamden.treemodel.Node
import org.blackburn.lamden.treemodel.Tree
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.assertFalse

class TestTreeZipper {

    @Test
    fun testBasicTreeNavigation() {
        val root = Node()
        root.edge("database").set("name", "TestDB")
        root.edge("database").set("port", 3306)

        val tree = Tree(root)
        val zipper = TreeZipper.fromTree(tree)

        val dbZipper = zipper.down("database")
        assertNotNull(dbZipper)
        assertEquals("TestDB", dbZipper.currentNode.getValue("name"))
        assertEquals(3306, dbZipper.currentNode.getValue("port"))

        val backToRoot = dbZipper.up()
        assertNotNull(backToRoot)
        assertTrue(backToRoot.isRoot())

        assertNull(backToRoot.up())
    }

    @Test
    fun testCollectionNavigation() {
        val root = Node()
        root.edges("resources").add().also { it.set("name", "Person"); it.set("type", "Entity") }
        root.edges("resources").add().also { it.set("name", "Address"); it.set("type", "ValueObject") }
        root.edges("resources").add().set("name", "Contact")

        val tree = Tree(root)
        val zipper = TreeZipper.fromTree(tree)

        val collectionZipper = zipper.downToCollection("resources")
        assertNotNull(collectionZipper)
        assertEquals(3, collectionZipper.size())

        assertEquals("Person", collectionZipper.current().getValue("name"))
        assertTrue(collectionZipper.isFirst())
        assertFalse(collectionZipper.isLast())

        val second = collectionZipper.next()
        assertNotNull(second)
        assertEquals("Address", second.current().getValue("name"))
        assertEquals(1, second.index())

        val backToFirst = second.previous()
        assertNotNull(backToFirst)
        assertEquals("Person", backToFirst.current().getValue("name"))

        val last = collectionZipper.last()
        assertNotNull(last)
        assertEquals("Contact", last.current().getValue("name"))
        assertTrue(last.isLast())

        val middle = collectionZipper.toIndex(1)
        assertNotNull(middle)
        assertEquals("Address", middle.current().getValue("name"))
    }

    @Test
    fun testCollectionToTreeZipperConversion() {
        val root = Node()
        val r0 = root.edges("resources").add()
        r0.set("name", "Person")
        r0.edges("attributes").add().also { it.set("name", "firstName"); it.set("type", "String") }
        r0.edges("attributes").add().set("name", "lastName")

        val tree = Tree(root)
        val zipper = TreeZipper.fromTree(tree)

        val resourcesZipper = zipper.downToCollection("resources")
        assertNotNull(resourcesZipper)

        val treeZipper = resourcesZipper.toTreeZipper()
        assertNotNull(treeZipper)

        val attributesZipper = treeZipper.downToCollection("attributes")
        assertNotNull(attributesZipper)
        assertEquals(2, attributesZipper.size())
        assertEquals("firstName", attributesZipper.current().getValue("name"))

        val secondAttr = attributesZipper.next()
        assertNotNull(secondAttr)
        assertEquals("lastName", secondAttr.current().getValue("name"))
    }

    @Test
    fun testCollectionUpNavigation() {
        val root = Node()
        root.edges("items").add().set("value", "Item1")
        root.edges("items").add().set("value", "Item2")

        val tree = Tree(root)
        val zipper = TreeZipper.fromTree(tree)

        val collectionZipper = zipper.downToCollection("items")
        assertNotNull(collectionZipper)

        val upZipper = collectionZipper.up()
        assertNotNull(upZipper)
        assertTrue(upZipper.isRoot())
    }

    @Test
    fun testCollectionIterators() {
        val root = Node()
        root.edges("numbers").add().set("v", 1)
        root.edges("numbers").add().set("v", 2)
        root.edges("numbers").add().set("v", 3)

        val tree = Tree(root)
        val zipper = TreeZipper.fromTree(tree)
        val collectionZipper = zipper.downToCollection("numbers")
        assertNotNull(collectionZipper)

        var sum = 0
        collectionZipper.forEach { node, _ ->
            sum += node.getValue("v") as Int
        }
        assertEquals(6, sum)

        val values = collectionZipper.map { node, _ -> node.getValue("v") as Int }
        assertEquals(listOf(1, 2, 3), values)

        val filtered = collectionZipper.filter { node, _ -> (node.getValue("v") as Int) > 1 }
        assertEquals(2, filtered.size)
        assertEquals(2, filtered[0].current().getValue("v"))
        assertEquals(3, filtered[1].current().getValue("v"))

        val found = collectionZipper.find { node, _ -> node.getValue("v") == 2 }
        assertNotNull(found)
        assertEquals(2, found.current().getValue("v"))
        assertEquals(1, found.index())
    }

    @Test
    fun testCollectionBoundaries() {
        val root = Node()
        root.edges("items").add().set("v", "First")
        root.edges("items").add().set("v", "Last")

        val tree = Tree(root)
        val zipper = TreeZipper.fromTree(tree)
        val collectionZipper = zipper.downToCollection("items")
        assertNotNull(collectionZipper)

        assertNull(collectionZipper.previous())

        val last = collectionZipper.last()
        assertNotNull(last)
        assertNull(last.next())

        assertNull(collectionZipper.toIndex(-1))
        assertNull(collectionZipper.toIndex(10))
    }

    @Test
    fun testEmptyCollection() {
        val root = Node()
        val tree = Tree(root)
        val zipper = TreeZipper.fromTree(tree)

        val collectionZipper = zipper.downToCollection("nonexistent")
        assertNull(collectionZipper)
    }

    @Test
    fun testPathReconstruction() {
        val root = Node()
        root.edge("level1").edge("level2").set("level3", "deep")

        val tree = Tree(root)
        val zipper = TreeZipper.fromTree(tree)

        val level2 = zipper.down("level1")?.down("level2")
        assertNotNull(level2)

        val path = level2.getPath()
        assertEquals(listOf("level1", "level2"), path)
        assertEquals("deep", level2.currentNode.getValue("level3"))
    }
}
