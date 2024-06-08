package org.lamden.transformation

import de.fhws.applab.blackburn.lamden.intermediate.*
import org.lamden.treemodel.Node

class Transformer {
    fun transform(src: Node, tgt: Node, rules: TransformationRules) {
        rules.copyStatements.forEach { copyStatement -> transform(src, tgt, copyStatement) }
    }

    private fun transform(src: Node, tgt: Node, copyStatement: CopyStatement) {
        transform(src, tgt, copyStatement.left, copyStatement.right)
    }

    private fun transform(src: Node, tgt: Node, leftHandSide: LeftHandSide, rightHandSide: RightHandSide) {
        val leftAttributeChain = leftHandSide.attributeChain
        val rightAttributeChain = rightHandSide.function.parameters.first().attributeChain
        transform(src, tgt, leftAttributeChain, rightAttributeChain)
    }

    private fun transform(
        src: Node, tgt: Node,
        leftAttributeChain: MutableList<LeftHandAttribute>,
        rightAttributeChain: MutableList<RightHandAttribute>
    ) {
        if( leftAttributeChain.size == 0 && rightAttributeChain.size == 0 ) {
            tgt.value = src.value
        } else if( leftAttributeChain.size == 0 ){
            val nextRightAttributeName = rightAttributeChain.first().attributeName
            val nextSrc = src.edge(nextRightAttributeName)

            transform( nextSrc, tgt, leftAttributeChain, rightAttributeChain.drop(1).toMutableList())
        } else if( rightAttributeChain.size == 0) {
            val nextLeftAttributeName = leftAttributeChain.first().attributeName
            val nextTarget = tgt.edge(nextLeftAttributeName)

            transform(src, nextTarget, leftAttributeChain.drop(1).toMutableList(), rightAttributeChain)
        } else {
            val nextRightAttributeName = rightAttributeChain.first().attributeName
            val nextLeftAttributeName = leftAttributeChain.first().attributeName
            val nextSrc = src.edge(nextRightAttributeName)
            val nextTgt = tgt.edge(nextLeftAttributeName)

            transform(nextSrc, nextTgt, leftAttributeChain.drop(1).toMutableList(), rightAttributeChain.drop(1).toMutableList())
        }
    }
}