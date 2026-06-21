package org.blackburn.lamden.transform

import org.blackburn.lamden.treemodel.CollectionMergeStrategy
import org.blackburn.lamden.treemodel.Node

sealed class PathExpr {

    operator fun div(next: PathExpr): PathExpr {
        val left  = if (this is Chain) steps else listOf(this)
        val right = if (next  is Chain) next.steps else listOf(next)
        return Chain(left + right)
    }

    class EdgeStep(val name: String) : PathExpr()

    class CollectionStep(
        val name: String,
        val filter: ((Node) -> Boolean)? = null
    ) : PathExpr() {
        infix fun where(pred: (Node) -> Boolean): CollectionStep = CollectionStep(name, pred)
        operator fun plus(other: CollectionStep): CombinedStep = CombinedStep(listOf(this, other))
    }

    class CombinedStep(
        val parts: List<CollectionStep>,
        val strategy: CollectionMergeStrategy = CollectionMergeStrategy.Concat
    ) : PathExpr() {
        operator fun plus(other: CollectionStep): CombinedStep = CombinedStep(parts + other, strategy)
        infix fun using(s: CollectionMergeStrategy): CombinedStep = CombinedStep(parts, s)
    }

    class Chain(val steps: List<PathExpr>) : PathExpr()

    class Literal(val value: Any) : PathExpr()
}
