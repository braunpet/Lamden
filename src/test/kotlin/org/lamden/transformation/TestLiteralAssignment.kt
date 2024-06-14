package org.lamden.transformation

import org.lamden.language.Parser
import org.lamden.treemodel.Node
import kotlin.test.Test
import kotlin.test.assertEquals

class TestLiteralAssignment {
    @Test
    fun test1() {
        var srcModel = createSource()
        var tgtModel = createTarget()
        var parser = Parser();
        var src = """
            .a.greeting = "Hello World"; 
            .a.number = 42;
        """.trimIndent()
        var transformationRules = parser.parse(src)
        var transformer = Transformer()
        transformer.transform(srcModel, tgtModel, transformationRules)

        assertEquals(
            42,
            tgtModel.edge("a").edge("number").value
        )
        assertEquals(
            "Hello World",
            tgtModel.edge("a").edge("greeting").value
        )
    }

    fun createSource(): Node {
        val root = Node()
        root.edge("b").edge("name").value = "DemoDatabase"
        return root
    }
    fun createTarget(): Node {
        val root = Node()
        return root
    }
}