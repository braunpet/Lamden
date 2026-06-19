package org.blackburn.lamden.treemodel

import kotlin.test.Test
import kotlin.test.assertEquals

class TestNodes {

    @Test
    fun testNode() {
        val node = Node()
        node.id = "1"
    }

    @Test
    fun createNodeTree()
    {
        val root = Node()
        root.edge("database").set("name", "DemoDatabase")
        root.edge("database").set("version", 1)
        root.edge("database").set("port", 3306)

        val resource0 = root.edges("resources").add()
        resource0.edge("name").set("name", "Person")
        resource0.edges("attributes").add().also {
            it.set("name", "firstName")
            it.set("type", "String")
        }
        resource0.edges("attributes").add().also {
            it.set("name", "lastName")
            it.set("type", "String")
        }

        repeat(7) { root.edges("resources").add() }
        val resource8 = root.edges("resources").add()
        resource8.edges("attributes").add().set("name", "accountNumber")

        assertEquals(2, root.edges("resources")[0].edges("attributes").size())
        assertEquals("accountNumber", root.edges("resources")[8].edges("attributes")[0].getValue("name"))
    }
}
