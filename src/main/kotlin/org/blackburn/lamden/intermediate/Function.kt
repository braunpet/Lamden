package org.blackburn.lamden.intermediate

class Function : AbstractModel<ILamdenIntermediateVisitor>()
{
    var functionName = ""
    var parameters = mutableListOf<FunctionParameter>()

    override fun accept(visitor: ILamdenIntermediateVisitor)
    {
        visitor.enterFunction(this)
        accept(visitor, parameters)
        visitor.exitFunction(this)
    }
}
