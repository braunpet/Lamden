package org.blackburn.lamden.transform

import org.blackburn.lamden.treemodel.Node

sealed class RuleSource {

    /** Ein einzelner Quellpfad, optional mit sequenzieller Wert-Pipeline und Node-Transform. */
    class Single(
        val path: PathExpr,
        transforms: List<(Any?) -> Any?> = emptyList(),
        var nodeTransform: ((Node) -> Node)? = null
    ) : RuleSource() {
        val transforms: MutableList<(Any?) -> Any?> = transforms.toMutableList()
    }

    /** Mehrere unabhängige Quellpfade, deren Werte als Liste an eine Funktion übergeben werden. */
    class Multi(
        val paths: List<PathExpr>,
        val fn: (List<Any?>) -> Any?
    ) : RuleSource()

    /**
     * Zwei verschachtelte Collections (`outer flatMap inner`), deren Elemente zu einer
     * einzigen flachen Ziel-Collection werden. [inner] wird für jedes Element von [outer]
     * neu — relativ zu diesem Element — aufgelöst; siehe [TransformEngine] für die Auswertung.
     */
    class FlatMap(
        val outer: PathExpr.CollectionStep,
        val outerAlias: String?,
        val inner: PathExpr.CollectionStep,
        val innerAlias: String?
    ) : RuleSource()
}
