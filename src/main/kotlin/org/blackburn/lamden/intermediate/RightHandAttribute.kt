package org.blackburn.lamden.intermediate

class RightHandAttribute : AbstractAttribute
{
    var sourceArrayFilterExpression = FilterExpression()
    var sourceArrayFilterType = ArrayFilterType.FILTER_ALL

    constructor(name: String, isarr: Boolean = false) : super(name, isarr)
    {
        this.isArray = isarr
    }

    override fun accept(visitor: ILamdenIntermediateVisitor)
    {
        visitor.enterRightHandAttribute(this)
        sourceArrayFilterExpression.accept(visitor)
        visitor.exitRightHandAttribute(this)
    }

}
