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
        root.edge("database").edge("name").value = "DemoDatabase"
        root.edge("database").edge("version").value = 1
        root.edge("database").edge("port").value = 3306

        val resource0 = root.edges("resources").add()
        resource0.edge("name").edge("name").value = "Person"
        resource0.edges("attributes").add().also {
            it.edge("name").value = "firstName"
            it.edge("type").value = "String"
        }
        resource0.edges("attributes").add().also {
            it.edge("name").value = "lastName"
            it.edge("type").value = "String"
        }

        repeat(7) { root.edges("resources").add() }
        val resource8 = root.edges("resources").add()
        resource8.edges("attributes").add().edge("name").value = "accountNumber"

        assertEquals(2, root.edges("resources")[0].edges("attributes").size())
        assertEquals("accountNumber", root.edges("resources")[8].edges("attributes")[0].edge("name").value)
    }
}
