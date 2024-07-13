package org.blackburn.towerbridge

class GenerateArtefactsWithPropsInModels(private val models: List<Map<String, Any>>) : IGenerator {
    override fun generate() {
        models.forEach { model ->
            GenerateArtefactWithPropsInModel(model).generate()
        }
    }
}