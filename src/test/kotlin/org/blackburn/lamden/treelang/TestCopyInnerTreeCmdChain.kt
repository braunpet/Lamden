package org.blackburn.lamden.treelang

import org.blackburn.lamden.treemodel.Node
import kotlin.test.Test
import kotlin.test.assertFalse

class TestCopyInnerTreeCmdChain {
    @Test
    fun testCopy1() {
        val sourceTree = createArraySource()
        val targetPattern = Path(
            mutableListOf(
                EdgePattern("data"),
                EdgePattern("resources"),
                EdgePattern("resourceName")
            )
        )
        val command = CopySubtreeCommand(targetPattern)
        val targetTree = command.execute(sourceTree)

        assert( targetTree.edge("data").edges("resources")[0].edge("resourceName").value == "User" )
        assert( targetTree.edge("data").edges("resources")[1].edge("resourceName").value == "Person" )
        assertFalse( targetTree.hasEdge("database") )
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
