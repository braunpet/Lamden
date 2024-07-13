package org.blackburn.lamden.treelang

import org.blackburn.lamden.treemodel.Node
import kotlin.test.Test
import kotlin.test.assertTrue

class TestExecuteBinaryWithLiteralLeafFunctionCommand {
    @Test
    fun testCopy1() {
        val tree = createLeftTreeSource()
        val literal = Node().also { it.value = 2 }

        val operation = { left: Node, right: Node ->
            val result = Node()
            result.value = left.value as Int + right.value as Int
            result
        }

        val command = ExecuteBinaryWithLiteralLeafFunctionCommand(literal, operation)
        val targetTree = command.execute(tree)

        assertTrue( targetTree.edge("database").edge("port").value == 3 )
    }

    fun createLeftTreeSource(): Node {
        val root = Node()
        //root.edge("data").edges("resources")[0].edge("resourceName").value = "User"
        //root.edge("data").edges("resources")[1].edge("resourceName").value = "Person"
        root.edge("database").edge("port").value = 1
        return root
    }
}