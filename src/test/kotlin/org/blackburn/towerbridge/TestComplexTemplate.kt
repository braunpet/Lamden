package org.blackburn.towerbridge

import org.assertj.core.api.Assertions.assertThat
import java.io.File
import kotlin.test.Test

class TestComplexTemplate {

    @Test
    fun test1() {
        val content = loadTemplate("movies.ftl")
        val model = mutableMapOf<String, Any>(
            "firstName" to "James",
            "lastName"  to "Bond",
            "movies"    to mutableListOf(
                mutableMapOf("title" to "Dr. No",                  "year" to 1962),
                mutableMapOf("title" to "From Russia With Love",    "year" to 1963)
            )
        )

        RenderTemplateToFile.render("movies.ftl", content, model, "src-gen", "test.txt")

        assertThat(File("src-gen/test.txt").readText()).isEqualTo(
            "# Actor: James Bond\n\n# Movies\n\n- Dr. No (1962)\n- From Russia With Love (1963)\n"
        )
        File("src-gen/test.txt").delete()
    }
}
