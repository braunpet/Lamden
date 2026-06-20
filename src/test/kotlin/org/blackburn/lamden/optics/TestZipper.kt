package org.blackburn.lamden.optics

import org.blackburn.lamden.treemodel.Node
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TestZipper {

    private fun buildTree(): Node {
        val root = Node()
        root.edge("database").edge("name").value = "DemoDatabase"
        root.edge("database").edge("version").value = 1

        val r0 = root.edges("resources").add()
        r0.edge("name").value = "Person"
        r0.edges("attributes").add().also {
            it.edge("name").value = "firstName"
            it.edge("type").value = "String"
        }
        r0.edges("attributes").add().also {
            it.edge("name").value = "lastName"
            it.edge("type").value = "String"
        }

        val r1 = root.edges("resources").add()
        r1.edge("name").value = "Account"

        return root
    }

    @Test
    fun navigationDownAndUp() {
        val root = buildTree()
        val node = Zipper(root).down("database").down("name").node()
        assertEquals("DemoDatabase", node.value)
    }

    @Test
    fun upReturnsToParent() {
        val root = buildTree()
        val node = Zipper(root).down("database").down("name").up().node()
        assertEquals("database", node.name)
    }

    @Test
    fun rootAlwaysReturnsTreeRoot() {
        val root = buildTree()
        val returned = Zipper(root).down("database").down("name").root()
        assertEquals(root, returned)
    }

    @Test
    fun setValueModifiesTreeInPlace() {
        val root = buildTree()
        Zipper(root).down("database").down("name").setValue("ProductionDB")
        assertEquals("ProductionDB", root.edge("database").edge("name").value)
    }

    @Test
    fun addEdgeInsertsChild() {
        val root = buildTree()
        Zipper(root).down("database").addEdge("host").down("host").setValue("localhost")
        assertEquals("localhost", root.edge("database").edge("host").value)
    }

    @Test
    fun renameChangesEdgeName() {
        val root = buildTree()
        Zipper(root).down("database").down("version").rename("schemaVersion")
        assertTrue(root.edge("database").hasEdge("schemaVersion"))
        assertFalse(root.edge("database").hasEdge("version"))
    }

    @Test
    fun removeDeletesNodeAndMovesToParent() {
        val root = buildTree()
        val zipper = Zipper(root).down("database").down("version").remove()
        assertEquals("database", zipper.node().name)
        assertFalse(root.edge("database").hasEdge("version"))
    }

    @Test
    fun downIntoCollectionThenAt() {
        val root = buildTree()
        val node = Zipper(root).down("resources").at(1).down("name").node()
        assertEquals("Account", node.value)
    }

    @Test
    fun upFromCollectionElementGoesToCollection() {
        val root = buildTree()
        val zipper = Zipper(root).down("resources").at(0).up()
        assertEquals("resources", zipper.current().name)
    }

    @Test
    fun upFromCollectionGoesToContainingNode() {
        val root = buildTree()
        val zipper = Zipper(root).down("resources").up()
        assertEquals(root, zipper.node())
    }

    @Test
    fun addAppendsToCollection() {
        val root = buildTree()
        Zipper(root)
            .down("resources").add()
            .addEdge("name").down("name").setValue("Order")
        assertEquals(3, root.edges("resources").size())
        assertEquals("Order", root.edges("resources")[2].edge("name").value)
    }

    @Test
    fun removeIndexDeletesFromCollection() {
        val root = buildTree()
        Zipper(root).down("resources").remove(0)
        assertEquals(1, root.edges("resources").size())
        assertEquals("Account", root.edges("resources")[0].edge("name").value)
    }

    @Test
    fun removeOnCollectionElementMovesToCollection() {
        val root = buildTree()
        val zipper = Zipper(root).down("resources").at(0).remove()
        assertEquals("resources", zipper.current().name)
        assertEquals(1, root.edges("resources").size())
    }

    @Test
    fun removeIfDeletesMatchingElements() {
        val root = buildTree()
        // resources hat: Person, Account — nur "Account" behalten
        Zipper(root).down("resources").removeIf { node ->
            node.edge("name").value == "Person"
        }
        assertEquals(1, root.edges("resources").size())
        assertEquals("Account", root.edges("resources")[0].edge("name").value)
    }

    @Test
    fun removeIfKeepsAllWhenPredicateFalse() {
        val root = buildTree()
        Zipper(root).down("resources").removeIf { false }
        assertEquals(2, root.edges("resources").size())
    }

    @Test
    fun removeIfDeletesAllWhenPredicateTrue() {
        val root = buildTree()
        Zipper(root).down("resources").removeIf { true }
        assertEquals(0, root.edges("resources").size())
    }

    @Test
    fun addAtInsertsAtPosition() {
        val root = buildTree()
        // resources: [Person, Account] → "Order" an Index 1 → [Person, Order, Account]
        Zipper(root).down("resources").addAt(1)
            .addEdge("name").down("name").setValue("Order")
        assertEquals(3, root.edges("resources").size())
        assertEquals("Person",  root.edges("resources")[0].edge("name").value)
        assertEquals("Order",   root.edges("resources")[1].edge("name").value)
        assertEquals("Account", root.edges("resources")[2].edge("name").value)
    }

    @Test
    fun forEachAppliesActionToAllElements() {
        val root = buildTree()
        Zipper(root).down("resources").forEach { z ->
            z.addEdge("active").down("active").setValue(true)
        }
        assertEquals(true, root.edges("resources")[0].edge("active").value)
        assertEquals(true, root.edges("resources")[1].edge("active").value)
    }

    @Test
    fun downOrNullReturnsZipperForExistingEdge() {
        val root = buildTree()
        val z = Zipper(root).downOrNull("database")
        assertNotNull(z)
        assertEquals("database", z.node().name)
    }

    @Test
    fun downOrNullReturnsNullForMissingEdge() {
        val root = buildTree()
        assertNull(Zipper(root).downOrNull("nonexistent"))
    }

    @Test
    fun atOrNullReturnsZipperForValidIndex() {
        val root = buildTree()
        val z = Zipper(root).down("resources").atOrNull(0)
        assertNotNull(z)
        assertEquals("Person", z.down("name").node().value)
    }

    @Test
    fun atOrNullReturnsNullForOutOfBounds() {
        val root = buildTree()
        assertNull(Zipper(root).down("resources").atOrNull(99))
    }

    @Test
    fun insertLevelPushesChildrenDown() {
        val root = buildTree()
        Zipper(root).down("database").insertLevel("config")

        val database = root.edge("database")
        assertTrue(database.hasEdge("config"))
        assertFalse(database.hasEdge("name"))
        assertFalse(database.hasEdge("version"))

        val config = database.edge("config")
        assertEquals("DemoDatabase", config.edge("name").value)
        assertEquals(1, config.edge("version").value)
    }

    @Test
    fun insertLevelOnEmptyNodeCreatesEmptyChild() {
        val root = buildTree()
        Zipper(root).down("database").addEdge("settings").down("settings").insertLevel("advanced")

        assertTrue(root.edge("database").edge("settings").hasEdge("advanced"))
    }

    @Test
    fun chainedOperations() {
        val root = buildTree()
        Zipper(root)
            .down("database")
            .addEdge("host")
            .down("host").setValue("localhost").up()
            .down("version").remove()

        assertEquals("localhost", root.edge("database").edge("host").value)
        assertFalse(root.edge("database").hasEdge("version"))
    }
}
