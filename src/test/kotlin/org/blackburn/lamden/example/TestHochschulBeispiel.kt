package org.blackburn.lamden.example

import org.blackburn.lamden.dsl.FunctionRegistry
import org.blackburn.lamden.dsl.transformFrom
import org.blackburn.lamden.treemodel.Node
import org.blackburn.lamden.treemodel.NodeCollection
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Selbstständig lauffähiges Beispiel – vollständiger Lamden-Workflow:
 *
 *   Schritt 1 – Quellmodell aufbauen  (buildDomain)
 *   Schritt 2 – In CodeModel transformieren  (transform / TRANSFORM_LAM)
 *   Schritt 3 – Kotlin-Code generieren  (KotlinTemplateGenerator)
 *
 * Domäne: Hochschule mit den Entitäten Dozent und Modul.
 *
 * Erwarteter generierter Code:
 *
 *   package de.hochschule
 *
 *   data class Dozent(
 *       val id: UUID,
 *       var name: String,
 *       var email: String
 *   ) {
 *       var hatModule: List<Modul> = emptyList()
 *   }
 *
 *   data class Modul(
 *       val id: UUID,
 *       var titel: String,
 *       val geleitetVon: Dozent,
 *       val ects: Int = 5
 *   ) {
 *       init {
 *           require(ects >= 1)
 *           require(ects <= 10)
 *       }
 *   }
 */
class TestHochschulBeispiel {

    private val domain    = buildDomain()
    private val codeModel = transform(domain, "de.hochschule")

    // =========================================================================
    // Schritt 1 – Quellmodell prüfen
    // =========================================================================

    @Test
    fun quellmodellHatZweiEntitaeten() {
        val bos = domain.findChild("businessObjects") as NodeCollection
        assertEquals(2, bos.size())
        assertEquals("Dozent", bos.toList()[0].edge("name").value)
        assertEquals("Modul",  bos.toList()[1].edge("name").value)
    }

    @Test
    fun dozentHatDreiAttributeUndEineBeziehung() {
        val dozent  = (domain.findChild("businessObjects") as NodeCollection).toList()[0]
        val attrNames = (dozent.findChild("attributes") as NodeCollection).toList()
            .map { it.edge("name").value }
        assertEquals(listOf("id", "name", "email"), attrNames)
        assertEquals(1, (dozent.findChild("relationships") as NodeCollection).size())
    }

    // =========================================================================
    // Schritt 2 – CodeModel-Struktur prüfen
    // =========================================================================

    @Test
    fun codeModelHatZweiDeclarations() {
        val decls = codeModel.findChild("declarations") as NodeCollection
        assertEquals(2, decls.size())
    }

    @Test
    fun dozentHatKonstruktorParamsUndListProperty() {
        val params     = (declaration("Dozent").findChild("constructorParams") as NodeCollection).toList()
        val paramNames = params.map { it.edge("name").value }
        assertEquals(listOf("id", "name", "email"), paramNames)
        assertEquals("VAL", params[0].edge("mutability").value)  // id ist val
        assertEquals("VAR", params[1].edge("mutability").value)  // name ist var

        val props = (declaration("Dozent").findChild("properties") as NodeCollection).toList()
        assertEquals(1, props.size)
        assertEquals("hatModule", props[0].edge("name").value)
        assertEquals("List",      props[0].edge("type").edge("name").value)
        assertEquals("Modul",     props[0].edge("type").edge("typeArg").value)
    }

    @Test
    fun modulHatGeleitetVonAlsKonstruktorParamVorEcts() {
        val params = (declaration("Modul").findChild("constructorParams") as NodeCollection).toList()
        val names  = params.map { it.edge("name").value }
        // Ohne Default vor MANY_TO_ONE-Beziehungen, dann Attribute mit Default
        assertTrue("id"          in names)
        assertTrue("titel"       in names)
        assertTrue("geleitetVon" in names)
        assertTrue("ects"        in names)
        assertTrue(names.indexOf("geleitetVon") < names.indexOf("ects"),
            "geleitetVon (kein Default) muss vor ects (mit Default) kommen")
    }

    @Test
    fun ectsHatDefaultWertFuenf() {
        val params = (declaration("Modul").findChild("constructorParams") as NodeCollection).toList()
        val ects   = params.first { it.edge("name").value == "ects" }
        assertEquals(5, ects.edge("defaultValue").value)
    }

    @Test
    fun ectsHatConstraintsAmKonstruktorParam() {
        val params = (declaration("Modul").findChild("constructorParams") as NodeCollection).toList()
        val ects   = params.first { it.edge("name").value == "ects" }
        val constraints = (ects.findChild("constraints") as NodeCollection).toList()
        assertEquals(2, constraints.size)
        assertTrue(constraints.any { it.edge("kind").value == "MIN" && it.edge("value").value == 1 })
        assertTrue(constraints.any { it.edge("kind").value == "MAX" && it.edge("value").value == 10 })
    }

    // =========================================================================
    // Schritt 3 – Kotlin-Code generieren
    // =========================================================================

    @Test
    fun generiertKotlinCodeMitPaketnamen() {
        val code = KotlinTemplateGenerator.generate(codeModel)
        assertTrue(code.startsWith("package de.hochschule"))
    }

    @Test
    fun generiertDozentKlasse() {
        val code = KotlinTemplateGenerator.generate(codeModel)
        assertTrue(code.contains("data class Dozent("))
        assertTrue(code.contains("val id: UUID"))
        assertTrue(code.contains("var name: String"))
        assertTrue(code.contains("var email: String"))
        assertTrue(code.contains("var hatModule: List<Modul> = emptyList()"))
    }

    @Test
    fun generiertModulKlasse() {
        val code = KotlinTemplateGenerator.generate(codeModel)
        assertTrue(code.contains("data class Modul("))
        assertTrue(code.contains("val geleitetVon: Dozent"))
        assertTrue(code.contains("val ects: Int = 5"))
        assertTrue(code.contains("require(ects >= 1)"))
        assertTrue(code.contains("require(ects <= 10)"))
    }

    @Test
    fun drucktGeneriertKotlinCode() {
        val code = KotlinTemplateGenerator.generate(codeModel)
        println("\n===== Hochschul-Beispiel: Generierter Kotlin-Code =====\n")
        println(code)
        println("=======================================================\n")
        assertTrue(code.isNotBlank())
    }

    @Test
    fun schreibtGeneriertKotlinCodeNachSrcGen() {
        val code = KotlinTemplateGenerator.generate(codeModel)
        val file = File("src-gen/de/hochschule/Hochschule.kt")
        file.parentFile.mkdirs()
        file.writeText(code)
        assertTrue(file.exists())
        assertTrue(file.readText().startsWith("package de.hochschule"))
    }

    // =========================================================================
    // Quellmodell – Aufbau
    // =========================================================================

    private fun buildDomain(): Node {
        val root = Node()

        // --- Dozent ---
        root.edges("businessObjects").add().also { bo ->
            bo.edge("name").value = "Dozent"
            bo.edges("attributes").add().also { a ->
                a.edge("name").value = "id"
                a.edge("mutable").value = false
                a.edge("type").also { t -> t.edge("typeName").value = "UUID"; t.edge("nullable").value = false }
            }
            bo.edges("attributes").add().also { a ->
                a.edge("name").value = "name"
                a.edge("mutable").value = true
                a.edge("type").also { t -> t.edge("typeName").value = "String"; t.edge("nullable").value = false }
            }
            bo.edges("attributes").add().also { a ->
                a.edge("name").value = "email"
                a.edge("mutable").value = true
                a.edge("type").also { t -> t.edge("typeName").value = "String"; t.edge("nullable").value = false }
            }
            // ONE_TO_MANY → wird zur Body-Property mit emptyList()-Default
            bo.edges("relationships").add().also { r ->
                r.edge("name").value = "hatModule"
                r.edge("target").value = "Modul"
                r.edge("multiplicity").value = "ONE_TO_MANY"
            }
        }

        // --- Modul ---
        root.edges("businessObjects").add().also { bo ->
            bo.edge("name").value = "Modul"
            bo.edges("attributes").add().also { a ->
                a.edge("name").value = "id"
                a.edge("mutable").value = false
                a.edge("type").also { t -> t.edge("typeName").value = "UUID"; t.edge("nullable").value = false }
            }
            bo.edges("attributes").add().also { a ->
                a.edge("name").value = "titel"
                a.edge("mutable").value = true
                a.edge("type").also { t -> t.edge("typeName").value = "String"; t.edge("nullable").value = false }
            }
            // ects hat einen Default und Constraints → Konstruktorparam mit Default + init-Block
            bo.edges("attributes").add().also { a ->
                a.edge("name").value = "ects"
                a.edge("mutable").value = false
                a.edge("defaultValue").value = 5
                a.edge("type").also { t -> t.edge("typeName").value = "Int"; t.edge("nullable").value = false }
                a.edges("constraints").add().also { c -> c.edge("kind").value = "MIN"; c.edge("value").value = 1 }
                a.edges("constraints").add().also { c -> c.edge("kind").value = "MAX"; c.edge("value").value = 10 }
            }
            // MANY_TO_ONE → wird zum Konstruktorparam ohne Default
            bo.edges("relationships").add().also { r ->
                r.edge("name").value = "geleitetVon"
                r.edge("target").value = "Dozent"
                r.edge("multiplicity").value = "MANY_TO_ONE"
            }
        }

        return root
    }

    // =========================================================================
    // Transformation – Quellmodell → CodeModel
    // =========================================================================

    private fun buildLam(packageName: String) = """
        .packageName     = "$packageName"
        .declarations[*] from .businessObjects[*] {
            .name       = .name
            .kind       = "DATA_CLASS"
            .visibility = "PUBLIC"
            .constructorParams[*] from .attributes[?!defaultValue] {
                .name          = .name
                .mutability    = toMutability(.mutable)
                .type.name     = .type.typeName
                .type.nullable = .type.nullable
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
                .defaultValue  = .defaultValue
                .constraints[*] from .constraints[*] {
                    .kind  = .kind
                    .value = .value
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
        }
    """.trimIndent()

    private fun transform(domain: Node, packageName: String): Node {
        val reg = FunctionRegistry.withBuiltins().also { r ->
            r.register("toMutability") { v -> if (v == true) "VAR" else "VAL" }
        }
        return domain.transformFrom(buildLam(packageName), reg)
    }

    private fun declaration(name: String): Node {
        val decls = codeModel.findChild("declarations") as NodeCollection
        return decls.toList().first { it.edge("name").value == name }
    }
}
