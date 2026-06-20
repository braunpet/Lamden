package org.blackburn.lamden.treemodel

fun AbstractNode?.printTree() {
    if (this == null) { println("(kein Ergebnis)"); return }
    printItem(this, this.name ?: "(root)", "", isLast = true, isRoot = true)
}

private fun printItem(
    node: AbstractNode,
    label: String,
    prefix: String,
    isLast: Boolean,
    isRoot: Boolean = false
) {
    if (isRoot) {
        println(label)
    } else {
        println("$prefix${if (isLast) "└── " else "├── "}$label")
    }

    val childPrefix = if (isRoot) "" else prefix + if (isLast) "    " else "│   "

    when (node) {
        is Node -> node.allEdges().forEachIndexed { i, name ->
            val child = node.findChild(name)!!
            val childLabel = when {
                child is Node && child.isLeaf() -> "$name = ${child.value}"
                child is NodeCollection        -> "$name [${child.size()}]"
                else                           -> name
            }
            printItem(child, childLabel, childPrefix, i == node.allEdges().lastIndex)
        }
        is NodeCollection -> node.toList().forEachIndexed { i, element ->
            val elementLabel = element.name ?: "[$i]"
            printItem(element, elementLabel, childPrefix, i == node.toList().lastIndex)
        }
    }
}
