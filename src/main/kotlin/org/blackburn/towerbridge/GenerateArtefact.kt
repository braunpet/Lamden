package org.blackburn.towerbridge

import freemarker.cache.StringTemplateLoader
import freemarker.template.Configuration
import freemarker.template.TemplateExceptionHandler
import java.io.File
import java.io.Writer

class GenerateArtefact(
    private val model: Map<String, Any>,
    private val templateResourceName: String,
    private val templateContent : String,
    private val destinationDirectory: String,
    private val destinationFileName: String
) : IGenerator {
    private val freemarkerConfig = Configuration(Configuration.VERSION_2_3_29)

    init {
        val templateLoader = StringTemplateLoader()
        templateLoader.putTemplate(templateResourceName, templateContent)

        freemarkerConfig.templateLoader = templateLoader
        freemarkerConfig.defaultEncoding = "UTF-8"
        freemarkerConfig.templateExceptionHandler = TemplateExceptionHandler.RETHROW_HANDLER
        freemarkerConfig.logTemplateExceptions = false
        freemarkerConfig.wrapUncheckedExceptions = true
        freemarkerConfig.fallbackOnNullLoopVariable = false
    }

    private var writer: Writer? = null

    override fun generate() {
        createDestinationDirectory()
        configureGeneratorToWriteToFile()
        doGeneration()
    }

    private fun doGeneration() {
        freemarkerConfig.getTemplate(templateResourceName).process(this.model, writer)
    }

    private fun path(vararg element: String): String {
        return element.joinToString(File.separator)
    }

    private fun fullFileName(): String {
        return path(destinationDirectory, destinationFileName)
    }

    private fun createDestinationDirectory() {
        File(destinationDirectory).mkdirs()
    }

    private fun configureGeneratorToWriteToFile() {
        writer = File(fullFileName()).printWriter()
    }
}
