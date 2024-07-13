package org.blackburn.lamden.treelang

import org.blackburn.lamden.treemodel.Node
import kotlin.test.Test

class TestLiteralAssignment {
    @Test
    fun testSimpleAssignment() {
        val target = Path(mutableListOf(EdgePattern("view"), EdgePattern("title")))

        val literal = Node().also { it.value = "TestView" }
        val command = LiteralAssignmentCommand(target)
        val targetTree = command.execute(literal)

        assert(targetTree.edge("view").edge("title").value == "TestView")
    }

    @Test
    fun testArrayAssignment() {
        val target = Path(
            mutableListOf(
                EdgePattern("views").also { it.isEdgeCollection = true; it.numberOfCollectionElements = 2 },
                EdgePattern("title")
            )
        )

        val literal = Node().also { it.value = "TestView" }
        val command = LiteralAssignmentCommand(target)
        val targetTree = command.execute(literal)

        assert(targetTree.edges("views")[0].edge("title").value == "TestView")
        assert(targetTree.edges("views")[1].edge("title").value == "TestView")
    }
}