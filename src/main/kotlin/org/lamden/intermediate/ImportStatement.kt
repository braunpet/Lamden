package org.lamden.intermediate

import org.lamden.intermediate.AbstractModel


class ImportStatement(var packageName: String) : AbstractModel<ILamdenIntermediateVisitor>()
{
    override fun accept(visitor: ILamdenIntermediateVisitor)
    {
        visitor.enterImportStatement(this)
        visitor.exitImportStatement(this)
    }
}
