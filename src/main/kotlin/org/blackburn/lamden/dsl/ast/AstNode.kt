package org.blackburn.lamden.dsl.ast

sealed class AstStep {
    data class Edge(val name: String) : AstStep()
    data class Collection(val name: String, val filter: AstFilterExpr?) : AstStep()
}

/** Wurzel eines Pfadausdrucks: aktuelles Element (Default), Transformations-Root, Parent-Scope oder benannter Alias. */
sealed class AstPathRoot {
    object Current : AstPathRoot()
    object Root : AstPathRoot()
    object Parent : AstPathRoot()
    data class Alias(val name: String) : AstPathRoot()
}

sealed class AstFilterArg {
    /** Pfad gegen das aktuelle (Filter-)Element: `.status`, `.type.name` → Liste der Edge-Namen */
    data class Path(val steps: List<String>) : AstFilterArg()
    /** Pfad gegen den Transformations-Root: `root().field` */
    data class RootPath(val steps: List<String>) : AstFilterArg()
    /** Pfad gegen den Parent-Scope: `parent().field` */
    data class ParentPath(val steps: List<String>) : AstFilterArg()
    /** Pfad gegen einen benannten Außenscope: `alias.field` */
    data class AliasPath(val alias: String, val steps: List<String>) : AstFilterArg()
    /** Konstanter Skalarwert */
    data class Scalar(val value: Any) : AstFilterArg()
}

sealed class AstFilterExpr {
    /** Wertvergleich: `[?field == "x"]` */
    data class Compare(val field: String, val op: String, val value: Any) : AstFilterExpr()
    /** Existenzprüfung: `[?field]` (hat Edge) oder `[?!field]` (hat Edge nicht) */
    data class Exists(val field: String, val negated: Boolean) : AstFilterExpr()
    /** Prädikats-Funktion: `[?fn()]`, `[?fn(.path)]`, `[?fn(.path, 42)]` */
    data class Predicate(val fnName: String, val args: List<AstFilterArg>) : AstFilterExpr()
}

sealed class AstExpr {
    data class Literal(val value: Any) : AstExpr()
    /** Pfad relativ zu [root] (aktuelles Element, Transformations-Root, Parent-Scope oder Alias). */
    data class Path(val steps: List<AstStep>, val root: AstPathRoot = AstPathRoot.Current) : AstExpr()
    data class FuncCall(val name: String, val args: List<AstExpr>) : AstExpr()
    data class Concat(val left: AstExpr, val right: AstExpr) : AstExpr()
    data class Join(val left: AstExpr, val right: AstExpr, val key: String?) : AstExpr()

    /**
     * `required(expr)`: [expr] must resolve, otherwise the transformation fails with an error
     * naming the target and [expr]. Special built-in, not a registrable [FuncCall] — it needs to
     * observe whether [expr] resolved at all, not just its (possibly absent) value.
     */
    data class Required(val expr: AstExpr) : AstExpr()

    /** `optional(expr)`: makes today's null-skip semantics explicit — same behavior as a bare [expr]. */
    data class Optional(val expr: AstExpr) : AstExpr()

    /** `default(expr, fallback)`: uses [fallback] when [expr] does not resolve. */
    data class Default(val expr: AstExpr, val fallback: AstExpr) : AstExpr()
}

/**
 * Quelle eines Collection-Blocks: entweder eine einfache (ggf. konkatenierte oder gejointe)
 * Collection mit höchstens einem Alias, oder ein `flatMap` aus zwei verschachtelten Collections
 * mit je einem eigenen optionalen Alias.
 */
sealed class AstBlockSource {
    /** `.aircraft[*]`, `.a[*] + .b[*]`, `.a[*] join[key] .b[*]` — optional mit `as alias`. */
    data class Simple(val expr: AstExpr, val alias: String?) : AstBlockSource()

    /**
     * `.outer[*] as outer flatMap .inner[*] as inner`: für jedes Element von [outer] wird
     * [inner] relativ dazu ausgewertet; alle inneren Elemente aller äußeren Elemente bilden
     * zusammen eine einzige flache Ziel-Collection.
     */
    data class FlatMap(
        val outer: AstStep.Collection,
        val outerAlias: String?,
        val inner: AstStep.Collection,
        val innerAlias: String?
    ) : AstBlockSource()
}

/** Sortierrichtung eines einzelnen `sortBy`-Schlüssels; Default beim Fehlen ist [ASC]. */
enum class AstSortDirection { ASC, DESC }

/** Ein einzelner Sortierschlüssel: `<expr> [asc|desc]`. */
data class AstSortKey(val expr: AstExpr, val direction: AstSortDirection)

/** `groupBy <keyExpr> as <groupAlias>` — der Group-Alias ist in dieser ersten Version verpflichtend. */
data class AstGroupBy(val keyExpr: AstExpr, val groupAlias: String)

/**
 * Die vollständige Source-Pipeline eines Collection-Blocks: eine Basis-Source ([base] — einfach,
 * gejoint/konkateniert, oder `flatMap`), optional gefolgt von `groupBy` und/oder `sortBy`.
 * Auswertungsreihenfolge (siehe [org.blackburn.lamden.transform.TransformEngine]):
 * Filter (bereits Teil von [base]) → `groupBy` → `sortBy` → Mapping-Block.
 */
data class AstSourcePipeline(
    val base: AstBlockSource,
    val groupBy: AstGroupBy? = null,
    val sortBy: List<AstSortKey> = emptyList()
)

/** Ein Statement ist entweder eine Flat-Zuweisung oder ein Block mit explizitem Collection-Scope. */
sealed class AstStatement {
    data class Assignment(
        val target: List<AstStep>,
        val source: AstExpr
    ) : AstStatement()

    data class CollectionBlock(
        val target: AstStep.Collection,
        val source: AstSourcePipeline,
        val body:   List<AstStatement>
    ) : AstStatement()
}
