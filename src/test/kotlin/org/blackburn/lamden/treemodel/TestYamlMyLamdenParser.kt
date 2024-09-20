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
        assert(node.edge("a").edge("b").value == 1)
        assert(node.edge("a").edge("c").value == 2)
        assert(node.edge("d").edge("e").value == 3)
        assert(node.edges("f")[0].edge("x").value == "Hallo")
        assert(node.edges("f")[0].edge("aa").value == 100)
    }
}
