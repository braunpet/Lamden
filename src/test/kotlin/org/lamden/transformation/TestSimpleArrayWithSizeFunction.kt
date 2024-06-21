package org.lamden.transformation

import org.lamden.i2tl.Transform
import org.lamden.language.Parser
import org.lamden.treemodel.Node
import kotlin.test.Test
import kotlin.test.assertEquals

class TestSimpleArrayWithSizeFunction {
    @Test
    fun test1() {
        var sourceModel = createSource()
        var parser = Parser();
        var src = """
            .a.x.y.z.groesse = size(.b[*].name);
        """.trimIndent()
        var transformationRules = parser.parse(src)
        var transformer = Transform()
        val targetModel = transformer.transform(sourceModel, transformationRules)

        assertEquals(
            1,
            targetModel.edge("a").edge("x").edge("y").edge("z").edge("groesse").value
        )
    }

    fun createSource(): Node {
        val root = Node()
        root.edges("b")[0].edge("name").value = "DemoDatabase"
        return root
    }
}