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
        assert(node.getValue("packagePrefix") == "org.blackburn.demo")
        assert(node.getValue("resourceName") == "Person")
        assert(node.edges("resourceAttributes")[0].getValue("attributeName") == "id")
        assert(node.edges("resourceAttributes")[0].getValue("attributeType") == "Long")
        assert(node.edges("resourceAttributes")[1].getValue("attributeName") == "firstName")
        assert(node.edges("resourceAttributes")[1].getValue("attributeType") == "String")
        assert(node.edges("resourceAttributes")[2].getValue("attributeName") == "lastName")
        assert(node.edges("resourceAttributes")[2].getValue("attributeType") == "String")
    }
}