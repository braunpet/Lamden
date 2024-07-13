package org.blackburn.lamden.language

import kotlin.test.Test

class TestLamdenParser {

    @Test
    fun testParser1() {
        val parser = Parser();
        val src = """
            .a.f.g.name = concat(uppercase(.b.name),"Foo"); 
            .a.name = f(a(.b.n,5),.c.e);
        """.trimIndent()
        val transformationRules = parser.parse(src)
        print(transformationRules)
    }
}