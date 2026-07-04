package org.blackburn.lamden.transform

/** Sortierrichtung eines `sortBy`-Schlüssels; Default beim Fehlen ist [ASC]. */
enum class SortDirection { ASC, DESC }

/**
 * Ein kompilierter `sortBy`-Schlüssel: [source] ist wie eine gewöhnliche Leaf-Source kompiliert
 * (Pfad, Funktion, oder `required`/`default`-umschlossen — siehe [RuleSource]), sodass dieselbe
 * Alias-/Scope-Auflösung wie bei jeder anderen Zuweisung gilt. Ausgewertet von
 * [TransformEngine]'s `resolveKeyValue`.
 */
class SortKeySpec(val source: RuleSource, val direction: SortDirection)

/**
 * Ein kompilierter `groupBy <keyExpr> as <groupAlias>`. [keySource] wird wie [SortKeySpec.source]
 * kompiliert und ausgewertet — ein fehlender Schlüssel überspringt das Element (kein Fehler),
 * außer explizit mit `required(...)`/`default(...)` umschlossen.
 */
class GroupBySpec(val keySource: RuleSource, val groupAlias: String)
