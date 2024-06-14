package org.lamden.language

import org.lamden.grammar.LamdenBaseListener
import org.lamden.grammar.LamdenParser
import org.lamden.intermediate.*


class MyLamdenVisitor : LamdenBaseListener()
{
    var transformationRules = TransformationRules()
    private var currentCopyStatement = CopyStatement()
    private var currentLeftHandAttribute = LeftHandAttribute("")
    private var currentRightHandAttribute = RightHandAttribute("")
    private var currentFunctionParameter = FunctionParameter()
    private var collectionLiteralValue = StringBuilder()
    private var collectingLiteralValuesLevel = 0
    private var isFirstLiteralValueInCollection = mutableMapOf<Int, Boolean>()
    private var inFilterExpression = false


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
        }
    }

    override fun enterRighthds(ctx: LamdenParser.RighthdsContext?)
    {
        this.currentCopyStatement.right.function.functionName = "id"
    }

    override fun enterFunctionName(ctx: LamdenParser.FunctionNameContext?)
    {
        if (inFilterExpression == false)
        {
            this.currentCopyStatement.right.function.functionName = ctx?.IDENTIFIER().toString()
        } else
        {
            this.currentRightHandAttribute.sourceArrayFilterExpression.filterFunction = ctx?.IDENTIFIER().toString()
        }
    }


    override fun enterRightattributchain(ctx: LamdenParser.RightattributchainContext?)
    {
    }

    override fun exitRightattributchain(ctx: LamdenParser.RightattributchainContext?)
    {
        this.currentCopyStatement.right.function.parameters.add(currentFunctionParameter)
        this.currentFunctionParameter = FunctionParameter()
    }

    override fun enterRightattribut(ctx: LamdenParser.RightattributContext?)
    {
        this.currentRightHandAttribute = RightHandAttribute(attrName(ctx?.attrname()?.ATTRIBUT().toString()))
    }

    override fun exitRightattribut(ctx: LamdenParser.RightattributContext?)
    {
        this.currentFunctionParameter.type = FunctionParameterType.ATTRIBUTE_CHAIN
        this.currentFunctionParameter.attributeChain.add(this.currentRightHandAttribute)
        this.currentRightHandAttribute = RightHandAttribute("")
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
            this.currentCopyStatement.right.function.parameters.add(currentFunctionParameter)
            this.currentFunctionParameter = FunctionParameter()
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
            this.currentCopyStatement.right.function.parameters.add(currentFunctionParameter)
            this.currentFunctionParameter = FunctionParameter()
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
        this.collectionLiteralValue.append("mutableListOf(")
        this.isFirstLiteralValueInCollection[this.collectingLiteralValuesLevel] = true
    }

    override fun exitCollectionliteral(ctx: LamdenParser.CollectionliteralContext?)
    {
        this.collectingLiteralValuesLevel--
        this.collectionLiteralValue.append(")")

        if (collectingLiteralValuesLevel == 0)
        {
            this.currentFunctionParameter.literalValue = this.collectionLiteralValue.toString()
            this.currentCopyStatement.right.function.parameters.add(currentFunctionParameter)
            this.collectionLiteralValue.clear()
            this.currentFunctionParameter = FunctionParameter()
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
