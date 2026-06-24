package org.blackburn.lamden.example

import org.blackburn.lamden.treemodel.Node
import org.blackburn.towerbridge.RenderTemplate
import org.blackburn.towerbridge.loadTemplate
import org.blackburn.towerbridge.toMap

object KotlinTemplateGenerator {

    fun generate(codeModel: Node): String {
        @Suppress("UNCHECKED_CAST")
        val model = codeModel.toMap() as Map<String, Any>
        val template = loadTemplate("kotlin_class.ftl")
        return RenderTemplate.render("kotlin_class.ftl", template, model)
    }
}
