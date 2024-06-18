package org.lamden.treelang

import org.lamden.treemodel.Node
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
}