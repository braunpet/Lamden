package org.blackburn.lamden.dsl.ast

sealed class AstStep {
    data class Edge(val name: String) : AstStep()
    data class Collection(val name: String, val filter: AstFilterExpr?) : AstStep()
}

data class AstFilterExpr(val field: String, val op: String, val value: Any)

sealed class AstExpr {
    data class Literal(val value: Any) : AstExpr()
    data class Path(val steps: List<AstStep>) : AstExpr()
    data class FuncCall(val name: String, val args: List<AstExpr>) : AstExpr()
    data class Concat(val left: AstExpr, val right: AstExpr) : AstExpr()
    data class Join(val left: AstExpr, val right: AstExpr, val key: String?) : AstExpr()
}

data class AstAssignment(val target: List<AstStep>, val source: AstExpr)
