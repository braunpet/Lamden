package org.blackburn.lamden.language

import kotlin.test.Test

class TestLamdenMyLamdenParser {

    @Test
    fun testParser1() {
        val parser = MyLamdenParser();
        val src = """
            .a.f.g.name = concat(uppercase(.b.name),"Foo"); 
            .a.name = f(a(.b.n,5),.c.e);
        """.trimIndent()
        val transformationRules = parser.parse(src)
        print(transformationRules)
    }
}
