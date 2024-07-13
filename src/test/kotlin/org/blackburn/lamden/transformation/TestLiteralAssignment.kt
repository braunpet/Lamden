package org.blackburn.lamden.transformation

import org.blackburn.lamden.i2tl.Transform
import org.blackburn.lamden.language.Parser
import org.blackburn.lamden.treemodel.Node
import kotlin.test.Test
import kotlin.test.assertEquals

class TestLiteralAssignment {
    @Test
    fun test1() {
        var sourceModel = createSource()
        var parser = Parser();
        var src = """
            .a.greeting = "Hello World"; 
            .a.number = 42;
        """.trimIndent()
        var transformationRules = parser.parse(src)
        var transformer = org.blackburn.lamden.i2tl.Transform()
        var targetModel = transformer.transform(sourceModel, transformationRules)

        assertEquals(
            42,
            targetModel.edge("a").edge("number").value
        )
        assertEquals(
            "Hello World",
            targetModel.edge("a").edge("greeting").value
        )
    }

    fun createSource(): Node {
        val root = Node()
        root.edge("b").edge("name").value = "DemoDatabase"
        return root
    }
}