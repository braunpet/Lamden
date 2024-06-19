package org.lamden.treelang

import org.lamden.treemodel.Node
import kotlin.test.Test

class TestRenameEdges {
    @Test
    fun testSimpleAssignment() {
        val sourcePattern = Path(listOf(EdgePattern("view"), EdgePattern("name")))
        val target = Path(listOf(EdgePattern("view"), EdgePattern("title")))

        val command = PathAssignmentCommand()
        command.sourcePath = sourcePattern
        command.targetPath = target

        val sourceTree = createSource()
        val targetTree = command.execute(sourceTree)

        assert(targetTree.edge("view").edge("title").value == "TestView")
    }

    @Test
    fun testArrayAssignment() {
        val sourcePattern = Path(
            listOf(
                EdgePattern("data"),
                EdgePattern("resources").also { it.isEdgeCollection = true },
                EdgePattern("resourceName")
            )
        )
        val target = Path(
            listOf(
                EdgePattern("data", EdgeOperation.REMOVE),
                EdgePattern("tables").also { it.isEdgeCollection = true},
                EdgePattern("tableName")
            )
        )

        val command = PathAssignmentCommand()
        command.sourcePath = sourcePattern
        command.targetPath = target

        val sourceTree = createArraySource()
        val targetTree = command.execute(sourceTree)

        assert(targetTree.edges("tables")[0].edge("tableName").value == "User")
    }

    @Test
    fun testAddEdge() {
        val sourcePattern = Path(listOf(EdgePattern("view"), EdgePattern("name")))
        val target = Path(
            listOf(
                EdgePattern("view"),
                EdgePattern("current", EdgeOperation.ADD),
                EdgePattern("title")
            )
        )

        val command = PathAssignmentCommand()
        command.sourcePath = sourcePattern
        command.targetPath = target

        val sourceTree = createSource()
        val targetTree = command.execute(sourceTree)

        assert(targetTree.edge("view").edge("current").edge("title").value == "TestView")
    }

    @Test
    fun testRemoveEdge() {
        val sourcePattern = Path(listOf(EdgePattern("view"), EdgePattern("name")))
        val target = Path(
            listOf(
                EdgePattern("view", EdgeOperation.REMOVE),
                EdgePattern("title")
            )
        )

        val command = PathAssignmentCommand()
        command.sourcePath = sourcePattern
        command.targetPath = target

        val sourceTree = createSource()
        val targetTree = command.execute(sourceTree)

        assert(targetTree.edge("title").value == "TestView")
    }

    fun createSource(): Node {
        val root = Node()
        root.edge("view").edge("name").value = "TestView"
        root.edge("table").edge("data").value = "Data"
        return root
    }

    fun createArraySource(): Node {
        val root = Node()
        root.edge("data").edges("resources")[0].edge("resourceName").value = "User"
        return root
    }
}