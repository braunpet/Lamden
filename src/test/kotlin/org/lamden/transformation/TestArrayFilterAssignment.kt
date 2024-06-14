package org.lamden.transformation

import org.lamden.language.Parser
import org.lamden.treemodel.Node
import kotlin.test.Test
import kotlin.test.assertEquals

class TestArrayFilterAssignment {
    @Test
    fun test1() {
        var srcModel = createSource()
        var tgtModel = createTarget()
        var parser = Parser();
        var src = """
            .a[+].lastname = .b[firstnameIsPeter].lastname;
        """.trimIndent()
        var transformationRules = parser.parse(src)
        var transformer = Transformer()
        transformer.transform(srcModel, tgtModel, transformationRules)

        assertEquals(
            "Braun",
            tgtModel.edges("a")[0].edge("lastname").value
        )
        assertEquals( 1, tgtModel.edges("a").size())
    }

    fun createSource(): Node {
        val root = Node()
        root.edges("b")[0].edge("firstname").value = "Peter"
        root.edges("b")[0].edge("lastname").value = "Braun"
        root.edges("b")[1].edge("firstname").value = "Eva"
        root.edges("b")[1].edge("lastname").value = "Schille"
        return root
    }
    fun createTarget(): Node {
        val root = Node()
        return root
    }
}