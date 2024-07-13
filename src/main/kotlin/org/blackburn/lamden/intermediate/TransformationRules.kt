package org.blackburn.lamden.intermediate


class TransformationRules : AbstractModel<ILamdenIntermediateVisitor>()
{
    var packageName = ""
    var className = ""
    var sourceClassName = ""
    var targetClassName = ""
    var importStatements = mutableListOf<ImportStatement>()
    var copyStatements = mutableListOf<CopyStatement>()

    override fun accept(visitor: ILamdenIntermediateVisitor)
    {
        visitor.enterTransformationRules(this)
        accept(visitor, importStatements)
        accept(visitor, copyStatements)
        visitor.exitTransformationRules(this)
    }
}
