package org.lamden.treelang

class EdgePattern( var varNamePattern : String = "" ) {
    var valuePattern : String = ""
    var isEdgeCollection = false
    var numberOfCollectionElements = 1
    var collectionFilterExpression : String = ""
    var edgeOperation = EdgeOperation.NONE

    constructor( varNamePattern : String, edgeOperation : EdgeOperation ) : this(varNamePattern) {
        this.edgeOperation = edgeOperation
    }
}