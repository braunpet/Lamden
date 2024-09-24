package org.blackburn.lamden.intermediate

class LeftHandAttribute : AbstractAttribute
{
    var targetArrayType = TargetArrayType.NONE
    var leftIndexNumber = 0
    var leftIndexType = RangeLeftType.NONE
    var leftIndexLabel = ""
    var rightIndexLabel = ""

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
