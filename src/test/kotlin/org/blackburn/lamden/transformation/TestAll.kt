package org.blackburn.lamden.transformation

import org.blackburn.lamden.i2tl.Transform
import org.blackburn.lamden.language.Parser
import org.blackburn.lamden.treemodel.Node
import kotlin.test.Test
import kotlin.test.assertEquals

class TestAll {
    @Test
    fun test1() {
        var sourceModel = createSource()
        var parser = Parser();
        var src = """
            .a.zahl = 1;
            .a.text = "Hallo";
            .a.antwort = fooNumber(1);
            .a.foo = foo("Hallo");
            .a.summe = add(1, 2);
            .a.d = .x.y;
            .a.e = foo(.x.z);
            .a.f.b = .x.x;
            .a.g = .x.y.z;
            .c[+].dbname = .b[*].name;
            .c[=].n = [1,2,3];
            .c[=].s = concat(.b[*].name, .b[*].suffix);
            .d.size = size(.b[*].name);
            .e.ad1[+].m.n.ad2[+].theType = .c[*].col[*].type;
            .f.a[+].b[+].t = .c[*].col[.type == "Type00"].type;
        """.trimIndent()
        var transformationRules = parser.parse(src)
        var transformer = org.blackburn.lamden.i2tl.Transform()
        var targetModel = transformer.transform(sourceModel, transformationRules)

        assertEquals( 1, targetModel.edge("a").edge("zahl").value )
        assertEquals( "Hallo", targetModel.edge("a").edge("text").value )
        assertEquals( 43, targetModel.edge("a").edge("antwort").value )
        assertEquals( "HalloFoo", targetModel.edge("a").edge("foo").value )
        assertEquals( 3, targetModel.edge("a").edge("summe").value )
        assertEquals( 22, targetModel.edge("a").edge("d").value )
        assertEquals( "JamesFoo", targetModel.edge("a").edge("e").value )
        assertEquals( 1, targetModel.edge("a").edge("f").edge("b").value )
        assertEquals( "Bond", targetModel.edge("a").edge("g").value )
        assertEquals( "DemoDatabase1", targetModel.edges("c")[0].edge("dbname").value )
        assertEquals( "DemoDatabase2", targetModel.edges("c")[1].edge("dbname").value )
        assertEquals( "DemoDatabase3", targetModel.edges("c")[2].edge("dbname").value )
        assertEquals( 1, targetModel.edges("c")[0].edge("n").value )
        assertEquals( 2, targetModel.edges("c")[1].edge("n").value )
        assertEquals( 3, targetModel.edges("c")[2].edge("n").value )
        assertEquals( "DemoDatabase1Suffix1", targetModel.edges("c")[0].edge("s").value )
        assertEquals( "DemoDatabase2Suffix2", targetModel.edges("c")[1].edge("s").value )
        assertEquals( "DemoDatabase3Suffix3", targetModel.edges("c")[2].edge("s").value )
        assertEquals( 3, targetModel.edge("d").edge("size").value )
        assertEquals( "Type00", targetModel.edge("e").edges("ad1")[0].edge("m").edge("n").edges("ad2")[0].edge("theType").value)
        assertEquals( "Type00", targetModel.edge("f").edges("a")[0].edges("b")[0].edge("t").value)
    }

    fun createSource(): Node {
        val root = Node()
        root.edge("x").edge("x").value = 1
        root.edge("x").edge("y").value = 22
        root.edge("x").edge("z").value = "James"
        root.edge("x").edge("y").edge("z").value = "Bond"
        root.edges("b")[0].edge("name").value = "DemoDatabase1"
        root.edges("b")[1].edge("name").value = "DemoDatabase2"
        root.edges("b")[2].edge("name").value = "DemoDatabase3"
        root.edges("b")[0].edge("suffix").value = "Suffix1"
        root.edges("b")[1].edge("suffix").value = "Suffix2"
        root.edges("b")[2].edge("suffix").value = "Suffix3"
        root.edges("c")[0].edges("col")[0].edge("type").value = "Type00"
        root.edges("c")[0].edges("col")[1].edge("type").value = "Type01"
        root.edges("c")[1].edges("col")[0].edge("type").value = "Type10"
        root.edges("c")[1].edges("col")[1].edge("type").value = "Type11"
        return root
    }
}