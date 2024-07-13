package org.blackburn.lamden.treelang

import org.blackburn.lamden.treemodel.Node
import kotlin.test.Test

class TestMergeCommand {
    @Test
    fun testSimpleAssignment() {
        val tree1 = Node()
        val tree2 = Node()

        tree1.edges("tables")[0].edges("columns")[0].value = "column1"
        tree1.edges("tables")[0].edges("columns")[1].value = "column2"
        tree2.edge("database").edge("name").value = "DemoDatabase"

        val command = MergeSubtreesCommand()
        command.execute(tree1)
        val resultTree = command.execute(tree2)

        assert(resultTree.edge("database").edge("name").value == "DemoDatabase")
        assert(resultTree.edges("tables")[0].edges("columns")[0].value == "column1")
        assert(resultTree.edges("tables")[0].edges("columns")[1].value == "column2")
    }

    @Test
    fun testSimpleAssignmentWithAdd() {
        val tree1 = Node()
        val tree2 = Node()
        val tree3 = Node()

        val command = MergeSubtreesCommand()

        tree1.edges("tables")[0].edges("columns")[0].value = "column1"
        tree2.edges("tables")[0].edges("columns")[0].value = "column2"
        tree3.edge("database").edge("name").value = "DemoDatabase"

        val path = Path(mutableListOf(
            EdgePattern("tables").also { it.arrayOperation = ArrayOperation.OVERWRITE },
            EdgePattern("columns").also { it.arrayOperation = ArrayOperation.ADD }
        ))

        command.execute(tree1)
        command.path = path
        command.execute(tree2)
        command.path = Path()
        val resultTree = command.execute(tree3)

        assert(resultTree.edges("tables")[0].edges("columns")[0].value == "column1")
        assert(resultTree.edges("tables")[0].edges("columns")[1].value == "column2")
        assert(resultTree.edge("database").edge("name").value == "DemoDatabase")
    }
}