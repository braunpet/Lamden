package org.lamden.transformation

import org.lamden.intermediate.*
import org.lamden.intermediate.Function
import org.lamden.treemodel.AbstractNode
import org.lamden.treemodel.Node
import org.lamden.treemodel.NodeCollection

class Transformer {
    fun transform(src: Node, tgt: Node, rules: TransformationRules) {
        rules.copyStatements.forEach { copyStatement -> transform(src, tgt, copyStatement) }
    }

    private fun transform(src: Node, tgt: Node, copyStatement: CopyStatement) {
        transform(src, tgt, copyStatement.left, copyStatement.right)
    }

    private fun transform(src: Node, tgt: Node, leftHandSide: LeftHandSide, rightHandSide: RightHandSide) {
        val leftAttributeChain = leftHandSide.attributeChain

        if (rightHandSide.isLiteral()) {
            assignLiteralValue(tgt, leftAttributeChain, rightHandSide.function)
        } else {
            val rightAttributeChain = rightHandSide.function.parameters.first().attributeChain
            transform(src, tgt, leftAttributeChain, rightAttributeChain, rightHandSide.function)
        }
    }

    private fun assignLiteralValue(tgt: Node, leftAttributeChain: MutableList<LeftHandAttribute>, function: Function) {
        if (leftAttributeChain.size == 0) {
            val tmpNode = Node().also { it.value = function.parameters.first().literalValue }
            val literalValue = applyFunction(function, tmpNode)
            tgt.value = literalValue
        } else {
            val nextLeftAttribute = leftAttributeChain.first()
            if (nextLeftAttribute.isArray) {
                val nextTarget = tgt.edges(nextLeftAttribute.attributeName)
                assert(nextLeftAttribute.targetArrayType == TargetArrayType.OVERWRITE_ELEMENTS)
                for (i in 0 until nextTarget.size()) {
                    val nodeInCollection = nextTarget[i]
                    assignLiteralValue(nodeInCollection, leftAttributeChain.drop(1).toMutableList(), function)
                }
            } else {
                val nextLeftAttributeName = leftAttributeChain.first().attributeName
                val nextTarget = tgt.edge(nextLeftAttributeName)
                assignLiteralValue(nextTarget, leftAttributeChain.drop(1).toMutableList(), function)
            }
        }
    }

    private fun transform(
        src: Node, tgt: Node,
        leftAttributeChain: MutableList<LeftHandAttribute>,
        rightAttributeChain: MutableList<RightHandAttribute>,
        function: Function
    ) {
        /*
         * If both attribute chains are empty, we have reached the end of the transformation rule.
         * We can now assign the value of the source node to the target node.
         */
        if (leftAttributeChain.size == 0 && rightAttributeChain.size == 0) {
            tgt.value = applyFunction(function, src)
        } else if (leftAttributeChain.size == 0 && rightAttributeChain.size == 1 && rightAttributeChain.first().isArray) {
            val nextRightAttributeName = rightAttributeChain.first().attributeName
            val nodeCollection = src.edges(nextRightAttributeName)
            tgt.value = applyFunction(function, nodeCollection)
        }
        /*
         * If the left attribute chain is empty, we have reached the end of the left hand side.
         * We step forward on the right hand side.
         */
        else if (leftAttributeChain.size == 0) {
            val nextRightAttributeName = rightAttributeChain.first().attributeName
            val nextSrc = src.edge(nextRightAttributeName)

            transform(nextSrc, tgt, leftAttributeChain, rightAttributeChain.drop(1).toMutableList(), function)
            /*
             * If the right attribute chain is empty, we have reached the end of the right hand side.
             * We step forward on the left hand side.
             */
        } else if (rightAttributeChain.size == 0) {
            val nextLeftAttributeName = leftAttributeChain.first().attributeName
            val nextTarget = tgt.edge(nextLeftAttributeName)

            transform(src, nextTarget, leftAttributeChain.drop(1).toMutableList(), rightAttributeChain, function)
        }
        /*
         * If both attribute chains are not empty, we step forward on both sides.
         */
        else {
            val nextRightAttributeName = rightAttributeChain.first().attributeName

            /*
             * If the source node has a simple edge with the next right attribute name
             */
            if (src.hasSimpleEdge(nextRightAttributeName)) {
                val nextLeftAttributeName = leftAttributeChain.first().attributeName
                val nextSrc = src.edge(nextRightAttributeName)
                val nextTgt = tgt.edge(nextLeftAttributeName)

                transform(
                    nextSrc,
                    nextTgt,
                    leftAttributeChain.drop(1).toMutableList(),
                    rightAttributeChain.drop(1).toMutableList(),
                    function
                )
            }
            /*
             * If the source node has a collection edge with the next right attribute name
             */
            else if (src.hasCollectionEdge(nextRightAttributeName)) {
                val nextLeftAttribute = leftAttributeChain.first()

                if (nextLeftAttribute.isArray) {
                    val nextSrc = src.edges(nextRightAttributeName)
                    val nextTgt = tgt.edges(nextLeftAttribute.attributeName)

                    var tgtIdx =
                        if (nextLeftAttribute.targetArrayType == TargetArrayType.OVERWRITE_ELEMENTS) 0 else nextTgt.size()

                    for (i in 0 until nextSrc.size()) {
                        if (isFilterExpressionTrue(rightAttributeChain.first(), nextSrc[i])) {
                            transform(
                                nextSrc[i],
                                nextTgt[tgtIdx++],
                                leftAttributeChain.drop(1).toMutableList(),
                                rightAttributeChain.drop(1).toMutableList(),
                                function
                            )
                        }
                    }
                } else {
                    val nextTarget = tgt.edge(nextLeftAttribute.attributeName)
                    transform(
                        src,
                        nextTarget,
                        leftAttributeChain.drop(1).toMutableList(),
                        rightAttributeChain,
                        function
                    )
                }
            }
        }
    }

    private fun isFilterExpressionTrue(rightAttribute: RightHandAttribute, srcNode: Node): Boolean {
        return when (rightAttribute.sourceArrayFilterType) {
            ArrayFilterType.FILTER_ALL -> true
            ArrayFilterType.EXPRESSION -> applyFilterFunction(
                rightAttribute.sourceArrayFilterExpression.filterFunction,
                srcNode
            )

            else -> false
        }
    }

    private fun applyFunction(function: Function, node: AbstractNode?): Any? {
        return when (function.functionName) {
            "uppercase" -> (node as Node).value.toString().uppercase()
            "size" -> (node as NodeCollection).nodes.size
            else -> (node as Node).value
        }
    }

    private fun applyFilterFunction(functionName: String, node: Node): Boolean {
        return when (functionName) {
            "firstnameIsPeter" -> (node.edge("firstname").value as String) == "Peter"
            else -> false
        }
    }
}