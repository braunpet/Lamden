package org.blackburn.towerbridge

import java.io.File

object RenderTemplateToFile {

    fun render(
        templateName: String,
        templateContent: String,
        model: Map<String, Any>,
        destinationDirectory: String,
        destinationFileName: String
    ) {
        val content = RenderTemplate.render(templateName, templateContent, model)
        File(destinationDirectory).mkdirs()
        File(destinationDirectory, destinationFileName).writeText(content)
    }
}
