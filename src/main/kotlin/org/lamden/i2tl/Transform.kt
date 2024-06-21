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
        var subtree = Node()

        if( rule.right.isLiteral() ) {
            subtree = convertLiteralToArtificialTree(rule.right)
        } else {
            subtree = copyFromSource(source, rule.right.function.parameters.first().attributeChain)
        }

        /* Execute the function*/
        val treeAfterFunctionCall = executeFunctionOnSourceTrees(subtree, rule.right.function)

        /* Now modify the structure of the tree to match to left-hand side */
        val modifiedSubtree = modifySubtreeStructure(treeAfterFunctionCall, rule)

        return modifiedSubtree
    }

    private fun convertLiteralToArtificialTree( rule : RightHandSide) : Node {
        var returnValue = Node()
        val literal = rule.function.parameters.first().literalValue

        if( literal is Int ) {
            returnValue.edge("zz").value = literal
            rule.function.parameters.first().attributeChain.add(RightHandAttribute("zz"))
        } else if( literal is String ) {
            val literalString = literal as String
            if (literalString.startsWith("[")) {
                val cleanedLiteral = literalString.removeSurrounding("[", "]")
                val arrayOfNumbers = cleanedLiteral.split(",").map { it.trim().toInt() }
                arrayOfNumbers.forEachIndexed { index, element -> returnValue.edges("zz")[index].edge("zz").value = element }
                rule.function.parameters.first().attributeChain.add(RightHandAttribute("zz",true))
                rule.function.parameters.first().attributeChain.add(RightHandAttribute("zz",false))
            } else {
                returnValue.edge("zz").value = literal
                rule.function.parameters.first().attributeChain.add(RightHandAttribute("zz"))
            }
        }

        return returnValue
    }

    private fun executeFunctionOnSourceTrees(source: Node, function: Function): Node {
        val command = ExecuteUnaryLeafFunctionCommand(translateFunctionToLambda(function))
        return command.execute(source)
    }

    private fun translateFunctionToLambda(function: Function): (Node) -> Node {
        return when (function.functionName) {
            "uppercase" -> { node -> Node().also { it.value = node.value.toString().uppercase() } }
            else -> { node -> Node().also { it.value = node.value } }
        }
    }

    private fun copyFromSource(source: Node, chain: MutableList<RightHandAttribute>): Node {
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
        /* Attention: this is a dummy implementation, it must be done on the result of the function call */
        val right = rule.right.function.parameters.first().attributeChain

        val pathToRename = createPathToRename(left, right)
        val renameSubtreeCommand = RenameSubtreeCommand(pathToRename)
        return renameSubtreeCommand.execute(subtree)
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
            } else if (leftAttr.isArray ) {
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

        while( leftIndex >= 0 ){
            val newPathElement = translateLeftAttributeToEdgePattern(left[leftIndex])
            newPathElement.edgeOperation = EdgeOperation.ADD_TO_PATH
            returnValue.pattern.add(0, newPathElement)
            leftIndex--
        }

        while( rightIndex >= 0 ){
            val newPathElement = translateAttributeToEdgePattern(right[rightIndex])
            newPathElement.edgeOperation = EdgeOperation.REMOVE_FROM_PATH
            returnValue.pattern.add(0, newPathElement)
            rightIndex--
        }

        return returnValue
    }

    private fun createPathToRenameWithPath(left: List<LeftHandAttribute>, right: List<RightHandAttribute>, path: Path) {
        if (left.size == right.size) {
            path.pattern.addAll(left.map { translateLeftAttributeToEdgePattern(it) })
        } else if (left.size < right.size) {
            path.pattern.add(translateAttributeToEdgePattern(right.first()))
            createPathToRenameWithPath(left, right.drop(1), path)
        } else {
            createPathToRenameWithPath(left.drop(1), right, path)
        }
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

    private fun addOrDeleteEdges(
        subtree: Node,
        left: MutableList<LeftHandAttribute>,
        right: MutableList<RightHandAttribute>
    ): Node {
        if (left.size == right.size) {
            return subtree
        } else if (left.size < right.size) {
            val nextSubtree = DeleteFirstNodeCommand().execute(subtree)
            return addOrDeleteEdges(nextSubtree, left, right.drop(1).toMutableList())
        } else {
            val nextSubtree = addOrDeleteEdges(subtree, left.drop(1).toMutableList(), right)
            return Node().also { it.addEdge(left.first().attributeName, nextSubtree) }
        }
    }
}