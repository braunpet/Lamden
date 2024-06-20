package org.lamden.treelang

import org.lamden.treemodel.Node

class EdgePattern( var varNamePattern : String = "" ) {
    var isEdgeCollection = false
    var numberOfCollectionElements = 1
    var filter : (Node) -> Boolean = {true}
    var edgeOperation : EdgeOperation = EdgeOperation.NONE
}