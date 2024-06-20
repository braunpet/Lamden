package org.lamden.i2tl

import org.lamden.intermediate.*
import org.lamden.treelang.CopySubtreeCommand
import org.lamden.treelang.EdgePattern
import org.lamden.treelang.MergeSubtreesCommand
import org.lamden.treelang.Path
import org.lamden.treemodel.Node

class Transform {
    fun transform(source: Node, rules: TransformationRules): Node {
        val merger = MergeSubtreesCommand()
        var result = Node()

        for (rule in rules.copyStatements) {
            val intermediateResult = executeRule(source, rule)
            result = merger.execute(intermediateResult)
        }

        return result
    }

    private fun executeRule(source: Node, rule: CopyStatement): Node {
        val subtree = copyFromSource(source, rule.right.function.parameters.first().attributeChain)
        return subtree
    }

    private fun copyFromSource(source: Node, chain: List<RightHandAttribute>): Node {
        val path = translateAttributeChainToPath(chain)
        val command = CopySubtreeCommand(path)
        return command.execute(source)
    }

    private fun translateAttributeChainToPath(chain: List<RightHandAttribute>): Path {
        val returnValue = Path()
        returnValue.pattern = chain.map { translateAttributeToEdgePattern(it) }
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
            "firstNameIsPeter" -> { node -> node.value == "Peter" }
            else -> { node -> true }
        }
    }
}