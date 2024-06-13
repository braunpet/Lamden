package org.lamden.transformation

import de.fhws.applab.blackburn.lamden.language.Parser
import org.lamden.treemodel.Node
import kotlin.test.Test
import kotlin.test.assertEquals

class TestTwoDimArrayAssignment {
    @Test
    fun test1() {
        var srcModel = createSource()
        var tgtModel = createTarget()
        var parser = Parser();
        var src = """
            package de.test
            import de.demo
            source src
            target tgt
            class FirstDemo
            .a[+].b.x[+].name = .b[*].y[*].name;
        """.trimIndent()
        var transformationRules = parser.parse(src)
        var transformer = Transformer()
        transformer.transform(srcModel, tgtModel, transformationRules)

        assertEquals(
            srcModel.edges("b")[0].edges("y")[0].edge("name").value,
            tgtModel.edges("a")[0].edge("b").edges("x")[0].edge("name").value
        )
        assertEquals(
            srcModel.edges("b")[0].edges("y")[1].edge("name").value,
            tgtModel.edges("a")[0].edge("b").edges("x")[1].edge("name").value
        )
    }

    fun createSource(): Node {
        val root = Node()
        root.edges("b")[0].edges("y")[0].edge("name").value = "DemoDatabase1"
        root.edges("b")[0].edges("y")[1].edge("name").value = "DemoDatabase2"
        return root
    }
    fun createTarget(): Node {
        val root = Node()
        return root
    }
}