package org.blackburn.towerbridge

import org.assertj.core.api.Assertions.assertThat
import java.io.File
import kotlin.test.Test

class TestGenerateArtefact {

    val template = """
        Hello ${"$"}{name}
    """.trimIndent()

    @Test
    fun test1() {
        val model = mutableMapOf<String, Any>()
        model["name"] = "James"
        val artefact = GenerateArtefact(model, "test.ftl", template, "src-gen", "test.txt")
        artefact.generate()
        val actualContent = File("src-gen/test.txt").readText()
        assertThat(actualContent).isEqualTo("Hello James")
        File("src-gen/test.txt").delete()
    }

    @Test
    fun test2() {
        val model = mutableMapOf<String, Any>()
        model["name"] = "James"
        model[ModelMapProps.KEY_TEMPLATE_RESOURCE_NAME] = "test.ftl"
        model[ModelMapProps.KEY_DESTINATION_DIRECTORY] = "src-gen"
        model[ModelMapProps.KEY_DESTINATION_FILE_NAME] = "test.txt"
        model[ModelMapProps.KEY_TEMPLATE_CONTENT] = template

        val artefact = GenerateArtefactWithPropsInModel(model)
        artefact.generate()
        val actualContent = File("src-gen/test.txt").readText()
        assertThat(actualContent).isEqualTo("Hello James")
        File("src-gen/test.txt").delete()
    }

    @Test
    fun test3() {
        val model1 = createModel("Peter", 1)
        val model2 = createModel("Julius", 2)

        val artefact = GenerateArtefactsWithPropsInModels(listOf(model1, model2))
        artefact.generate()

        val actualContent1 = File("src-gen/test1.txt").readText()
        val actualContent2 = File("src-gen/test2.txt").readText()

        assertThat(actualContent1).isEqualTo("Hello Peter")
        assertThat(actualContent2).isEqualTo("Hello Julius")

        File("src-gen/test1.txt").delete()
        File("src-gen/test2.txt").delete()
    }

    private fun createModel( name: String , number : Int ) : Map<String, Any> {
        val model = mutableMapOf<String, Any>()

        model["name"] = name
        model[ModelMapProps.KEY_TEMPLATE_RESOURCE_NAME] = "test.ftl"
        model[ModelMapProps.KEY_DESTINATION_DIRECTORY] = "src-gen"
        model[ModelMapProps.KEY_DESTINATION_FILE_NAME] = "test${number}.txt"
        model[ModelMapProps.KEY_TEMPLATE_CONTENT] = template

        return model
    }
}