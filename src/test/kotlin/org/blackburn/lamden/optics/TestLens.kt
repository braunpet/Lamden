package org.blackburn.lamden.optics

import org.blackburn.lamden.treemodel.Node
import org.blackburn.lamden.treemodel.NodeCollection
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class TestLens {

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
        r1.edges("attributes").add().also {
            it.edge("name").value = "accountNumber"
            it.edge("type").value = "Int"
        }

        return root
    }

    @Test
    fun identityReturnsCopyOfRoot() {
        val root = buildTree()
        val result = Lens.identity().get(root)
        assertIs<Node>(result)
        assertNotNull(result.findChild("database"))
        assertNotNull(result.findChild("resources"))
    }

    @Test
    fun singleEdgeReturnsFullSubtree() {
        val root = buildTree()
        val result = Lens.edge("database").get(root)
        assertIs<Node>(result)
        // Alle Kinder des database-Knotens sind enthalten
        assertNotNull(result.findChild("name"))
        assertNotNull(result.findChild("version"))
    }

    @Test
    fun chainedEdgesReturnsFocusedNode() {
        val root = buildTree()
        // Pfad database → name: get liefert den fokussierten Knoten direkt
        val result = Lens.edge("database").edge("name").get(root)
        assertIs<Node>(result)
        assertEquals("name", result.name)
        assertEquals("DemoDatabase", result.value)
    }

    @Test
    fun collectionStepReturnsFullCollectionCopy() {
        val root = buildTree()
        val result = Lens.edges("resources").get(root)
        assertIs<NodeCollection>(result)
        assertEquals(2, result.size())
    }

    @Test
    fun collectionPlusEdgeProjectsEachElement() {
        val root = buildTree()
        // Jedes Resource-Element wird auf sein "name"-Kind reduziert
        val result = Lens.edges("resources").edge("name").get(root)
        assertIs<NodeCollection>(result)
        assertEquals(2, result.size())

        val r0 = result.toList()[0]
        val r1 = result.toList()[1]

        // Jedes Element hat nur das "name"-Kind
        assertNotNull(r0.findChild("name"))
        assertNull(r0.findChild("attributes"))   // nicht Teil des Pfads

        assertEquals("Person", (r0.findChild("name") as Node).value)
        assertEquals("Account", (r1.findChild("name") as Node).value)
    }

    @Test
    fun deepNestedPath() {
        val root = buildTree()
        // resources → attributes → name
        val result = Lens.edges("resources").edges("attributes").edge("name").get(root)
        assertIs<NodeCollection>(result)
        assertEquals(2, result.size())   // 2 Resources

        val r0projected = result.toList()[0]
        val attrCollection = r0projected.findChild("attributes") as NodeCollection
        assertEquals(2, attrCollection.size())  // Person hat 2 Attribute

        val firstName = (attrCollection.toList()[0].findChild("name") as Node).value
        assertEquals("firstName", firstName)
    }

    @Test
    fun missingEdgeReturnsNull() {
        val root = buildTree()
        val result = Lens.edge("nonexistent").get(root)
        assertNull(result)
    }

    @Test
    fun getReturnsCopyNotReference() {
        val root = buildTree()
        val result = Lens.edge("database").get(root) as Node
        // Mutation der Kopie darf den Original nicht verändern
        (result.findChild("name") as Node).value = "CHANGED"
        assertEquals("DemoDatabase", root.edge("database").edge("name").value)
    }
}
