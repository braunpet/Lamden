package org.blackburn.lamden.intermediate

class LeftHandAttribute : AbstractAttribute
{
    var targetArrayType = TargetArrayType.ADD_ELEMENTS

    constructor(name: String, isarr: Boolean = false) : super(name, isarr)
    {
        this.isArray = isarr
    }

    override fun accept(visitor: ILamdenIntermediateVisitor)
    {
        visitor.enterLeftHandAttribute(this)
        visitor.exitLeftHandAttribute(this)
    }
}
