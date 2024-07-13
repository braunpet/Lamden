package org.blackburn.lamden.treelang

import org.blackburn.lamden.treemodel.Node
import kotlin.test.Test

class TestRenameSubtreeCommand {
    @Test
    fun testRename() {
        val sourceTree = createArraySource()
        val targetPattern = Path(
            mutableListOf(
                EdgePattern("a"),
                EdgePattern("b"),
                EdgePattern("c")
            )
        )
        val command = RenameSubtreeCommand(targetPattern)
        val targetTree = command.execute(sourceTree)

        assert( targetTree.edge("a").edges("b")[0].edge("c").value == "User" )
        assert( targetTree.edge("a").edges("b")[1].edge("c").value == "Person" )
    }

    fun createArraySource(): Node {
        val root = Node()
        root.edge("data").edges("resources")[0].edge("resourceName").value = "User"
        root.edge("data").edges("resources")[1].edge("resourceName").value = "Person"
        return root
    }
}