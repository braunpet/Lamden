package org.blackburn.lamden.transform

class TransformRule(
    val target: PathExpr,
    val source: RuleSource,
    val subRules: MutableList<TransformRule> = mutableListOf(),
    /** true → an eine bereits vorhandene Ziel-Collection anhängen (Block-Syntax).
     *  false → immer eine neue Collection anlegen (Flat-Assignment, Rückwärts-Kompatibilität). */
    val appendToTarget: Boolean = false
)
