package org.blackburn.towerbridge

import org.assertj.core.api.Assertions.assertThat
import java.io.File
import kotlin.test.Test

class TestGenerateArtefactFromResource {
    @Test
    fun test1() {
        val model = mutableMapOf<String, Any>()
        model["name"] = "James"

        val template = Thread.currentThread().contextClassLoader.getResourceAsStream("test.ftl")
        val content = template?.bufferedReader().use { it?.readText() }
        val artefact = GenerateArtefact(model, "test.ftl", content!!, "src-gen", "test.txt")

        artefact.generate()

        val actualContent = File("src-gen/test.txt").readText()
        assertThat(actualContent).isEqualTo("Hello James")
        File("src-gen/test.txt").delete()
    }
}