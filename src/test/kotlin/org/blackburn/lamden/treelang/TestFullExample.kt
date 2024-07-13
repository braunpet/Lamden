package org.blackburn.lamden.treelang

import org.blackburn.lamden.treemodel.Node
import kotlin.test.Test
import kotlin.test.assertEquals

class TestFullExample {
    @Test
    fun test1() {
        //.a.f.g.name = uppercase(.b.name);

        val srcModel = Node()
        srcModel.edge("b").edge("name").value = "DemoDatabase"
        srcModel.edge("c").edge("hello").value = "Hello"

        val mergeCommand = MergeSubtreesCommand()

        val copyCommand = CopySubtreeCommand(Path(mutableListOf(EdgePattern("b"), EdgePattern("name"))))
        val tree1 = copyCommand.execute(srcModel)

        val renameCommand = RenameSubtreeCommand(Path(mutableListOf(EdgePattern("g"), EdgePattern("name"))))
        val tree2 = renameCommand.execute(tree1)

        val insertCommandF = InsertNodeCommand(Path(), "f", Path(mutableListOf(EdgePattern("g"), EdgePattern("name"))))
        val tree3 = insertCommandF.execute(tree2)

        val insertCommandA = InsertNodeCommand(Path(), "a", Path(mutableListOf(EdgePattern("f"),EdgePattern("g"), EdgePattern("name"))))
        val tree4 = insertCommandA.execute(tree3)

        val callFunctionUppercase = ExecuteUnaryLeafFunctionCommand { node -> Node().also {it.value = node.value.toString().uppercase() }}
        val tree5 = callFunctionUppercase.execute( tree4 )

        val target = mergeCommand.execute(tree5)

        assertEquals(
            srcModel.edge("b").edge("name").value.toString().uppercase(),
            target.edge("a").edge("f").edge("g").edge("name").value
        )
    }

}