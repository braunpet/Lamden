package org.blackburn.lamden.treemodel

import java.util.UUID

abstract class AbstractNode {
    var id: String? = UUID.randomUUID().toString()
    var name: String? = null
    var parentNode: AbstractNode? = null
    abstract fun deepCopy(): AbstractNode
}
