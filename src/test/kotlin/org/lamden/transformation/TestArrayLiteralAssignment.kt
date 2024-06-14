package org.lamden.transformation

import org.lamden.language.Parser
import org.lamden.treemodel.Node
import kotlin.test.Test
import kotlin.test.assertEquals

class TestArrayLiteralAssignment {
    @Test
    fun test1() {
        var srcModel = createSource()
        var tgtModel = createTarget()
        var parser = Parser();
        var src = """
            .a[+].dbname = .b[*].name;
            .a[=].number = 42;
        """.trimIndent()
        var transformationRules = parser.parse(src)
        var transformer = Transformer()
        transformer.transform(srcModel, tgtModel, transformationRules)

        assertEquals(
            "DemoDatabase1",
            tgtModel.edges("a")[0].edge("dbname").value
        )
        assertEquals(
            "DemoDatabase2",
            tgtModel.edges("a")[1].edge("dbname").value
        )
        assertEquals(
            "DemoDatabase3",
            tgtModel.edges("a")[2].edge("dbname").value
        )
        assertEquals(
            42,
            tgtModel.edges("a")[0].edge("number").value
        )
        assertEquals(
            42,
            tgtModel.edges("a")[1].edge("number").value
        )
        assertEquals(
            42,
            tgtModel.edges("a")[2].edge("number").value
        )
    }

    fun createSource(): Node {
        val root = Node()
        root.edges("b")[0].edge("name").value = "DemoDatabase1"
        root.edges("b")[1].edge("name").value = "DemoDatabase2"
        root.edges("b")[2].edge("name").value = "DemoDatabase3"
        return root
    }
    fun createTarget(): Node {
        val root = Node()
        return root
    }
}