package org.blackburn.towerbridge

import freemarker.cache.StringTemplateLoader
import freemarker.template.Configuration
import freemarker.template.TemplateExceptionHandler
import java.io.StringWriter

object RenderTemplate {

    fun render(templateName: String, templateContent: String, model: Map<String, Any>): String {
        val config = Configuration(Configuration.VERSION_2_3_29)
        val loader = StringTemplateLoader()
        loader.putTemplate(templateName, templateContent)
        config.templateLoader = loader
        config.defaultEncoding = "UTF-8"
        config.templateExceptionHandler = TemplateExceptionHandler.RETHROW_HANDLER
        config.logTemplateExceptions = false
        config.wrapUncheckedExceptions = true
        config.fallbackOnNullLoopVariable = false

        val writer = StringWriter()
        config.getTemplate(templateName).process(model, writer)
        return writer.toString()
    }
}
