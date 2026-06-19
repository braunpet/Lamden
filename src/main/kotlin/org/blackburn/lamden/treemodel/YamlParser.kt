package org.blackburn.lamden.treemodel

import com.charleskorn.kaml.Yaml
import com.charleskorn.kaml.YamlNode
import com.charleskorn.kaml.yamlMap

class YamlParser {
    fun parseString(src: String): Node {
        val returnValue = Node()
        parseYamlNode(Yaml.default.parseToYamlNode(src), returnValue)
        return returnValue
    }

    private fun parseYamlNode(node: YamlNode, result: Node) {
        node.yamlMap.entries.forEach() {
            val key = it.key.content
            val value = it.value
            if (value is com.charleskorn.kaml.YamlScalar) {
                val theValue = value.content.toIntOrNull()
                    ?: value.content.toDoubleOrNull()
                    ?: value.content.toBooleanStrictOrNull()
                    ?: value.content
                result.edge(key).value = theValue
            } else if (value is com.charleskorn.kaml.YamlList) {
                value.items.forEach { item ->
                    parseYamlNode(item, result.edges(key).add())
                }
            } else if (value is com.charleskorn.kaml.YamlMap) {
                parseYamlNode(value, result.edge(key))
            }
        }
    }
}