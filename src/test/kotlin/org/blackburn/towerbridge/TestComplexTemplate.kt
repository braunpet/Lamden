package org.blackburn.towerbridge

import org.assertj.core.api.Assertions.assertThat
import java.io.File
import kotlin.test.Test

class TestComplexTemplate {

    @Test
    fun test1() {
        val template = Thread.currentThread().contextClassLoader.getResourceAsStream("movies.ftl")
        val content = template?.bufferedReader().use { it?.readText() }

        val model = mutableMapOf<String, Any>()
        model["firstName"] = "James"
        model["lastName"] = "Bond"
        val movies = mutableListOf<MutableMap<String,Any>>()
        model["movies"] = movies
        movies.add(mutableMapOf("title" to "Dr. No", "year" to 1962))
        movies.add(mutableMapOf("title" to "From Russia With Love", "year" to 1963))

        val artefact = GenerateArtefact(model, "movies.ftl", content!!, "src-gen", "test.txt")
        artefact.generate()
        val actualContent = File("src-gen/test.txt").readText()
        assertThat(actualContent).isEqualTo("# Actor: James Bond\n" +
                "\n" +
                "# Movies\n" +
                "\n" +
                "- Dr. No (1962)\n" +
                "- From Russia With Love (1963)\n")
        File("src-gen/movies.txt").delete()
    }
}