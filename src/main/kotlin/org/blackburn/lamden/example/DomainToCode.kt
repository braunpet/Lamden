package org.blackburn.lamden.example

import org.blackburn.lamden.dsl.FunctionRegistry
import org.blackburn.lamden.dsl.transformFrom
import org.blackburn.lamden.treemodel.Node
import org.blackburn.lamden.treemodel.NodeCollection

/**
 * Transforms a DomainModel tree (StudentDomain) into a CodeModel tree.
 */
object DomainToCode {

    // -------------------------------------------------------------------------
    // Externe DSL-Skripte
    // -------------------------------------------------------------------------

    private val ENUMS_LAM = """
        .declarations[*] from .enumerations[*] {
            .name       = .name
            .kind       = "ENUM_CLASS"
            .visibility = "PUBLIC"
            .entries[*] from .literals[*] {
                .name = .name
            }
        }
    """.trimIndent()

    private val VALUE_OBJECTS_LAM = """
        .declarations[*] from .valueObjects[*] {
            .name       = .name
            .kind       = "DATA_CLASS"
            .visibility = "PUBLIC"
            .constructorParams[*] from .attributes[*] {
                .name          = .name
                .mutability    = toMutability(.mutable)
                .type.name     = .type.typeName
                .type.nullable = .type.nullable
            }
        }
    """.trimIndent()

    private val BUSINESS_OBJECTS_LAM = """
        .declarations[*] from .businessObjects[*] {
            .name       = .name
            .kind       = "DATA_CLASS"
            .visibility = "PUBLIC"

            .constructorParams[*] from .attributes[?!defaultValue] {
                .name          = .name
                .mutability    = toMutability(.mutable)
                .type.name     = .type.typeName
                .type.nullable = .type.nullable
                .annotations[*] from .constraints[?kind=="PATTERN"] {
                    .name      = "Pattern"
                    .arguments = patternArgs(.value, .message)
                }
            }
            .constructorParams[*] from .relationships[?multiplicity=="MANY_TO_ONE"] {
                .name          = .name
                .mutability    = "VAL"
                .type.name     = .target
                .type.nullable = false
            }
            .constructorParams[*] from .attributes[?defaultValue] {
                .name          = .name
                .mutability    = toMutability(.mutable)
                .type.name     = .type.typeName
                .type.nullable = .type.nullable
                .defaultValue  = formatDefault(.type.typeName, .defaultValue)
                .annotations[*] from .constraints[?kind=="PATTERN"] {
                    .name      = "Pattern"
                    .arguments = patternArgs(.value, .message)
                }
            }

            .properties[*] from .relationships[?multiplicity=="ONE_TO_MANY"] {
                .name          = .name
                .mutability    = "VAR"
                .defaultValue  = "emptyList()"
                .type.name     = "List"
                .type.nullable = false
                .type.typeArg  = .target
            }

            .functions[*] from .operations[*] {
                .name                = .name
                .visibility          = "PUBLIC"
                .abstract            = true
                .returnType.name     = .returnType.typeName
                .returnType.nullable = .returnType.nullable
                .parameters[*] from .parameters[*] {
                    .name          = .name
                    .type.name     = .type.typeName
                    .type.nullable = .type.nullable
                }
            }
        }
    """.trimIndent()

    // -------------------------------------------------------------------------
    // FunctionRegistry
    // -------------------------------------------------------------------------

    private val knownEnums = setOf("StudentStatus", "KursBereich", "WahlStatus")

    private fun registry() = FunctionRegistry.withBuiltins().also { r ->
        r.register("toMutability") { v -> if (v == true) "VAR" else "VAL" }

        r.registerMulti("formatDefault") { args ->
            val typeName = args[0] as? String ?: return@registerMulti null
            val value    = args[1]
            when {
                value == null          -> "null"
                typeName in knownEnums -> "$typeName.$value"
                value is String        -> "\"$value\""
                else                   -> value.toString()
            }
        }

        r.registerMulti("patternArgs") { args ->
            val regex   = args[0] as? String ?: return@registerMulti null
            val message = args[1] as? String
            NodeCollection().also { col ->
                col.add().also { it.edge("value").value = "\"\"\"$regex\"\"\"" }
                if (message != null)
                    col.add().also { it.edge("name").value = "message"; it.edge("value").value = "\"$message\"" }
            }
        }
    }

    // -------------------------------------------------------------------------
    // Einstiegspunkt
    // -------------------------------------------------------------------------

    fun transform(domain: Node, packageName: String): Node {
        val reg         = registry()
        val enumPartial = domain.transformFrom(ENUMS_LAM, reg)
        val voPartial   = domain.transformFrom(VALUE_OBJECTS_LAM, reg)
        val boPartial   = domain.transformFrom(BUSINESS_OBJECTS_LAM, reg)
        enrichBusinessObjects(domain, boPartial)
        return Node().also { codeModel ->
            codeModel.edge("packageName").value = packageName
            combineDeclarations(codeModel, enumPartial, voPartial, boPartial)
        }
    }

    private fun combineDeclarations(codeModel: Node, vararg partials: Node) {
        val target = codeModel.edges("declarations")
        for (partial in partials) {
            (partial.findChild("declarations") as? NodeCollection)
                ?.toList()?.forEach { target.addNode(it.deepCopy()) }
        }
    }

    // -------------------------------------------------------------------------
    // Nachbearbeitung: Init-Blöcke (Ausdrucks-String-Konstruktion, noch kein DSL-Äquivalent)
    // -------------------------------------------------------------------------

    private fun enrichBusinessObjects(domain: Node, boPartial: Node) {
        val bos   = (domain.findChild("businessObjects") as? NodeCollection)?.toList() ?: return
        val decls = (boPartial.findChild("declarations") as? NodeCollection)?.toList() ?: return
        for ((bo, decl) in bos.zip(decls)) {
            val attrs = (bo.findChild("attributes") as? NodeCollection)?.toList() ?: emptyList()
            for (attr in attrs) buildInitBlocks(decl, attr)
        }
    }

    private fun buildInitBlocks(decl: Node, attr: Node) {
        val name       = attr.edge("name").value as String
        val typeName   = attr.edge("type").edge("typeName").value as String
        val isNullable = attr.edge("type").edge("nullable").value as? Boolean ?: false
        if (isNullable) return

        val subject = if (typeName == "String") "$name.length" else name
        (attr.findChild("constraints") as? NodeCollection)?.toList()?.forEach { c ->
            when (c.edge("kind").value) {
                "MIN" -> decl.edges("initBlocks").add().also { ib ->
                    ib.edge("expression").value = "$subject >= ${c.edge("value").value}"
                    ib.edge("message").value    = c.edge("message").value ?: ""
                }
                "MAX" -> decl.edges("initBlocks").add().also { ib ->
                    ib.edge("expression").value = "$subject <= ${c.edge("value").value}"
                    ib.edge("message").value    = c.edge("message").value ?: ""
                }
            }
        }
    }
}
