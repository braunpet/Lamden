package org.blackburn.demo

import org.blackburn.towerbridge.GenerateArtefact
import org.blackburn.towerbridge.loadTemplate
import kotlin.test.Test
import kotlin.test.assertNotNull

class TestCreateModelDBFile {
    @Test
    fun testCreateModelDBFile() {
        val template = loadTemplate("model_db.ftl")
        assertNotNull(template)

        val personDBModel = mutableMapOf<String, Any>()
        personDBModel["basePackage"] = "org.blackburn.demo"
        personDBModel["name"] = "Person"

        val attributes = mutableListOf<MutableMap<String, Any>>()
        personDBModel["attributes"] = attributes

        attributes.add(mutableMapOf("name" to "id", "type" to "Long"))
        attributes.add(mutableMapOf("name" to "firstName", "type" to "String"))
        attributes.add(mutableMapOf("name" to "lastName", "type" to "String"))

        GenerateArtefact(
            personDBModel,
            "model_db.ftl",
            template,
            "src-gen",
            "PersonDBModel.java"
        ).generate()
    }
}