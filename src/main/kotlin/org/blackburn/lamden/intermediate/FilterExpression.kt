package org.blackburn.lamden.intermediate


class FilterExpression : AbstractModel<ILamdenIntermediateVisitor>()
{
    var filterFunction = ""
    var attributeChain = mutableListOf<RightHandAttribute>()
    var operator : ComparisonOperator = ComparisonOperator.EQUAL
    var leftOperand : FilterOperand = FilterOperand()
    var rightOperand : FilterOperand = FilterOperand()
   
    override fun accept(visitor: ILamdenIntermediateVisitor)
    {

    }
}
