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
}

/** Ein Statement ist entweder eine Flat-Zuweisung oder ein Block mit explizitem Collection-Scope. */
sealed class AstStatement {
    data class Assignment(
        val target: List<AstStep>,
        val source: AstExpr
    ) : AstStatement()

    data class CollectionBlock(
        val target: AstStep.Collection,
        val source: AstExpr,         // Single path, Join, or Concat
        val alias:  String?,         // optionaler `as alias`-Name, bindet das aktuelle Source-Element
        val body:   List<AstStatement>
    ) : AstStatement()
}
