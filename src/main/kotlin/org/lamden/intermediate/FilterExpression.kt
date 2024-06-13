package org.lamden.intermediate


class FilterExpression : AbstractModel<ILamdenIntermediateVisitor>()
{
    var filterFunction = ""
    var attributeChain = mutableListOf<RightHandAttribute>()
   
    override fun accept(visitor: ILamdenIntermediateVisitor)
    {

    }
}
