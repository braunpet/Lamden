package org.blackburn.lamden.i2tl

import org.blackburn.lamden.intermediate.*
import org.blackburn.lamden.intermediate.Function
import org.blackburn.lamden.treelang.*
import org.blackburn.lamden.treemodel.Node

class Transform
{

    private val merger = MergeSubtreesCommand()

    fun transform(source: Node, rules: TransformationRules): Node
    {
        var result = Node()

        for (rule in rules.copyStatements)
        {
            val intermediateResult = executeRule(source, rule)
            merger.path = translateLeftAttributeChainToPath(rule.left.attributeChain)
            result = merger.execute(intermediateResult)
        }

        return result
    }

    private fun executeRule(source: Node, rule: CopyStatement): Node
    {
        /* Evaluate the function with all parameters, the result is a subtree of source */
        val sourceAfterEvaluation = executeRightHandSide(source, rule.right)

        /* Now modify the structure of the extracted subtree to match to left-hand side */
        /* This is only necessary if the right hand-side is also a tree, but not a literal */
        val modifiedSubtree = modifySubtreeStructure(sourceAfterEvaluation, rule)

        return modifiedSubtree
    }

    private fun executeRightHandSide(source: Node, rightHandSide: RightHandSide): Node
    {
        /* Call the function and create a new subtree */
        return executeFunction(source, rightHandSide.function)
    }

    private fun executeFunction(source: Node, function: Function): Node
    {
        val subtrees = convertAllFunctionParametersToSubtrees(source, function)

        return if (subtrees.isEmpty())
        {
            executeFunctionNoParameters(function, source)
        } else if (subtrees.size == 1)
        {
            executeFunctionOneParameter(function, subtrees.first())
        } else if (subtrees.size == 2)
        {
            executeFunctionTwoParameters(function, subtrees)
        } else if (subtrees.size == 3)
        {
            executeFunctionThreeParameters(function, subtrees)
        } else
        {
            throw IllegalArgumentException("Only functions with 0, 1 or 2 parameters are supported.")
        }
    }

    private fun executeFunctionNoParameters(function: Function, source: Node): Node
    {
        /* Currently not implemented */
        return Node()
    }

    private fun executeFunctionOneParameter(function: Function, subtree: Node): Node
    {
        return when (function.functionName)
        {
            /* Add functions that work on the whole subtree here */
            "size" -> ExecuteSizeFunctionCommand().execute(subtree)
            "expand" -> ExecuteExpandFunctionCommand(merger.allNextPositions(), Node()).execute(subtree)
            "split" -> ExecuteSplitFunctionCommand().execute(subtree)
            /* Everything else are functions that work on all leafs of the subtree */
            else ->
            {
                val f = translateFunctionToLambda1(function)
                ExecuteUnaryLeafFunctionCommand(f).execute(subtree)
            }
        }
    }

    private fun executeFunctionTwoParameters(function: Function, subtrees: List<Node>): Node
    {
        return when (function.functionName)
        {
            "expand" ->
            {
                ExecuteExpandFunctionCommand(merger.allNextPositions(), subtrees[1]).execute(subtrees[0])
            }

            else ->
            {
                ExecuteBinaryLeafFunctionCommand(
                    subtrees[1],
                    translateFunctionToLambda2(function)
                ).execute(subtrees[0])
            }
        }
    }

    private fun executeFunctionThreeParameters(function: Function, subtrees: List<Node>): Node
    {
        return when (function.functionName)
        {
            "expand" ->
            {
                ExecuteExpandFunctionCommand(merger.allNextPositions(), subtrees[1], subtrees[2]).execute(subtrees[0])
            }

            else ->
            {
                throw IllegalArgumentException()
            }
        }
    }

    private fun convertAllFunctionParametersToSubtrees(source: Node, function: Function): List<Node>
    {
        return function.parameters.map { convertFunctionParameterToSubtree(source, it) }
    }

    private fun convertFunctionParameterToSubtree(source: Node, parameter: FunctionParameter): Node
    {
        return when (parameter.type)
        {
            FunctionParameterType.LITERAL_VALUE -> convertLiteralToArtificialTree(parameter.literalValue)
            FunctionParameterType.ATTRIBUTE_CHAIN -> copyFromSource(source, parameter.attributeChain)
            else -> executeFunction(source, parameter.function)
        }
    }

    private fun convertLiteralToArtificialTree(literal: Any): Node
    {
        val returnValue = Node()

        if (literal is Int)
        {
            returnValue.value = literal
        } else if (literal is String)
        {
            val literalString = literal as String
            if (literalString.startsWith("["))
            {
                val cleanedLiteral = literalString.removeSurrounding("[", "]")
                val splitArray = cleanedLiteral.split(",")
                val arrayOfNumbers = splitArray.map { it.trim().toIntOrNull() ?: it }
                arrayOfNumbers.forEachIndexed { index, element ->
                    returnValue.edges("hidden")[index].edge("hidden").value = element
                }
            } else
            {
                returnValue.value = literal
            }
        }

        return returnValue
    }

    private fun translateFunctionToLambda1(function: Function): (Node) -> Node
    {
        return when (function.functionName)
        {
            "uppercase" -> { node -> Node().also { it.value = node.value.toString().uppercase() } }
            "fooNumber" -> { node -> Node().also { it.value = node.value as Int + 42 } }
            "foo" -> { node -> Node().also { it.value = node.value.toString() + "Foo" } }
            "not" -> { node -> Node().also { it.value = !(node.value as Boolean) } }
            else -> { node -> Node().also { it.value = node.value } }
        }
    }

    private fun translateFunctionToLambda2(function: Function): (Node, Node) -> Node
    {
        return when (function.functionName)
        {
            "add" -> { node1, node2 -> Node().also { it.value = node1.value as Int + node2.value as Int } }
            "concat" -> { node1, node2 -> Node().also { it.value = node1.value as String + node2.value as String } }
            else -> { node1, _ -> Node().also { it.value = node1.value } }
        }
    }

    private fun copyFromSource(source: Node, chain: MutableList<RightHandAttribute>): Node
    {
        val path = translateAttributeChainToPath(chain)
        val command = CopySubtreeCommand(path)
        return command.execute(source)
    }

    private fun translateAttributeChainToPath(chain: MutableList<RightHandAttribute>): Path
    {
        val returnValue = Path()
        returnValue.pattern = chain.map { translateAttributeToEdgePattern(it) }.toMutableList()
        return returnValue
    }

    private fun translateAttributeToEdgePattern(attr: RightHandAttribute): EdgePattern
    {
        val returnValue = EdgePattern()
        returnValue.varNamePattern = attr.attributeName
        returnValue.isEdgeCollection = attr.isArray

        if (attr.sourceArrayFilterType == ArrayFilterType.EXPRESSION)
        {
            returnValue.filter = translateFilterExpression(attr.sourceArrayFilterExpression)
        }

        return returnValue
    }

    private fun translateFilterExpression(filterExpression: FilterExpression): (Node) -> Boolean
    {
        return genericFilterFunction(filterExpression)
    }

    private fun genericFilterFunction(filterExpression: FilterExpression): (Node) -> Boolean
    {
        return { node ->
            val leftOp = getOperandValue(filterExpression.leftOperand, node)
            val rightOp = getOperandValue(filterExpression.rightOperand, node)

            when (filterExpression.operator)
            {
                ComparisonOperator.EQUAL -> leftOp == rightOp
                ComparisonOperator.NOT_EQUAL -> leftOp != rightOp
                else -> false
            }
        }
    }

    private fun getOperandValue(operand: FilterOperand, node: Node): Any?
    {
        return when (operand.type)
        {
            OperandType.NUMBER -> operand.number
            OperandType.TEXT -> operand.text
            OperandType.ATTRIBUTE -> getNodeValue(node, operand.attributeName)
        }
    }

    private fun getNodeValue(node: Node, edgeName: String): Any?
    {
        return node.edge(edgeName).value
    }

    private fun modifySubtreeStructure(subtree: Node, rule: CopyStatement): Node
    {
        val left = rule.left.attributeChain
        val right = createListOfRightHandAttributesFromSubtree(subtree)

        val pathToRename = createPathToRename(left, right)
        val renameSubtreeCommand = RenameSubtreeCommand(pathToRename)
        return renameSubtreeCommand.execute(subtree)
    }

    private fun createListOfRightHandAttributesFromSubtree(subtree: Node): List<RightHandAttribute>
    {
        val returnValue = mutableListOf<RightHandAttribute>()
        createListOfLeftHandAttributesFromSubtreeIter(subtree, returnValue)
        return returnValue
    }

    private fun createListOfLeftHandAttributesFromSubtreeIter(subtree: Node, result: MutableList<RightHandAttribute>)
    {
        if (subtree.allEdges().isNotEmpty())
        {
            val edgeName = subtree.allEdges().first()
            if (subtree.hasSimpleEdge(edgeName))
            {
                result.add(RightHandAttribute(edgeName))
                createListOfLeftHandAttributesFromSubtreeIter(subtree.edge(edgeName), result)
            } else if (subtree.hasCollectionEdge(edgeName))
            {
                result.add(RightHandAttribute(edgeName, true))
                createListOfLeftHandAttributesFromSubtreeIter(subtree.edges(edgeName)[0], result)
            }
        }
    }

    private fun createPathToRename(left: List<LeftHandAttribute>, right: List<RightHandAttribute>): Path
    {
        val returnValue = Path()

        var leftIndex = left.size - 1
        var rightIndex = right.size - 1

        while (leftIndex >= 0 && rightIndex >= 0)
        {
            val leftAttr = left[leftIndex]
            val rightAttr = right[rightIndex]

            if (leftAttr.isArray == rightAttr.isArray)
            {
                returnValue.pattern.add(0, translateLeftAttributeToEdgePattern(leftAttr))
                leftIndex--
                rightIndex--
            } else if (leftAttr.isArray)
            {
                val newPathElement = translateAttributeToEdgePattern(rightAttr)
                newPathElement.edgeOperation = EdgeOperation.REMOVE_FROM_PATH
                returnValue.pattern.add(0, newPathElement)
                rightIndex--
            } else
            {
                val newPathElement = translateLeftAttributeToEdgePattern(leftAttr)
                newPathElement.edgeOperation = EdgeOperation.ADD_TO_PATH
                returnValue.pattern.add(0, newPathElement)
                leftIndex--
            }
        }

        while (leftIndex >= 0)
        {
            val newPathElement = translateLeftAttributeToEdgePattern(left[leftIndex])
            newPathElement.edgeOperation = EdgeOperation.ADD_TO_PATH
            returnValue.pattern.add(0, newPathElement)
            leftIndex--
        }

        while (rightIndex >= 0)
        {
            val newPathElement = translateAttributeToEdgePattern(right[rightIndex])
            newPathElement.edgeOperation = EdgeOperation.REMOVE_FROM_PATH
            returnValue.pattern.add(0, newPathElement)
            rightIndex--
        }

        return returnValue
    }

    private fun translateLeftAttributeChainToPath(chain: MutableList<LeftHandAttribute>): Path
    {
        val returnValue = Path()
        returnValue.pattern = chain.map { translateLeftAttributeToEdgePattern(it) }.toMutableList()
        return returnValue
    }

    private fun translateLeftAttributeToEdgePattern(attr: LeftHandAttribute): EdgePattern
    {
        val returnValue = EdgePattern()
        returnValue.varNamePattern = attr.attributeName
        returnValue.isEdgeCollection = attr.isArray
        returnValue.arrayOperation = when (attr.targetArrayType)
        {
            TargetArrayType.ADD_ELEMENTS -> ArrayOperation.ADD
            TargetArrayType.OVERWRITE_ELEMENTS -> ArrayOperation.OVERWRITE
            else -> ArrayOperation.NONE
        }

        if (attr.targetArrayType == TargetArrayType.RANGE)
        {
            if (attr.leftIndexType == RangeLeftType.NUMBER)
            {
                returnValue.arrayOperation = ArrayOperation.START_AT_INDEX
                returnValue.startAtIndex = attr.leftIndexNumber
            } else if (attr.leftIndexType == RangeLeftType.LABEL)
            {
                returnValue.arrayOperation = ArrayOperation.START_AT_LABEL
                returnValue.startAtLabel = attr.leftIndexLabel
            } else if (attr.leftIndexType == RangeLeftType.NEXT_FREE)
            {
                returnValue.arrayOperation = ArrayOperation.NEXT_FREE
            }
            returnValue.saveLastIndexAsLabel = attr.rightIndexLabel
        }
        return returnValue
    }
}
