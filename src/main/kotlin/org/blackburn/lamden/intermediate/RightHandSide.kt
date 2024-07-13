package org.blackburn.lamden.intermediate


class RightHandSide : AbstractModel<ILamdenIntermediateVisitor>() {
    var function = Function()

    fun isLiteral(): Boolean {
        return function.parameters.first().type == FunctionParameterType.LITERAL_VALUE
    }

    override fun accept(visitor: ILamdenIntermediateVisitor) {
        visitor.enterRightHandSide(this)
        function.accept(visitor)
        visitor.exitRightHandSide(this)
    }

    fun numberOfArrays(): Int {
        return this.function.parameters.map { p -> p.attributeChain.filter { it.isArray }.size }.max()
    }
}
