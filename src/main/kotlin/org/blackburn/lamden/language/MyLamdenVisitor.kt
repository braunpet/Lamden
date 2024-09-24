package org.blackburn.lamden.language

import org.blackburn.lamden.grammar.LamdenBaseListener
import org.blackburn.lamden.grammar.LamdenParser
import org.blackburn.lamden.intermediate.*
import org.blackburn.lamden.intermediate.Function


class MyLamdenVisitor : LamdenBaseListener()
{
    var transformationRules = TransformationRules()
    private var currentCopyStatement = CopyStatement()
    private var currentLeftHandAttribute = LeftHandAttribute("")
    private var currentRightHandAttribute = RightHandAttribute("")
    private var currentFunction = Function()
    private var functionStack = mutableListOf<Function>()
    private var functionParameterStack = mutableListOf<FunctionParameter>()
    private var currentFunctionParameter = FunctionParameter()
    private var currentFilterExpression = FilterExpression()
    private var nextOperandLeft = true
    private var collectionLiteralValue = StringBuilder()
    private var collectingLiteralValuesLevel = 0
    private var isFirstLiteralValueInCollection = mutableMapOf<Int, Boolean>()
    private var inFilterExpression = false


    override fun enterCopystmt(ctx: LamdenParser.CopystmtContext?)
    {
        this.isFirstLiteralValueInCollection = mutableMapOf()
        this.collectingLiteralValuesLevel = 0
        this.isFirstLiteralValueInCollection[0] = true
        this.currentCopyStatement.right.function.functionName = "id"
        this.currentFunction = this.currentCopyStatement.right.function
    }

    override fun exitCopystmt(ctx: LamdenParser.CopystmtContext?)
    {
        this.transformationRules.copyStatements.add(currentCopyStatement)
        this.currentCopyStatement = CopyStatement()
    }

    override fun enterLeftattribut(ctx: LamdenParser.LeftattributContext?)
    {
        this.currentLeftHandAttribute = LeftHandAttribute(attrName(ctx?.attrname()?.ATTRIBUT().toString()))
    }

    override fun exitLeftattribut(ctx: LamdenParser.LeftattributContext?)
    {
        this.currentCopyStatement.left.attributeChain.add(currentLeftHandAttribute)
    }

    override fun enterLeftattrarray(ctx: LamdenParser.LeftattrarrayContext?)
    {
        this.currentLeftHandAttribute.isArray = true
    }

    override fun enterLeftarraytype(ctx: LamdenParser.LeftarraytypeContext?)
    {
        if (ctx?.EQ() != null)
        {
            this.currentLeftHandAttribute.targetArrayType = TargetArrayType.OVERWRITE_ELEMENTS
        } else if (ctx?.PLUS() != null)
        {
            this.currentLeftHandAttribute.targetArrayType = TargetArrayType.ADD_ELEMENTS
        } else if (ctx?.range() != null)
        {
            this.currentLeftHandAttribute.targetArrayType = TargetArrayType.RANGE
            var rangeContext = ctx?.range()
            if (rangeContext?.NUMBER() != null)
            {
                this.currentLeftHandAttribute.leftIndexType = RangeLeftType.NUMBER
                this.currentLeftHandAttribute.leftIndexNumber = rangeContext?.NUMBER().toString().toInt()
                this.currentLeftHandAttribute.rightIndexLabel = rangeContext?.rangerightid()?.IDENTIFIER().toString()
            } else if (rangeContext?.ATSYMBOL() != null)
            {
                this.currentLeftHandAttribute.leftIndexType = RangeLeftType.NEXT_FREE
                this.currentLeftHandAttribute.rightIndexLabel = rangeContext?.rangerightid()?.IDENTIFIER().toString()
            } else if (rangeContext?.rangeleftid()?.IDENTIFIER() != null)
            {
                this.currentLeftHandAttribute.leftIndexType = RangeLeftType.LABEL
                this.currentLeftHandAttribute.leftIndexLabel = rangeContext?.rangeleftid()?.IDENTIFIER().toString()
                this.currentLeftHandAttribute.rightIndexLabel = rangeContext?.rangerightid()?.IDENTIFIER().toString()
            }
        }
    }

    override fun enterRighthds(ctx: LamdenParser.RighthdsContext?)
    {
        this.functionParameterStack.add(this.currentFunctionParameter)
        this.currentFunctionParameter = FunctionParameter()
    }

    override fun exitRighthds(ctx: LamdenParser.RighthdsContext?)
    {
        this.currentFunction.parameters.add(currentFunctionParameter)
        this.currentFunctionParameter = this.functionParameterStack.removeLast()
    }

    override fun enterRighthdsfunction(ctx: LamdenParser.RighthdsfunctionContext?)
    {
        this.functionStack.add(this.currentFunction)
        this.currentFunction = Function()
    }

    override fun exitRighthdsfunction(ctx: LamdenParser.RighthdsfunctionContext?)
    {
        this.currentFunctionParameter.function = this.currentFunction
        this.currentFunctionParameter.type = FunctionParameterType.FUNCTION
        this.currentFunction = this.functionStack.removeLast()
    }

    override fun enterFunctionName(ctx: LamdenParser.FunctionNameContext?)
    {
        if (inFilterExpression == false)
        {
            this.currentFunction.functionName = ctx?.IDENTIFIER().toString()
        } else
        {
            this.currentRightHandAttribute.sourceArrayFilterExpression.filterFunction = ctx?.IDENTIFIER().toString()
        }
    }


    override fun enterRightattributchain(ctx: LamdenParser.RightattributchainContext?)
    {
        this.currentFunctionParameter.type = FunctionParameterType.ATTRIBUTE_CHAIN
    }

    override fun exitRightattributchain(ctx: LamdenParser.RightattributchainContext?)
    {
    }

    override fun enterRightattribut(ctx: LamdenParser.RightattributContext?)
    {
        this.currentRightHandAttribute = RightHandAttribute(attrName(ctx?.attrname()?.ATTRIBUT().toString()))
        this.currentFunctionParameter.attributeChain.add(this.currentRightHandAttribute)
    }

    override fun enterRightattrarray(ctx: LamdenParser.RightattrarrayContext?)
    {
        this.currentRightHandAttribute.isArray = true
    }

    override fun enterRightarraytype(ctx: LamdenParser.RightarraytypeContext?)
    {
        if (ctx?.STAR() != null)
        {
            this.currentRightHandAttribute.sourceArrayFilterType = ArrayFilterType.FILTER_ALL
        } else if (ctx?.LAST() != null)
        {
            this.currentRightHandAttribute.sourceArrayFilterType = ArrayFilterType.APPLY_LAST_FILTER
        } else
        {
            this.currentRightHandAttribute.sourceArrayFilterType = ArrayFilterType.EXPRESSION
            this.inFilterExpression = true
        }
    }

    override fun enterFilterExpr(ctx: LamdenParser.FilterExprContext?)
    {
        val operatorAsString = ctx?.comparisonOp()?.text
        val operator = ComparisonOperator.fromValue(operatorAsString!!)
        currentFilterExpression.operator = operator!!

        val op1 = ctx?.operand(0)
        val op2 = ctx?.operand(1)

        currentFilterExpression.leftOperand = createFilterOperand(op1)
        currentFilterExpression.rightOperand = createFilterOperand(op2)

        this.currentRightHandAttribute.sourceArrayFilterExpression = currentFilterExpression
        this.currentFilterExpression = FilterExpression()
    }

    private fun createFilterOperand(ctx: LamdenParser.OperandContext?): FilterOperand
    {
        val returnValue = FilterOperand()

        if (ctx?.NUMBER() != null)
        {
            returnValue.type = OperandType.NUMBER
            returnValue.number = ctx.NUMBER().toString().toInt()
        } else if (ctx?.TEXT() != null)
        {
            returnValue.type = OperandType.TEXT
            returnValue.text = ctx.TEXT().toString().trim('\"')
        } else
        {
            returnValue.type = OperandType.ATTRIBUTE
            val attributeName = ctx?.variable()?.ATTRIBUT().toString()
            returnValue.attributeName = attrName(attributeName)
        }

        return returnValue
    }

    override fun exitRightarraytype(ctx: LamdenParser.RightarraytypeContext?)
    {
        this.inFilterExpression = false
    }

    override fun enterAttrname(ctx: LamdenParser.AttrnameContext?)
    {
        if (this.inFilterExpression == true)
        {
            this.currentRightHandAttribute.sourceArrayFilterExpression.attributeChain.add(
                RightHandAttribute(
                    attrName(
                        ctx?.ATTRIBUT().toString()
                    )
                )
            )
        }
    }

    override fun enterNumberliteral(ctx: LamdenParser.NumberliteralContext?)
    {
        this.currentFunctionParameter.type = FunctionParameterType.LITERAL_VALUE

        if (this.collectingLiteralValuesLevel == 0)
        {
            this.currentFunctionParameter.literalValue = ctx?.NUMBER().toString().toInt()
            this.currentFunctionParameter.type = FunctionParameterType.LITERAL_VALUE
        } else
        {
            if (this.isFirstLiteralValueInCollection[this.collectingLiteralValuesLevel] == false)
            {
                this.collectionLiteralValue.append(",")
            } else
            {
                this.isFirstLiteralValueInCollection[this.collectingLiteralValuesLevel] = false
            }

            this.collectionLiteralValue.append(ctx?.NUMBER().toString())
        }
    }

    override fun enterTextliteral(ctx: LamdenParser.TextliteralContext?)
    {
        this.currentFunctionParameter.type = FunctionParameterType.LITERAL_VALUE

        if (this.collectingLiteralValuesLevel == 0)
        {
            this.currentFunctionParameter.literalValue = ctx?.TEXT().toString().trim('\"')
            this.currentFunctionParameter.type = FunctionParameterType.LITERAL_VALUE
        } else
        {
            if (this.isFirstLiteralValueInCollection[this.collectingLiteralValuesLevel] == false)
            {
                this.collectionLiteralValue.append(",")
            } else
            {
                this.isFirstLiteralValueInCollection[this.collectingLiteralValuesLevel] = false
            }

            this.collectionLiteralValue.append(ctx?.TEXT().toString())
        }
    }

    override fun enterCollectionliteral(ctx: LamdenParser.CollectionliteralContext?)
    {
        if (this.isFirstLiteralValueInCollection[this.collectingLiteralValuesLevel] == false)
        {
            this.collectionLiteralValue.append(",")
        } else
        {
            this.isFirstLiteralValueInCollection[this.collectingLiteralValuesLevel] = false
        }

        this.collectingLiteralValuesLevel++
        this.collectionLiteralValue.append("[")
        this.isFirstLiteralValueInCollection[this.collectingLiteralValuesLevel] = true
    }

    override fun exitCollectionliteral(ctx: LamdenParser.CollectionliteralContext?)
    {
        this.isFirstLiteralValueInCollection[this.collectingLiteralValuesLevel] = true
        this.collectingLiteralValuesLevel--
        this.collectionLiteralValue.append("]")

        if (collectingLiteralValuesLevel == 0)
        {
            this.currentFunctionParameter.literalValue = this.collectionLiteralValue.toString()
            this.currentFunctionParameter.type = FunctionParameterType.LITERAL_VALUE
            this.collectionLiteralValue.clear()
        }
    }

    private fun attrName(name: String): String
    {
        if (name.startsWith("."))
        {
            return name.substring(1)
        } else
        {
            return name
        }
    }
}
