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
    // Externe DSL
    // -------------------------------------------------------------------------

    private fun buildLam(packageName: String) = """
        .packageName     = "$packageName"
        .declarations[*] from .enumerations[*] {
            .name       = .name
            .kind       = "ENUM_CLASS"
            .visibility = "PUBLIC"
            .entries[*] from .literals[*] {
                .name = .name
            }
        }
        .declarations[*] from .valueObjects[*] {
            .name       = .name
            .kind       = "DATA_CLASS"
            .visibility = "PUBLIC"
            .constructorParams[*] from .attributes[*] {
                .name          = .name
                .mutability    = toMutability(.mutable)
                .type.name     = .type.typeName
                .type.nullable = .type.nullable
                .annotations[*] from .constraints[?kind=="PATTERN"] {
                    .name      = "Pattern"
                    .arguments = patternArgs(.value, .message)
                }
            }
        }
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
                .constraints[*] from .constraints[?kind=="MIN"] {
                    .kind    = .kind
                    .value   = .value
                    .message = .message
                }
                .constraints[*] from .constraints[?kind=="MAX"] {
                    .kind    = .kind
                    .value   = .value
                    .message = .message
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
                .constraints[*] from .constraints[?kind=="MIN"] {
                    .kind    = .kind
                    .value   = .value
                    .message = .message
                }
                .constraints[*] from .constraints[?kind=="MAX"] {
                    .kind    = .kind
                    .value   = .value
                    .message = .message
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

    fun transform(domain: Node, packageName: String): Node =
        domain.transformFrom(buildLam(packageName), registry())
}
