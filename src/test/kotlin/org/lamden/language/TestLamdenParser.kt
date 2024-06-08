package org.lamden.language

import de.fhws.applab.blackburn.lamden.language.Parser
import kotlin.test.Test

class TestLamdenParser {

    @Test
    fun testParser1() {
        var parser = Parser();
        var src = """
            package de.test
            import demo
            source src
            target tgt
            class FirstDemo
            .a.name = .b.name
        """.trimIndent()
        var transformationRules = parser.parse(src)
        print(transformationRules)
    }
}