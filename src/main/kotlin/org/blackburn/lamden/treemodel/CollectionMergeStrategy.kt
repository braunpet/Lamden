package org.blackburn.lamden.treemodel

sealed class CollectionMergeStrategy {
    data object Auto    : CollectionMergeStrategy()  // ID wenn vorhanden, sonst Index
    data object ById    : CollectionMergeStrategy()  // immer ID (Fehler wenn keine vorhanden)
    data object ByIndex : CollectionMergeStrategy()  // immer Index
    data object Concat  : CollectionMergeStrategy()  // alle Elemente hintereinanderhängen
    data class  ByKey(val key: (Node) -> Any?) : CollectionMergeStrategy()
}
