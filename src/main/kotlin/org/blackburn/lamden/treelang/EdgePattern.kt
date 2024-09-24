package org.blackburn.lamden.treelang

import org.blackburn.lamden.treemodel.Node

class EdgePattern( var varNamePattern : String = "" ) {
    var isEdgeCollection = false
    var numberOfCollectionElements = 1
    var filter : (Node) -> Boolean = {true}
    var arrayOperation : ArrayOperation = ArrayOperation.NONE
    var edgeOperation : EdgeOperation = EdgeOperation.NONE
    var startAtIndex = 0
    var startAtLabel = ""
    var saveLastIndexAsLabel = ""

}
