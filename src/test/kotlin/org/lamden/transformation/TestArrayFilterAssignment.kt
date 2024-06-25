package org.lamden.transformation

import org.lamden.i2tl.Transform
import org.lamden.language.Parser
import org.lamden.treemodel.Node
import kotlin.test.Test
import kotlin.test.assertEquals

class TestArrayFilterAssignment {
    @Test
    fun test1() {
        var sourceModel = createSource()
        var parser = Parser();
        var src = """
            .a[+].p.lastname = .b[.firstname == "Peter"].lastname;
        """.trimIndent()
        var transformationRules = parser.parse(src)
        var transformer = Transform()
        val targetModel = transformer.transform(sourceModel, transformationRules)

        assertEquals(
            "Braun",
            targetModel.edges("a")[0].edge("p").edge("lastname").value
        )
        assertEquals( 1, targetModel.edges("a").size())
    }

    fun createSource(): Node {
        val root = Node()
        root.edges("b")[0].edge("firstname").value = "Peter"
        root.edges("b")[0].edge("lastname").value = "Braun"
        root.edges("b")[1].edge("firstname").value = "Eva"
        root.edges("b")[1].edge("lastname").value = "Schille"
        return root
    }
}