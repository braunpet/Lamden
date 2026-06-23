package org.blackburn.lamden.dsl.ast

sealed class AstStep {
    data class Edge(val name: String) : AstStep()
    data class Collection(val name: String, val filter: AstFilterExpr?) : AstStep()
}

sealed class AstFilterExpr {
    /** Wertvergleich: `[?field == "x"]` */
    data class Compare(val field: String, val op: String, val value: Any) : AstFilterExpr()
    /** Existenzprüfung: `[?field]` (hat Edge) oder `[?!field]` (hat Edge nicht) */
    data class Exists(val field: String, val negated: Boolean) : AstFilterExpr()
}

sealed class AstExpr {
    data class Literal(val value: Any) : AstExpr()
    data class Path(val steps: List<AstStep>) : AstExpr()
    data class FuncCall(val name: String, val args: List<AstExpr>) : AstExpr()
    data class Concat(val left: AstExpr, val right: AstExpr) : AstExpr()
    data class Join(val left: AstExpr, val right: AstExpr, val key: String?) : AstExpr()
}

/** Ein Statement ist entweder eine Flat-Zuweisung oder ein Block mit explizitem Collection-Scope. */
sealed class AstStatement {
    data class Assignment(
        val target: List<AstStep>,
        val source: AstExpr
    ) : AstStatement()

    data class CollectionBlock(
        val target: AstStep.Collection,
        val source: AstStep.Collection,
        val body:   List<AstStatement>
    ) : AstStatement()
}
