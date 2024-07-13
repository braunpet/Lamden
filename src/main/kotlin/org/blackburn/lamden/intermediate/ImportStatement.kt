package org.blackburn.lamden.intermediate


class ImportStatement(var packageName: String) : AbstractModel<ILamdenIntermediateVisitor>()
{
    override fun accept(visitor: ILamdenIntermediateVisitor)
    {
        visitor.enterImportStatement(this)
        visitor.exitImportStatement(this)
    }
}
