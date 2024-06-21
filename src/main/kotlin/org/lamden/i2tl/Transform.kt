package org.lamden.i2tl

import org.lamden.intermediate.*
import org.lamden.intermediate.Function
import org.lamden.treelang.*
import org.lamden.treemodel.Node

class Transform {
    fun transform(source: Node, rules: TransformationRules): Node {
        val merger = MergeSubtreesCommand()
        var result = Node()

        for (rule in rules.copyStatements) {
            val intermediateResult = executeRule(source, rule)
            merger.path = translateLeftAttributeChainToPath(rule.left.attributeChain)
            result = merger.execute(intermediateResult)
        }

        return result
    }

    private fun executeRule(source: Node, rule: CopyStatement): Node {
        /* Execute the function */
        val sourceAfterEvaluation = executeRightHandSide(source, rule.right)

        /* Now modify the structure of the tree to match to left-hand side */
        val modifiedSubtree = modifySubtreeStructure(sourceAfterEvaluation, rule)

        return modifiedSubtree
    }

    private fun executeRightHandSide(source: Node, rightHandSide: RightHandSide): Node {
        /* Attention: The current implementation is not recursive yet */

        /* Call the function and create a new subtree */
        val subtree = executeFunction(source, rightHandSide.function)

        return subtree

        /* TODO: Create an artificial attribute chain of the right hand side */
    }

    private fun executeFunction(source: Node, function: Function): Node {
        val subtrees = convertAllFunctionParametersToSubtrees(source, function)

        return if (subtrees.isEmpty()) {
            executeFunctionNoParameters(function, source)
        } else if (subtrees.size == 1) {
            executeFunctionOneParameter(function, subtrees.first())
        } else if (subtrees.size == 2) {
            executeFunctionTwoParameters(function, subtrees)
        } else {
            throw IllegalArgumentException("Only functions with 0, 1 or 2 parameters are supported.")
        }
    }

    private fun executeFunctionNoParameters(function: Function, source: Node): Node {
        /* Currently not implemented */
        return Node()
    }

    private fun executeFunctionOneParameter(function: Function, subtree: Node): Node {
        if (isRootFunction(function)) {
            val command = ExecuteRootFunctionCommand(translateFunctionToLambda1(function))
            return command.execute(subtree)
        } else {
            val command = ExecuteUnaryLeafFunctionCommand(translateFunctionToLambda1(function))
            return command.execute(subtree)
        }
    }

    private fun isRootFunction(function: Function): Boolean {
        return function.functionName == "size"
    }

    private fun executeFunctionTwoParameters(function: Function, subtrees: List<Node>): Node {
        val command = ExecuteBinaryLeafFunctionCommand(subtrees[1], translateFunctionToLambda2(function))
        return command.execute(subtrees[0])
    }

    private fun convertAllFunctionParametersToSubtrees(source: Node, function: Function): List<Node> {
        return function.parameters.map { convertFunctionParameterToSubtree(source, it) }
    }

    private fun convertFunctionParameterToSubtree(source: Node, parameter: FunctionParameter): Node {
        return if (parameter.type == FunctionParameterType.LITERAL_VALUE) {
            convertLiteralToArtificialTree(parameter)
        } else {
            copyFromSource(source, parameter)
        }
    }

    private fun convertLiteralToArtificialTree(parameter: FunctionParameter): Node {
        val returnValue = Node()
        val literal = parameter.literalValue

        if (literal is Int) {
            //returnValue.edge("hidden").value = literal
            returnValue.value = literal
        } else if (literal is String) {
            val literalString = literal as String
            if (literalString.startsWith("[")) {
                val cleanedLiteral = literalString.removeSurrounding("[", "]")
                val arrayOfNumbers = cleanedLiteral.split(",").map { it.trim().toInt() }
                arrayOfNumbers.forEachIndexed { index, element ->
                    returnValue.edges("hidden")[index].edge("hidden").value = element
                }
            } else {
                returnValue.edge("hidden").value = literal
            }
        }

        return returnValue
    }

    private fun translateFunctionToLambda1(function: Function): (Node) -> Node {
        return when (function.functionName) {
            "uppercase" -> { node -> Node().also { it.value = node.value.toString().uppercase() } }
            "size" -> { node -> Node().also { it.value = node.allEdges().size } }
            else -> { node -> Node().also { it.value = node.value } }
        }
    }

    private fun translateFunctionToLambda2(function: Function): (Node, Node) -> Node {
        return when (function.functionName) {
            "add" -> { node1, node2 -> Node().also { it.value = node1.value as Int + node2.value as Int } }
            "concat" -> { node1, node2 -> Node().also { it.value = node1.value as String + node2.value as String } }
            else -> { node1, _ -> Node().also { it.value = node1.value } }
        }
    }

    private fun copyFromSource(source: Node, parameter: FunctionParameter): Node {
        val chain = parameter.attributeChain
        val path = translateAttributeChainToPath(chain)
        val command = CopySubtreeCommand(path)
        return command.execute(source)
    }

    private fun translateAttributeChainToPath(chain: MutableList<RightHandAttribute>): Path {
        val returnValue = Path()
        returnValue.pattern = chain.map { translateAttributeToEdgePattern(it) }.toMutableList()
        return returnValue
    }

    private fun translateAttributeToEdgePattern(attr: RightHandAttribute): EdgePattern {
        val returnValue = EdgePattern()
        returnValue.varNamePattern = attr.attributeName
        returnValue.isEdgeCollection = attr.isArray

        if (attr.sourceArrayFilterType == ArrayFilterType.EXPRESSION) {
            returnValue.filter = translateFilterExpression(attr.sourceArrayFilterExpression)
        }

        return returnValue
    }

    private fun translateFilterExpression(filterExpression: FilterExpression): (Node) -> Boolean {
        return when (filterExpression.filterFunction) {
            "firstNameIsPeter" -> { node -> node.edge("firstname").value == "Peter" }
            else -> { node -> true }
        }
    }

    private fun modifySubtreeStructure(subtree: Node, rule: CopyStatement): Node {
        val left = rule.left.attributeChain
        val right = createListOfRightHandAttributesFromSubtree(subtree)

        val pathToRename = createPathToRename(left, right)
        val renameSubtreeCommand = RenameSubtreeCommand(pathToRename)
        return renameSubtreeCommand.execute(subtree)
    }

    private fun createListOfRightHandAttributesFromSubtree(subtree: Node): List<RightHandAttribute> {
        val returnValue = mutableListOf<RightHandAttribute>()
        createListOfLeftHandAttributesFromSubtreeIter(subtree, returnValue)
        return returnValue
    }

    private fun createListOfLeftHandAttributesFromSubtreeIter(subtree: Node, result: MutableList<RightHandAttribute>) {
        if (subtree.allEdges().isNotEmpty()) {
            val edgeName = subtree.allEdges().first()
            if( subtree.hasSimpleEdge( edgeName )) {
                result.add(RightHandAttribute(edgeName))
                createListOfLeftHandAttributesFromSubtreeIter(subtree.edge(edgeName), result)
            } else if ( subtree.hasCollectionEdge(edgeName )){
                result.add(RightHandAttribute(edgeName, true))
                createListOfLeftHandAttributesFromSubtreeIter(subtree.edges(edgeName)[0], result)
            }
        }
    }

    private fun createPathToRename(left: List<LeftHandAttribute>, right: List<RightHandAttribute>): Path {
        val returnValue = Path()

        var leftIndex = left.size - 1
        var rightIndex = right.size - 1

        while (leftIndex >= 0 && rightIndex >= 0) {
            val leftAttr = left[leftIndex]
            val rightAttr = right[rightIndex]

            if (leftAttr.isArray == rightAttr.isArray) {
                returnValue.pattern.add(0, translateLeftAttributeToEdgePattern(leftAttr))
                leftIndex--
                rightIndex--
            } else if (leftAttr.isArray) {
                val newPathElement = translateAttributeToEdgePattern(rightAttr)
                newPathElement.edgeOperation = EdgeOperation.REMOVE_FROM_PATH
                returnValue.pattern.add(0, newPathElement)
                rightIndex--
            } else {
                val newPathElement = translateLeftAttributeToEdgePattern(leftAttr)
                newPathElement.edgeOperation = EdgeOperation.ADD_TO_PATH
                returnValue.pattern.add(0, newPathElement)
                leftIndex--
            }
        }

        while (leftIndex >= 0) {
            val newPathElement = translateLeftAttributeToEdgePattern(left[leftIndex])
            newPathElement.edgeOperation = EdgeOperation.ADD_TO_PATH
            returnValue.pattern.add(0, newPathElement)
            leftIndex--
        }

        while (rightIndex >= 0) {
            val newPathElement = translateAttributeToEdgePattern(right[rightIndex])
            newPathElement.edgeOperation = EdgeOperation.REMOVE_FROM_PATH
            returnValue.pattern.add(0, newPathElement)
            rightIndex--
        }

        return returnValue
    }

    private fun translateLeftAttributeChainToPath(chain: MutableList<LeftHandAttribute>): Path {
        val returnValue = Path()
        returnValue.pattern = chain.map { translateLeftAttributeToEdgePattern(it) }.toMutableList()
        return returnValue
    }

    private fun translateLeftAttributeToEdgePattern(attr: LeftHandAttribute): EdgePattern {
        val returnValue = EdgePattern()
        returnValue.varNamePattern = attr.attributeName
        returnValue.isEdgeCollection = attr.isArray
        returnValue.arrayOperation =
            if (attr.targetArrayType == TargetArrayType.ADD_ELEMENTS) ArrayOperation.ADD else ArrayOperation.OVERWRITE
        return returnValue
    }
}