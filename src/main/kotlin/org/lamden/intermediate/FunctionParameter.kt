package org.lamden.intermediate

class FunctionParameter() : AbstractModel<ILamdenIntermediateVisitor>()
{
    var attributeChain = mutableListOf<RightHandAttribute>()
    lateinit var literalValue : Any
    lateinit var type: FunctionParameterType

    constructor(vararg attr: RightHandAttribute) : this()
    {
        this.type = FunctionParameterType.ATTRIBUTE_CHAIN
        this.attributeChain.addAll(attr)
    }

    constructor(lit: String) : this()
    {
        this.type = FunctionParameterType.LITERAL_VALUE
        this.literalValue = lit
    }


    override fun accept(visitor: ILamdenIntermediateVisitor)
    {
        visitor.enterFunctionParameter(this)
        accept(visitor, attributeChain)
        visitor.exitFunctionParameter(this)
    }

    fun numberOfArrays(): Int
    {
        return this.attributeChain.filter { it.isArray }.size
    }
}
