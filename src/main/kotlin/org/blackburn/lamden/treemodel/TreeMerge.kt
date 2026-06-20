package org.blackburn.lamden.treemodel

// strategies[0] gilt für die erste NodeCollection-Ebene, strategies[1] für die zweite, usw.
// Die letzte Strategie wird für alle weiteren Ebenen wiederholt.
// Kein Argument → Auto für alle Ebenen.
fun AbstractNode.mergeWith(
    other: AbstractNode,
    vararg strategies: CollectionMergeStrategy
): AbstractNode {
    val effective = if (strategies.isEmpty()) arrayOf(CollectionMergeStrategy.Auto) else strategies
    return merge(this, other, effective, depth = -1)
}

// depth zählt NodeCollection-Ebenen (startet bei -1, wird beim Betreten einer Collection auf 0 gesetzt).
private fun merge(
    a: AbstractNode,
    b: AbstractNode,
    strategies: Array<out CollectionMergeStrategy>,
    depth: Int
): AbstractNode {
    require(a.name == b.name) {
        "Merge nicht möglich: unterschiedliche Namen '${a.name}' vs '${b.name}'"
    }
    return when {
        a is Node && b is Node                     -> mergeNodes(a, b, strategies, depth)
        a is NodeCollection && b is NodeCollection -> mergeCollections(a, b, strategies, depth + 1)
        else -> error(
            "Merge nicht möglich: '${a.name}' ist ${a::class.simpleName}, " +
            "'${b.name}' ist ${b::class.simpleName}"
        )
    }
}

private fun mergeNodes(
    a: Node,
    b: Node,
    strategies: Array<out CollectionMergeStrategy>,
    depth: Int
): Node {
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
        result.addChild(if (bChild != null) merge(aChild, bChild, strategies, depth) else aChild.deepCopy())
    }
    for (edgeName in b.allEdges()) {
        if (!a.hasEdge(edgeName)) result.addChild(b.findChild(edgeName)!!.deepCopy())
    }
    return result
}

private fun mergeCollections(
    a: NodeCollection,
    b: NodeCollection,
    strategies: Array<out CollectionMergeStrategy>,
    depth: Int
): NodeCollection {
    val strategy = strategies[minOf(depth, strategies.size - 1)]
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
            if (allHaveIds) matchByKey(aList, bList, result, strategies, depth) { it.id }
            else            matchByIndex(aList, bList, result, strategies, depth)
        }
        is CollectionMergeStrategy.ById -> {
            require(aList.all { it.id != null } && bList.all { it.id != null }) {
                "ById-Merge nicht möglich: nicht alle Elemente in '${a.name}' haben eine ID"
            }
            matchByKey(aList, bList, result, strategies, depth) { it.id }
        }
        is CollectionMergeStrategy.ByIndex ->
            matchByIndex(aList, bList, result, strategies, depth)
        is CollectionMergeStrategy.ByKey ->
            matchByKey(aList, bList, result, strategies, depth, strategy.key)
    }
    return result
}

private fun matchByKey(
    aList: List<Node>,
    bList: List<Node>,
    result: NodeCollection,
    strategies: Array<out CollectionMergeStrategy>,
    depth: Int,
    key: (Node) -> Any?
) {
    val bByKey = bList.associateBy(key)
    val matchedKeys = mutableSetOf<Any?>()
    for (aElem in aList) {
        val k = key(aElem)
        val bElem = bByKey[k]
        if (bElem != null) {
            matchedKeys.add(k)
            result.addNode(mergeNodes(aElem, bElem, strategies, depth))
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
    strategies: Array<out CollectionMergeStrategy>,
    depth: Int
) {
    val maxSize = maxOf(aList.size, bList.size)
    for (i in 0 until maxSize) {
        val aElem = aList.getOrNull(i)
        val bElem = bList.getOrNull(i)
        result.addNode(when {
            aElem != null && bElem != null -> mergeNodes(aElem, bElem, strategies, depth)
            aElem != null                  -> aElem.deepCopy()
            else                           -> bElem!!.deepCopy()
        })
    }
}
