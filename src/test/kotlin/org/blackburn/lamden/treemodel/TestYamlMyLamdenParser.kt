package org.blackburn.lamden.treemodel

import kotlin.test.Test

class TestYamlMyLamdenParser {
    @Test
    fun test_read_yaml() {
        val yaml = """
            a:
              b: 1
              c: 2
            d:
              e: 3
            f:
              - x: "Hallo"
                aa: 100
              - y: "Hallo"
                aa: 100
              - z: "Hallo"
                aa: 100
        """.trimIndent()
        val parser = YamlParser()
        val node = parser.parseString(yaml)
        assert(node.edge("a").getValue("b") == 1)
        assert(node.edge("a").getValue("c") == 2)
        assert(node.edge("d").getValue("e") == 3)
        assert(node.edges("f")[0].getValue("x") == "Hallo")
        assert(node.edges("f")[0].getValue("aa") == 100)
    }
}
