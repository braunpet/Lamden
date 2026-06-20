package org.blackburn.lamden.optics

import org.blackburn.lamden.treemodel.AbstractNode
import org.blackburn.lamden.treemodel.Node
import org.blackburn.lamden.treemodel.NodeCollection

class Lens private constructor(private val steps: List<Step>) {

    private sealed class Step {
        abstract val name: String
        data class EdgeStep(override val name: String) : Step()
        data class CollectionStep(override val name: String) : Step()
    }

    fun edge(name: String): Lens = Lens(steps + Step.EdgeStep(name))
    fun edges(name: String): Lens = Lens(steps + Step.CollectionStep(name))

    fun get(root: Node): AbstractNode? = projectStep(root, steps)

    // Navigiert von node durch remaining und gibt den projizierten Teilbaum zurück.
    private fun projectStep(node: Node, remaining: List<Step>): AbstractNode? {
        if (remaining.isEmpty()) return node.deepCopy()
        return when (val step = remaining.first()) {
            is Step.EdgeStep ->
                (node.findChild(step.name) as? Node)?.let { projectStep(it, remaining.drop(1)) }
            is Step.CollectionStep ->
                (node.findChild(step.name) as? NodeCollection)?.let { projectCollection(it, remaining.drop(1)) }
        }
    }

    // Erstellt eine Shell für node und hängt das Ergebnis von projectStep als einziges Kind an.
    private fun projectNode(node: Node, remaining: List<Step>): Node {
        if (remaining.isEmpty()) return node.deepCopy()
        val shell = Node().also { it.id = node.id; it.name = node.name }
        projectStep(node, remaining)?.let { shell.addChild(it) }
        return shell
    }

    // Projiziert jedes Element der Collection durch remaining — projectNode(e, []) == e.deepCopy().
    private fun projectCollection(collection: NodeCollection, remaining: List<Step>): NodeCollection {
        val shell = NodeCollection().also { it.id = collection.id; it.name = collection.name }
        collection.toList().forEach { shell.addNode(projectNode(it, remaining)) }
        return shell
    }

    companion object {
        fun edge(name: String): Lens = Lens(listOf(Step.EdgeStep(name)))
        fun edges(name: String): Lens = Lens(listOf(Step.CollectionStep(name)))
        fun identity(): Lens = Lens(emptyList())
    }
}
