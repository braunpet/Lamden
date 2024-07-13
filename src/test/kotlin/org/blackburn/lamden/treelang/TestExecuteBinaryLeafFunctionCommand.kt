package org.blackburn.lamden.treelang

import org.blackburn.lamden.treemodel.Node
import kotlin.test.Test
import kotlin.test.assertTrue

class TestExecuteBinaryLeafFunctionCommand {
    @Test
    fun testCopy1() {
        val leftTree = createLeftTreeSource()
        val rightTree = createRightTreeSource()

        val operation = { left: Node, right: Node ->
            val result = Node()
            result.value = left.value as Int + right.value as Int
            result
        }

        val command = ExecuteBinaryLeafFunctionCommand( rightTree, operation)
        val targetTree = command.execute(leftTree)

        assertTrue( targetTree.edge("database").edge("port").value == 3 )
    }

    fun createLeftTreeSource(): Node {
        val root = Node()
        //root.edge("data").edges("resources")[0].edge("resourceName").value = "User"
        //root.edge("data").edges("resources")[1].edge("resourceName").value = "Person"
        root.edge("database").edge("port").value = 1
        return root
    }

    fun createRightTreeSource(): Node {
        val root = Node()
        //root.edge("data").edges("resources")[0].edge("resourceName").value = "User"
        //root.edge("data").edges("resources")[1].edge("resourceName").value = "Person"
        root.edge("database3").edge("port2").value = 2
        return root
    }
}