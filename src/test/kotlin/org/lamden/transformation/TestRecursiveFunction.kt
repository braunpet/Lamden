package org.lamden.transformation

import org.lamden.i2tl.Transform
import org.lamden.language.Parser
import org.lamden.treemodel.Node
import kotlin.test.Test
import kotlin.test.assertEquals

class TestRecursiveFunction {
    @Test
    fun test1() {
        val sourceModel = createSource()
        val parser = Parser();
        val sourceCode = """.a.f.g.name = concat(uppercase(.b.name),"Foo"); """.trimIndent()
        val transformationRules = parser.parse(sourceCode)
        val transformer = Transform()
        val targetModel = transformer.transform(sourceModel, transformationRules)

        assertEquals(
            sourceModel.edge("b").edge("name").value.toString().uppercase()+"Foo",
            targetModel.edge("a").edge("f").edge("g").edge("name").value
        )
    }

    private fun createSource(): Node {
        val root = Node()
        root.edge("b").edge("name").value = "DemoDatabase"
        return root
    }
}