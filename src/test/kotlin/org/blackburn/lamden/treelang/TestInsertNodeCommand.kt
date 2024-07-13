package org.blackburn.lamden.treelang

import junit.framework.TestCase.assertTrue
import org.blackburn.lamden.treemodel.Node
import kotlin.test.Test

class TestInsertNodeCommand {
    @Test
    fun testInsertNodeCommand() {
        val sourceTree = createArraySource()
        val pathPrefix = Path(
            mutableListOf(
                EdgePattern("database"),
            )
        )
        val pathSuffix = Path( mutableListOf( EdgePattern("name") ))

        val command = InsertNodeCommand(pathPrefix,"mysql", pathSuffix )
        val targetTree = command.execute(sourceTree)

        assertTrue( targetTree.edge("database").edge("mysql" ).edge("name").value == "TestDB" )
    }

    fun createArraySource(): Node {
        val root = Node()
        root.edge("data").edges("resources")[0].edge("resourceName").value = "User"
        root.edge("data").edges("resources")[1].edge("resourceName").value = "Person"
        root.edge("database").edge("name").value = "TestDB"
        root.edge("database").edge("port").value = 3306
        return root
    }
}