package org.blackburn.lamden.transform

class TransformRule(
    val target: PathExpr,
    val source: RuleSource,
    val subRules: MutableList<TransformRule> = mutableListOf(),
    /** true → an eine bereits vorhandene Ziel-Collection anhängen (Block-Syntax).
     *  false → immer eine neue Collection anlegen (Flat-Assignment, Rückwärts-Kompatibilität). */
    val appendToTarget: Boolean = false,
    /** Optionaler `as alias`-Name (nur für Collection-Regeln): bindet jedes Source-Element
     *  unter diesem Namen für den Blockkörper und alle verschachtelten Blöcke. */
    val alias: String? = null,
    /** Optionales `groupBy`: gruppiert den aufgelösten Elementstrom, bevor sortiert/gemappt wird. */
    val groupBy: GroupBySpec? = null,
    /** Optionales `sortBy`: sortiert den (ggf. gruppierten) Elementstrom vor dem Mapping-Block. */
    val sortBy: List<SortKeySpec> = emptyList()
)
