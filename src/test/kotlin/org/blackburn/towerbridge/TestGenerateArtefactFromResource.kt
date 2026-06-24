package org.blackburn.towerbridge

import org.assertj.core.api.Assertions.assertThat
import java.io.File
import kotlin.test.Test

class TestGenerateArtefactFromResource {

    @Test
    fun test1() {
        val model = mapOf<String, Any>("name" to "James")
        RenderTemplateToFile.render("test.ftl", loadTemplate("test.ftl"), model, "src-gen", "test.txt")

        assertThat(File("src-gen/test.txt").readText()).isEqualTo("Hello James")
        File("src-gen/test.txt").delete()
    }
}
