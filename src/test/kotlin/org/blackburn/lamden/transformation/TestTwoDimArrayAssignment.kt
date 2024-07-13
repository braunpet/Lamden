package org.blackburn.lamden.transformation

import org.blackburn.lamden.i2tl.Transform
import org.blackburn.lamden.language.Parser
import org.blackburn.lamden.treemodel.Node
import kotlin.test.Test
import kotlin.test.assertEquals

class TestTwoDimArrayAssignment {
    @Test
    fun test1() {
        var sourceModel = createSource()
        var parser = Parser();
        var src = """
            .a[+].b.x[+].name = .b[*].y[*].name;
        """.trimIndent()
        var transformationRules = parser.parse(src)
        var transformer = org.blackburn.lamden.i2tl.Transform()
        val targetModel = transformer.transform(sourceModel, transformationRules)

        assertEquals(
            sourceModel.edges("b")[0].edges("y")[0].edge("name").value,
            targetModel.edges("a")[0].edge("b").edges("x")[0].edge("name").value
        )
        assertEquals(
            sourceModel.edges("b")[0].edges("y")[1].edge("name").value,
            targetModel.edges("a")[0].edge("b").edges("x")[1].edge("name").value
        )
    }

    fun createSource(): Node {
        val root = Node()
        root.edges("b")[0].edges("y")[0].edge("name").value = "DemoDatabase1"
        root.edges("b")[0].edges("y")[1].edge("name").value = "DemoDatabase2"
        return root
    }
}