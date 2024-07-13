package org.blackburn.lamden.transformation

import org.blackburn.lamden.i2tl.Transform
import org.blackburn.lamden.language.Parser
import org.blackburn.lamden.treemodel.Node
import kotlin.test.Test
import kotlin.test.assertEquals

class TestArrayLiteralAssignment {
    @Test
    fun test1() {
        var sourceModel = createSource()
        var parser = Parser();
        var src = """
            .a[+].dbname = .b[*].name;
            .a[=].number = [42,42,42];
        """.trimIndent()
        var transformationRules = parser.parse(src)
        var transformer = org.blackburn.lamden.i2tl.Transform()
        var targetModel = transformer.transform(sourceModel, transformationRules)

        assertEquals(
            "DemoDatabase1",
            targetModel.edges("a")[0].edge("dbname").value
        )
        assertEquals(
            "DemoDatabase2",
            targetModel.edges("a")[1].edge("dbname").value
        )
        assertEquals(
            "DemoDatabase3",
            targetModel.edges("a")[2].edge("dbname").value
        )
        assertEquals(
            42,
            targetModel.edges("a")[0].edge("number").value
        )
        assertEquals(
            42,
            targetModel.edges("a")[1].edge("number").value
        )
        assertEquals(
            42,
            targetModel.edges("a")[2].edge("number").value
        )
    }

    fun createSource(): Node {
        val root = Node()
        root.edges("b")[0].edge("name").value = "DemoDatabase1"
        root.edges("b")[1].edge("name").value = "DemoDatabase2"
        root.edges("b")[2].edge("name").value = "DemoDatabase3"
        return root
    }
}