package org.lamden.intermediate

import org.lamden.intermediate.AbstractModel


class LeftHandSide : AbstractModel<ILamdenIntermediateVisitor>()
{
    var attributeChain = mutableListOf<LeftHandAttribute>()

    override fun accept(visitor: ILamdenIntermediateVisitor)
    {
        visitor.enterLeftHandSide(this)
        accept(visitor, attributeChain)
        visitor.exitLeftHandSide(this)
    }

    fun numberOfArrays(): Int
    {
        return this.attributeChain.filter { it.isArray }.size
    }
}
