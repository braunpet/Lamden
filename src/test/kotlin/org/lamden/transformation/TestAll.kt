package org.lamden.transformation

import org.lamden.i2tl.Transform
import org.lamden.language.Parser
import org.lamden.treemodel.Node
import kotlin.test.Test
import kotlin.test.assertEquals

class TestAll {
    @Test
    fun test1() {
        var sourceModel = createSource()
        var parser = Parser();
        var src = """
            .a.zahl = 1
            .a.text = "Hallo"
            .a.b = 1
            .a.c = "Hallo"
            .a.antwort = fooNumber(1)
            .a.foo = foo("Hallo")
            .a.summe = add(1, 2)
            .a.d = .x.y
            .a.e = foo(.x.z)
            .a.f = .x.y.z
            .a.g[+].c = 1
            .a.g[+].c = .x.y[*].z
            .a.g[+].c = f(.x.y[*].z)
            .a.b = f(.x.y[*].z)
            .a.b[+].c = f(.x.y[*].m, .x.y[*].n)
            .a[+].dbname = .b[*].name;
            .a[=].number = [42,42,42];
        """.trimIndent()
        var transformationRules = parser.parse(src)
        var transformer = Transform()
        var targetModel = transformer.transform(sourceModel, transformationRules)

        assertEquals(
            "DemoDatabase1",
            targetModel.edges("a")[0].edge("dbname").value
        )
        assertEquals(
            "DemoDatabase2",
            targetModel.edges("a")[1].edge("dbname").value
        )
        assertEquals(
            "DemoDatabase3",
            targetModel.edges("a")[2].edge("dbname").value
        )
        assertEquals(
            42,
            targetModel.edges("a")[0].edge("number").value
        )
        assertEquals(
            42,
            targetModel.edges("a")[1].edge("number").value
        )
        assertEquals(
            42,
            targetModel.edges("a")[2].edge("number").value
        )
    }

    fun createSource(): Node {
        val root = Node()
        root.edges("b")[0].edge("name").value = "DemoDatabase1"
        root.edges("b")[1].edge("name").value = "DemoDatabase2"
        root.edges("b")[2].edge("name").value = "DemoDatabase3"
        return root
    }
}