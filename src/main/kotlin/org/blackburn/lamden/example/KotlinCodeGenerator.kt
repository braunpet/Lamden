package org.blackburn.lamden.example

import org.blackburn.lamden.treemodel.Node
import org.blackburn.lamden.treemodel.NodeCollection

/**
 * Traversiert einen CodeModel-Baum und erzeugt Kotlin-Quellcode.
 *
 * CodeModel-Struktur (erwartet):
 *   root
 *     packageName         (String)
 *     declarations[*]
 *       name              (String)
 *       kind              (ENUM_CLASS | DATA_CLASS | OPEN_CLASS | ABSTRACT_CLASS)
 *       visibility        (PUBLIC | INTERNAL | PROTECTED | PRIVATE)
 *       entries[*]        → bei ENUM_CLASS
 *         name
 *       constructorParams[*]
 *         name, mutability (VAL|VAR), type.name, type.nullable, type.typeArg?
 *         defaultValue?
 *         annotations[*] → name, arguments[*] → name?, value
 *       properties[*]     → body-Properties (gleiche Struktur wie constructorParam)
 *       functions[*]
 *         name, visibility, abstract (Boolean)
 *         parameters[*]  → name, type.name, type.nullable
 *         returnType?    → name, nullable
 *       initBlocks[*]
 *         expression, message
 */
object KotlinCodeGenerator {

    fun generate(codeModel: Node): String {
        val sb = StringBuilder()

        val pkg = codeModel.edge("packageName").value as? String
        if (pkg != null) sb.appendLine("package $pkg")

        val decls = codeModel.findChild("declarations") as? NodeCollection
        decls?.toList()?.forEach { decl ->
            sb.appendLine()
            sb.append(generateDeclaration(decl))
            sb.appendLine()
        }

        return sb.toString()
    }

    // -------------------------------------------------------------------------
    // Declarations
    // -------------------------------------------------------------------------

    private fun generateDeclaration(decl: Node): String = when (decl.edge("kind").value) {
        "ENUM_CLASS" -> generateEnum(decl)
        else         -> generateClass(decl)
    }

    // ---- Enum ---------------------------------------------------------------

    private fun generateEnum(decl: Node): String {
        val sb = StringBuilder()
        val vis = visibility(decl)
        sb.appendLine("${vis}enum class ${decl.edge("name").value} {")
        val entries = (decl.findChild("entries") as? NodeCollection)?.toList() ?: emptyList()
        entries.forEachIndexed { i, e ->
            val sep = if (i < entries.lastIndex) "," else ""
            sb.appendLine("    ${e.edge("name").value}$sep")
        }
        sb.append("}")
        return sb.toString()
    }

    // ---- Class --------------------------------------------------------------

    private fun generateClass(decl: Node): String {
        val sb = StringBuilder()
        val name   = decl.edge("name").value as String
        val kind   = when (decl.edge("kind").value) {
            "DATA_CLASS"     -> "data class"
            "OPEN_CLASS"     -> "open class"
            "ABSTRACT_CLASS" -> "abstract class"
            else             -> "class"
        }
        val vis    = visibility(decl)
        val params = (decl.findChild("constructorParams") as? NodeCollection)?.toList() ?: emptyList()
        val props  = (decl.findChild("properties")        as? NodeCollection)?.toList() ?: emptyList()
        val fns    = (decl.findChild("functions")         as? NodeCollection)?.toList() ?: emptyList()
        val inits  = (decl.findChild("initBlocks")        as? NodeCollection)?.toList() ?: emptyList()

        val hasBody = props.isNotEmpty() || fns.isNotEmpty() || inits.isNotEmpty()

        sb.append("$vis$kind $name(")
        if (params.isEmpty()) {
            sb.append(")")
        } else {
            sb.appendLine()
            params.forEachIndexed { i, param ->
                // Annotations on parameter
                (param.findChild("annotations") as? NodeCollection)?.toList()?.forEach { ann ->
                    sb.appendLine("    ${formatAnnotation(ann)}")
                }
                val comma = if (i < params.lastIndex) "," else ""
                sb.appendLine("    ${formatParam(param)}$comma")
            }
            sb.append(")")
        }

        if (!hasBody) return sb.toString()

        sb.appendLine(" {")

        props.forEach { sb.appendLine("    ${formatProperty(it)}") }

        if (props.isNotEmpty() && (fns.isNotEmpty() || inits.isNotEmpty())) sb.appendLine()

        fns.forEach { sb.appendLine("    ${formatFunction(it)}") }

        if (fns.isNotEmpty() && inits.isNotEmpty()) sb.appendLine()

        if (inits.isNotEmpty()) {
            sb.appendLine("    init {")
            inits.forEach { ib ->
                val expr = ib.edge("expression").value
                val msg  = ib.tryValue("message")
                val msgStr = if (msg != null && msg.toString().isNotBlank()) " { \"$msg\" }" else ""
                sb.appendLine("        require($expr)$msgStr")
            }
            sb.appendLine("    }")
        }

        sb.append("}")
        return sb.toString()
    }

    // -------------------------------------------------------------------------
    // Formatting helpers
    // -------------------------------------------------------------------------

    private fun formatParam(param: Node): String {
        val mut     = if (param.edge("mutability").value == "VAR") "var" else "val"
        val name    = param.edge("name").value
        val type    = formatType(param.edge("type"))
        val default = param.tryValue("defaultValue")?.let { " = $it" } ?: ""
        return "$mut $name: $type$default"
    }

    private fun formatProperty(prop: Node): String {
        val mut     = if (prop.edge("mutability").value == "VAR") "var" else "val"
        val name    = prop.edge("name").value
        val type    = formatType(prop.edge("type"))
        val default = prop.tryValue("defaultValue")?.let { " = $it" } ?: ""
        return "$mut $name: $type$default"
    }

    private fun formatFunction(fn: Node): String {
        val name     = fn.edge("name").value
        val abstract = if (fn.edge("abstract").value == true) "abstract " else ""
        val params   = (fn.findChild("parameters") as? NodeCollection)?.toList()
            ?.joinToString(", ") { p -> "${p.edge("name").value}: ${formatType(p.edge("type"))}" }
            ?: ""
        val ret      = if (fn.hasEdge("returnType")) ": ${formatType(fn.edge("returnType"))}" else ""
        val body     = if (fn.edge("abstract").value == true) "" else " { TODO() }"
        return "${abstract}fun $name($params)$ret$body"
    }

    private fun formatType(typeNode: Node): String {
        val name     = typeNode.edge("name").value as String
        val nullable = typeNode.edge("nullable").value as? Boolean ?: false
        val typeArg  = typeNode.tryValue("typeArg")?.let { "<$it>" } ?: ""
        return "$name$typeArg${if (nullable) "?" else ""}"
    }

    private fun formatAnnotation(ann: Node): String {
        val name = ann.edge("name").value
        val args = (ann.findChild("arguments") as? NodeCollection)?.toList() ?: emptyList()
        if (args.isEmpty()) return "@$name"
        val argStr = args.joinToString(", ") { arg ->
            val argName = arg.tryValue("name")?.let { "$it = " } ?: ""
            "$argName${arg.edge("value").value}"
        }
        return "@$name($argStr)"
    }

    private fun visibility(decl: Node): String = when (decl.tryValue("visibility")) {
        "PUBLIC"    -> ""
        "INTERNAL"  -> "internal "
        "PROTECTED" -> "protected "
        "PRIVATE"   -> "private "
        else        -> ""
    }

    private fun Node.tryValue(name: String): Any? = if (hasEdge(name)) edge(name).value else null
}
