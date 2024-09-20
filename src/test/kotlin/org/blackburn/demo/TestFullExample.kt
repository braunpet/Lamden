package org.blackburn.demo

import org.blackburn.lamden.i2tl.Transform
import org.blackburn.lamden.language.MyLamdenParser
import org.blackburn.lamden.treemodel.YamlParser
import org.blackburn.towerbridge.GenerateArtefactWithPropsInModel
import org.blackburn.towerbridge.loadTemplate
import org.junit.Test

class TestFullExample {
    @Test
    fun testFullExample() {
        val inputModel = """
            packagePrefix : org.blackburn.demo
            resourceName: Person
            resourceAttributes:
              - attributeName: id
                attributeType: Long
              - attributeName: firstName
                attributeType: String
              - attributeName: lastName
                attributeType: String
        """.trimIndent()
        val inputModelRootNode = YamlParser().parseString(inputModel)

        val lamdenSourceCode = """
            .basePackage = .packagePrefix;
            .name = .resourceName;
            .attributes[+].name = uppercase(.resourceAttributes[*].attributeName);
            .attributes[=].type = .resourceAttributes[*].attributeType;
            ._templateResourceName = "model_db.ftl";
            ._destinationDirectory = "src-gen";
            ._destinationFileName = concat(.resourceName,"DBModel.java");
        """.trimIndent()

        val lamdenTransformationRules = MyLamdenParser().parse(lamdenSourceCode)
        val targetModel = Transform().transform(inputModelRootNode, lamdenTransformationRules)
        targetModel.edge("_templateContent").value = loadTemplate("model_db.ftl")

        GenerateArtefactWithPropsInModel(
            targetModel.toMap(),
        ).generate()
    }
}
