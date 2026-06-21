package org.blackburn.lamden.transform

import org.blackburn.lamden.treemodel.Node

class TransformRule(
    val target: PathExpr,
    val source: PathExpr,
    val valueTransforms: MutableList<(Any?) -> Any?> = mutableListOf(),
    var nodeTransform: ((Node) -> Node)? = null,
    val subRules: MutableList<TransformRule> = mutableListOf()
)
