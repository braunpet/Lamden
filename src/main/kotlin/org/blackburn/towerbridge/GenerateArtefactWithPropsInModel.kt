package org.blackburn.towerbridge

object ModelMapProps {
    const val KEY_TEMPLATE_RESOURCE_NAME = "_templateResourceName"
    const val KEY_TEMPLATE_CONTENT = "_templateContent"
    const val KEY_DESTINATION_DIRECTORY = "_destinationDirectory"
    const val KEY_DESTINATION_FILE_NAME = "_destinationFileName"
}

class GenerateArtefactWithPropsInModel(
    private val model: Map<String, Any>,
) : IGenerator {
    override fun generate() {
        GenerateArtefact(
            model = model,
            templateResourceName = model[ModelMapProps.KEY_TEMPLATE_RESOURCE_NAME] as String,
            templateContent = model[ModelMapProps.KEY_TEMPLATE_CONTENT] as String,
            destinationDirectory = model[ModelMapProps.KEY_DESTINATION_DIRECTORY] as String,
            destinationFileName = model[ModelMapProps.KEY_DESTINATION_FILE_NAME] as String
        ).generate()
    }
}