package org.lamden.treelang

import org.lamden.treemodel.Node
import kotlin.test.Test
import kotlin.test.assertEquals

class TestFullExample {
    @Test
    fun test1() {
        //.a.f.g.name = uppercase(.b.name);

        val srcModel = createSource()

        val copyCommand = CopySubtreeCommand(Path(listOf(EdgePattern("b"), EdgePattern("name"))))
        val tree1 = copyCommand.execute(srcModel)

        val renameCommand = RenameSubtreeCommand(Path(listOf(EdgePattern("g"), EdgePattern("name"))))
        val tree2 = renameCommand.execute(tree1)

        val insertCommandF = InsertNodeCommand(Path(), "f", Path(listOf(EdgePattern("g"), EdgePattern("name"))))
        val tree3 = insertCommandF.execute(tree2)

        val insertCommandA = InsertNodeCommand(Path(), "a", Path(listOf(EdgePattern("f"),EdgePattern("g"), EdgePattern("name"))))
        val tree4 = insertCommandA.execute(tree3)

        val callFunctionUppercase = ExecuteUnaryLeafFunctionCommand { node -> Node().also {it.value = node.value.toString().uppercase() }}
        val tree5 = callFunctionUppercase.execute( tree4 )

        assertEquals(
            srcModel.edge("b").edge("name").value.toString().uppercase(),
            tree5.edge("a").edge("f").edge("g").edge("name").value
        )
    }

    fun createSource(): Node {
        val root = Node()
        root.edge("b").edge("name").value = "DemoDatabase"
        root.edge("c").edge("hello").value = "Hello"
        return root
    }
}