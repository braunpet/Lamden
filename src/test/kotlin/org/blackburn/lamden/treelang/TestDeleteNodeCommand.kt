package org.blackburn.lamden.treelang

import junit.framework.TestCase.assertTrue
import org.blackburn.lamden.treemodel.Node
import kotlin.test.Test
import kotlin.test.assertFalse

class TestDeleteNodeCommand {
    @Test
    fun testDeleteNodeCommand() {
        val sourceTree = createArraySource()
        val pathPrefix = Path(
            mutableListOf(
                EdgePattern("database"),
            )
        )
        val pathSuffix = Path( mutableListOf( EdgePattern("name") ))

        val command = DeleteNodeCommand(pathPrefix,"test", pathSuffix )
        val targetTree = command.execute(sourceTree)

        assertTrue( targetTree.edge("database").edge("name").value == "TestDB" )
    }

    @Test
    fun testDeleteAtBeginning() {
        val sourceTree = createArraySource()
        val pathPrefix = Path()
        val pathSuffix = Path( mutableListOf( EdgePattern("test"),EdgePattern("name") ))

        val command = DeleteNodeCommand(pathPrefix,"database", pathSuffix )
        val targetTree = command.execute(sourceTree)

        assertTrue( targetTree.edge("test").edge("name").value == "TestDB" )
    }

    @Test
    fun testDeleteAtEnd() {
        val sourceTree = createArraySource()
        val pathPrefix = Path(mutableListOf( EdgePattern("database"), EdgePattern("test")))
        val pathSuffix = Path()

        val command = DeleteNodeCommand(pathPrefix,"name", pathSuffix )
        val targetTree = command.execute(sourceTree)

        assertTrue( targetTree.hasEdge("database"))
        assertTrue( targetTree.edge("database").hasEdge("test"))
        assertFalse( targetTree.edge("database").edge("test").hasEdge("name"))
    }

    fun createArraySource(): Node {
        val root = Node()
        root.edge("data").edges("resources")[0].edge("resourceName").value = "User"
        root.edge("data").edges("resources")[1].edge("resourceName").value = "Person"
        root.edge("database").edge("test").edge("name").value = "TestDB"
        root.edge("database").edge("port").value = 3306
        return root
    }
}