package org.lamden.transformation

import de.fhws.applab.blackburn.lamden.language.Parser
import org.lamden.treemodel.Node
import kotlin.test.Test
import kotlin.test.assertEquals

class TestSimpleAssignment {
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
            .a.f.g.name = .b.name;
        """.trimIndent()
        var transformationRules = parser.parse(src)
        var transformer = Transformer()
        transformer.transform(srcModel, tgtModel, transformationRules)

        assertEquals(
            srcModel.edge("b").edge("name").value,
            tgtModel.edge("a").edge("f").edge("g").edge("name").value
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