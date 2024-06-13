package org.lamden.intermediate

import org.lamden.intermediate.AbstractModel


class RightHandSide : AbstractModel<ILamdenIntermediateVisitor>()
{
    var function = Function()

    override fun accept(visitor: ILamdenIntermediateVisitor)
    {
        visitor.enterRightHandSide(this)
        function.accept(visitor)
        visitor.exitRightHandSide(this)
    }
    fun numberOfArrays(): Int
    {
        return this.function.parameters.map { p -> p.attributeChain.filter { it.isArray }.size }.max()
    }
}
