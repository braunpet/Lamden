package org.blackburn.lamden.intermediate

enum class ComparisonOperator( val op : String ) {
    EQUAL("=="), NOT_EQUAL("!="), GREATER(">"), GREATER_OR_EQUAL(">="), LESS("<"), LESS_OR_EQUAL("<=");

    companion object {
        private val map = entries.associateBy(ComparisonOperator::op)

        fun fromValue(value: String): ComparisonOperator? {
            return map[value]
        }
    }
}