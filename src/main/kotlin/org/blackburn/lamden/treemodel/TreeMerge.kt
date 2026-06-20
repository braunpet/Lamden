package org.blackburn.lamden.treemodel

fun AbstractNode.mergeWith(
    other: AbstractNode,
    strategy: CollectionMergeStrategy = CollectionMergeStrategy.Auto
): AbstractNode = merge(this, other, strategy)

private fun merge(a: AbstractNode, b: AbstractNode, strategy: CollectionMergeStrategy): AbstractNode {
    require(a.name == b.name) {
        "Merge nicht möglich: unterschiedliche Namen '${a.name}' vs '${b.name}'"
    }
    return when {
        a is Node && b is Node                     -> mergeNodes(a, b, strategy)
        a is NodeCollection && b is NodeCollection -> mergeCollections(a, b, strategy)
        else -> error(
            "Merge nicht möglich: '${a.name}' ist ${a::class.simpleName}, " +
            "'${b.name}' ist ${b::class.simpleName}"
        )
    }
}

private fun mergeNodes(a: Node, b: Node, strategy: CollectionMergeStrategy): Node {
    if (a.isLeaf() && b.isLeaf()) {
        require(a.value == b.value) {
            "Wertkonflikt bei '${a.name}': '${a.value}' vs '${b.value}'"
        }
        return a.deepCopy()
    }
    check(!a.isLeaf() && !b.isLeaf()) {
        "Merge nicht möglich: '${a.name}' ist in einem Teilbaum ein Leaf, im anderen nicht"
    }

    val result = Node().also { it.id = a.id; it.name = a.name }
    for (edgeName in a.allEdges()) {
        val aChild = a.findChild(edgeName)!!
        val bChild = b.findChild(edgeName)
        result.addChild(if (bChild != null) merge(aChild, bChild, strategy) else aChild.deepCopy())
    }
    for (edgeName in b.allEdges()) {
        if (!a.hasEdge(edgeName)) result.addChild(b.findChild(edgeName)!!.deepCopy())
    }
    return result
}

private fun mergeCollections(
    a: NodeCollection,
    b: NodeCollection,
    strategy: CollectionMergeStrategy
): NodeCollection {
    val result = NodeCollection().also { it.id = a.id; it.name = a.name }
    val aList = a.toList()
    val bList = b.toList()

    when (strategy) {
        is CollectionMergeStrategy.Concat -> {
            aList.forEach { result.addNode(it.deepCopy()) }
            bList.forEach { result.addNode(it.deepCopy()) }
        }
        is CollectionMergeStrategy.Auto -> {
            val allHaveIds = aList.isNotEmpty() && bList.isNotEmpty()
                && aList.all { it.id != null } && bList.all { it.id != null }
            if (allHaveIds) matchByKey(aList, bList, result, strategy) { it.id }
            else            matchByIndex(aList, bList, result, strategy)
        }
        is CollectionMergeStrategy.ById -> {
            require(aList.all { it.id != null } && bList.all { it.id != null }) {
                "ById-Merge nicht möglich: nicht alle Elemente in '${a.name}' haben eine ID"
            }
            matchByKey(aList, bList, result, strategy) { it.id }
        }
        is CollectionMergeStrategy.ByIndex ->
            matchByIndex(aList, bList, result, strategy)
        is CollectionMergeStrategy.ByKey ->
            matchByKey(aList, bList, result, strategy, strategy.key)
    }
    return result
}

private fun matchByKey(
    aList: List<Node>,
    bList: List<Node>,
    result: NodeCollection,
    strategy: CollectionMergeStrategy,
    key: (Node) -> Any?
) {
    val bByKey = bList.associateBy(key)
    val matchedKeys = mutableSetOf<Any?>()
    for (aElem in aList) {
        val k = key(aElem)
        val bElem = bByKey[k]
        if (bElem != null) {
            matchedKeys.add(k)
            result.addNode(mergeNodes(aElem, bElem, strategy))
        } else {
            result.addNode(aElem.deepCopy())
        }
    }
    for (bElem in bList) {
        if (key(bElem) !in matchedKeys) result.addNode(bElem.deepCopy())
    }
}

private fun matchByIndex(
    aList: List<Node>,
    bList: List<Node>,
    result: NodeCollection,
    strategy: CollectionMergeStrategy
) {
    val maxSize = maxOf(aList.size, bList.size)
    for (i in 0 until maxSize) {
        val aElem = aList.getOrNull(i)
        val bElem = bList.getOrNull(i)
        result.addNode(when {
            aElem != null && bElem != null -> mergeNodes(aElem, bElem, strategy)
            aElem != null                  -> aElem.deepCopy()
            else                           -> bElem!!.deepCopy()
        })
    }
}
