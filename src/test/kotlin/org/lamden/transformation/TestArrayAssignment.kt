package org.lamden.transformation

import org.lamden.language.Parser
import org.lamden.treemodel.Node
import kotlin.test.Test
import kotlin.test.assertEquals

class TestArrayAssignment {
    @Test
    fun test1() {
        var srcModel = createSource()
        var tgtModel = createTarget()
        var parser = Parser();
        var src = """
            .a[+].name = .b[*].name;
            .a[+].name = .b[*].name;
            .a[=].name = .b[*].name;
        """.trimIndent()
        var transformationRules = parser.parse(src)
        var transformer = Transformer()
        transformer.transform(srcModel, tgtModel, transformationRules)

        assertEquals(
            srcModel.edges("b")[0].edge("name").value,
            tgtModel.edges("a")[0].edge("name").value
        )
        assertEquals(
            srcModel.edges("b")[0].edge("name").value,
            tgtModel.edges("a")[1].edge("name").value
        )
        assertEquals( 2, tgtModel.edges("a").size())
    }

    fun createSource(): Node {
        val root = Node()
        root.edges("b")[0].edge("name").value = "DemoDatabase"
        return root
    }
    fun createTarget(): Node {
        val root = Node()
        return root
    }
}