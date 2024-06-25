package org.lamden.intermediate

enum class ComparisonOperator( val op : String ) {
    EQUAL("=="), NOT_EQUAL("!="), GREATER(">"), GREATER_THAN(">="), LESS("<"), LESS_THAN("<=");

    companion object {
        private val map = entries.associateBy(ComparisonOperator::op)

        fun fromValue(value: String): ComparisonOperator? {
            return map[value]
        }
    }
}