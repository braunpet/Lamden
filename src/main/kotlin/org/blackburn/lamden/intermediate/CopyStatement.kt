package org.blackburn.lamden.intermediate

class CopyStatement : AbstractModel<ILamdenIntermediateVisitor>()
{
    var left = LeftHandSide()
    var right = RightHandSide()

    override fun accept(visitor: ILamdenIntermediateVisitor)
    {
        visitor.enterCopyStatement(this)
        left.accept(visitor)
        right.accept(visitor)
        visitor.exitCopyStatement(this)
    }
}
