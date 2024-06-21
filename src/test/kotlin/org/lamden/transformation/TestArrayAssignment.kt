package org.lamden.transformation

import org.lamden.i2tl.Transform
import org.lamden.language.Parser
import org.lamden.treemodel.Node
import kotlin.test.Test
import kotlin.test.assertEquals

class TestArrayAssignment {
    @Test
    fun test1() {
        var sourceModel = createSource()
        var parser = Parser();
        var src = """
            .a[+].name = .b[*].name;
            .a[+].name = .b[*].name;
        """.trimIndent()
        var transformationRules = parser.parse(src)
        var transformer = Transform()
        val targetModel = transformer.transform(sourceModel, transformationRules)

        assertEquals(
            sourceModel.edges("b")[0].edge("name").value,
            targetModel.edges("a")[0].edge("name").value
        )
        assertEquals(
            sourceModel.edges("b")[0].edge("name").value,
            targetModel.edges("a")[1].edge("name").value
        )
        assertEquals( 2, targetModel.edges("a").size())
    }

    fun createSource(): Node {
        val root = Node()
        root.edges("b")[0].edge("name").value = "DemoDatabase"
        return root
    }
}