package org.lamden.transformation

import org.lamden.language.Parser
import org.lamden.treemodel.Node
import kotlin.test.Test
import kotlin.test.assertEquals

class TestSimpleArrayWithSizeFunction {
    @Test
    fun test1() {
        var srcModel = createSource()
        var tgtModel = createTarget()
        var parser = Parser();
        var src = """
            .a.x.y.z.groesse = size(.b[*]);
        """.trimIndent()
        var transformationRules = parser.parse(src)
        var transformer = Transformer()
        transformer.transform(srcModel, tgtModel, transformationRules)

        assertEquals(
            1,
            tgtModel.edge("a").edge("x").edge("y").edge("z").edge("groesse").value
        )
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