package org.blackburn.demo

import org.blackburn.lamden.treemodel.YamlParser
import kotlin.test.Test

class TestParseYaml {
    @Test
    fun testParseYaml() {
        val yaml = """
            packagePrefix : org.blackburn.demo
            resourceName: Person
            resourceAttributes:
              - attributeName: id
                attributeType: Long
              - attributeName: firstName
                attributeType: String
              - attributeName: lastName
                attributeType: String
        """.trimIndent()
        val parser = YamlParser()
        val node = parser.parseString(yaml)
        assert(node.edge("packagePrefix").value == "org.blackburn.demo")
        assert(node.edge("resourceName").value == "Person")
        assert(node.edges("resourceAttributes")[0].edge("attributeName").value == "id")
        assert(node.edges("resourceAttributes")[0].edge("attributeType").value == "Long")
        assert(node.edges("resourceAttributes")[1].edge("attributeName").value == "firstName")
        assert(node.edges("resourceAttributes")[1].edge("attributeType").value == "String")
        assert(node.edges("resourceAttributes")[2].edge("attributeName").value == "lastName")
        assert(node.edges("resourceAttributes")[2].edge("attributeType").value == "String")
    }
}