package org.blackburn.lamden.example

import org.blackburn.lamden.dsl.FunctionRegistry
import org.blackburn.lamden.dsl.transformFrom
import org.blackburn.lamden.treemodel.Node
import org.blackburn.lamden.treemodel.NodeCollection
import org.blackburn.lamden.treemodel.YamlParser
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Selbstständig lauffähiges Beispiel – vollständiger Lamden-Workflow:
 *
 *   Schritt 1 – Quellmodell laden  (hochschule.yaml → YamlParser)
 *   Schritt 2 – In CodeModel transformieren  (hochschule.lam)
 *   Schritt 3 – Kotlin-Code generieren  (KotlinTemplateGenerator)
 *
 * Das Beispiel testet bewusst mehrere fortgeschrittene DSL-Konzepte:
 *
 *   - root() für globale Metadaten
 *   - Aliase mit "as"
 *   - parent() in verschachtelten Blöcken
 *   - flatMap für flache Index-Strukturen
 *   - required(...)
 *   - optional(...)
 *   - default(...)
 *
 * Domäne: Hochschule mit Dozent, Modul, Raum und Veranstaltung.
 */
class TestHochschulBeispiel {

    private val domain = loadDomain()
    private val codeModel = transform(domain)

    // =========================================================================
    // Schritt 1 – Quellmodell prüfen
    // =========================================================================

    @Test
    fun quellmodellHatGlobaleMetadaten() {
        assertEquals("de.thws.fiw.lehrverwaltung", domain.edge("packageName").value)
        assertEquals("Lehrverwaltung", domain.edge("modelName").value)
        assertEquals(2, domain.edge("generatorVersion").value)
    }

    @Test
    fun quellmodellHatVierEntitaeten() {
        val bos = domain.findChild("businessObjects") as NodeCollection
        assertEquals(4, bos.size())

        val names = bos.toList().map { it.edge("name").value }
        assertEquals(
            listOf("Dozent", "Modul", "Raum", "Veranstaltung"),
            names
        )
    }

    @Test
    fun dozentHatVierAttributeUndEineBeziehung() {
        val dozent = businessObject("Dozent")

        val attrNames = (dozent.findChild("attributes") as NodeCollection).toList()
            .map { it.edge("name").value }

        assertEquals(
            listOf("id", "firstname", "lastname", "email"),
            attrNames
        )

        val relationships = dozent.findChild("relationships") as NodeCollection
        assertEquals(1, relationships.size())
        assertEquals("hatModule", relationships.toList()[0].edge("name").value)
        assertEquals("ONE_TO_MANY", relationships.toList()[0].edge("multiplicity").value)
    }

    @Test
    fun modulHatAttributeUndBeziehungen() {
        val modul = businessObject("Modul")

        val attrNames = (modul.findChild("attributes") as NodeCollection).toList()
            .map { it.edge("name").value }

        assertEquals(
            listOf("id", "titel", "ects", "sprache"),
            attrNames
        )

        val relNames = (modul.findChild("relationships") as NodeCollection).toList()
            .map { it.edge("name").value }

        assertEquals(
            listOf("geleitetVon", "findetStattIn", "hatTermine"),
            relNames
        )
    }

    @Test
    fun raumUndVeranstaltungSindImQuellmodellVorhanden() {
        val raum = businessObject("Raum")
        val veranstaltung = businessObject("Veranstaltung")

        assertEquals("Raum", raum.edge("name").value)
        assertEquals("Veranstaltung", veranstaltung.edge("name").value)

        val raumAttrs = (raum.findChild("attributes") as NodeCollection).toList()
            .map { it.edge("name").value }

        val veranstaltungAttrs = (veranstaltung.findChild("attributes") as NodeCollection).toList()
            .map { it.edge("name").value }

        assertEquals(listOf("id", "bezeichnung", "kapazitaet"), raumAttrs)
        assertEquals(listOf("id", "datum", "startzeit", "dauerMinuten"), veranstaltungAttrs)
    }

    // =========================================================================
    // Schritt 2 – CodeModel-Metadaten prüfen
    // =========================================================================

    @Test
    fun codeModelHatMetadatenAusRootScope() {
        assertEquals("de.thws.fiw.lehrverwaltung", codeModel.edge("packageName").value)
        assertEquals("Lehrverwaltung", codeModel.edge("modelName").value)
        assertEquals(2, codeModel.edge("generatorVersion").value)
    }

    @Test
    fun codeModelHatVierDeclarations() {
        val decls = codeModel.findChild("declarations") as NodeCollection
        assertEquals(4, decls.size())

        val names = decls.toList().map { it.edge("name").value }
        assertEquals(
            listOf("Dozent", "Modul", "Raum", "Veranstaltung"),
            names
        )
    }

    @Test
    fun declarationEnthaeltPackageNameAusRootScope() {
        val dozent = declaration("Dozent")
        val modul = declaration("Modul")

        assertEquals("de.thws.fiw.lehrverwaltung", dozent.edge("packageName").value)
        assertEquals("de.thws.fiw.lehrverwaltung", modul.edge("packageName").value)
    }

    @Test
    fun optionalDescriptionWirdNurBeiVorhandenemQuellwertGesetzt() {
        val dozent = declaration("Dozent")
        val modul = declaration("Modul")
        val veranstaltung = declaration("Veranstaltung")

        assertEquals("Lehrperson an der Hochschule", dozent.edge("description").value)
        assertEquals("Einzelner Termin eines Moduls", veranstaltung.edge("description").value)

        // Modul hat im YAML keine description.
        // Wegen optional(...) soll im Ziel kein description-Knoten entstehen.
        assertNull(modul.findChild("description"))
    }

    // =========================================================================
    // Schritt 2a – Constructor Params und Properties prüfen
    // =========================================================================

    @Test
    fun dozentHatKonstruktorParamsUndListProperty() {
        val params = constructorParams("Dozent")
        val paramNames = params.map { it.edge("name").value }

        assertEquals(
            listOf("id", "firstname", "lastname", "email"),
            paramNames
        )

        assertEquals("VAL", params[0].edge("mutability").value) // id ist val
        assertEquals("VAR", params[1].edge("mutability").value) // firstname ist var
        assertEquals("VAR", params[2].edge("mutability").value) // lastname ist var
        assertEquals("VAR", params[3].edge("mutability").value) // email ist var

        val props = properties("Dozent")
        assertEquals(1, props.size)

        val hatModule = props[0]
        assertEquals("hatModule", hatModule.edge("name").value)
        assertEquals("VAR", hatModule.edge("mutability").value)
        assertEquals("emptyList()", hatModule.edge("defaultValue").value)
        assertEquals("List", hatModule.edge("type").edge("name").value)
        assertEquals(false, hatModule.edge("type").edge("nullable").value)
        assertEquals("Modul", hatModule.edge("type").edge("typeArg").value)
        assertEquals("Dozent", hatModule.edge("owner").value)
    }

    @Test
    fun modulHatManyToOneBeziehungenAlsKonstruktorParamsVorDefaultAttributen() {
        val params = constructorParams("Modul")
        val names = params.map { it.edge("name").value }

        assertEquals(
            listOf("id", "titel", "geleitetVon", "findetStattIn", "ects", "sprache"),
            names
        )

        assertTrue(names.indexOf("geleitetVon") < names.indexOf("ects"))
        assertTrue(names.indexOf("findetStattIn") < names.indexOf("ects"))
        assertTrue(names.indexOf("findetStattIn") < names.indexOf("sprache"))
    }

    @Test
    fun modulHatOneToManyBeziehungAlsProperty() {
        val props = properties("Modul")
        assertEquals(1, props.size)

        val hatTermine = props[0]
        assertEquals("hatTermine", hatTermine.edge("name").value)
        assertEquals("VAR", hatTermine.edge("mutability").value)
        assertEquals("emptyList()", hatTermine.edge("defaultValue").value)
        assertEquals("List", hatTermine.edge("type").edge("name").value)
        assertEquals("Veranstaltung", hatTermine.edge("type").edge("typeArg").value)
        assertEquals("Modul", hatTermine.edge("owner").value)
    }

    @Test
    fun defaultWerteWerdenUeberRequiredUndDefaultKorrektUebernommen() {
        val modulParams = constructorParams("Modul")

        val ects = modulParams.first { it.edge("name").value == "ects" }
        val sprache = modulParams.first { it.edge("name").value == "sprache" }

        assertEquals(5, ects.edge("defaultValue").value)
        assertEquals("de", sprache.edge("defaultValue").value)

        val raumParams = constructorParams("Raum")
        val kapazitaet = raumParams.first { it.edge("name").value == "kapazitaet" }

        assertEquals(30, kapazitaet.edge("defaultValue").value)
    }

    @Test
    fun constraintsHabenOwnerAttributeAusParentScope() {
        val modulParams = constructorParams("Modul")
        val ects = modulParams.first { it.edge("name").value == "ects" }

        val constraints = (ects.findChild("constraints") as NodeCollection).toList()
        assertEquals(2, constraints.size)

        assertTrue(
            constraints.any {
                it.edge("ownerAttribute").value == "ects" &&
                        it.edge("kind").value == "MIN" &&
                        it.edge("value").value == 1
            }
        )

        assertTrue(
            constraints.any {
                it.edge("ownerAttribute").value == "ects" &&
                        it.edge("kind").value == "MAX" &&
                        it.edge("value").value == 10
            }
        )
    }

    @Test
    fun constraintsOhneValueVerwendenOptional() {
        val dozentParams = constructorParams("Dozent")
        val email = dozentParams.first { it.edge("name").value == "email" }

        val constraints = (email.findChild("constraints") as NodeCollection).toList()
        assertEquals(1, constraints.size)

        val emailConstraint = constraints[0]
        assertEquals("email", emailConstraint.edge("ownerAttribute").value)
        assertEquals("EMAIL", emailConstraint.edge("kind").value)

        // EMAIL hat keinen value im YAML.
        // Wegen optional(constraint.value) soll kein value-Knoten entstehen.
        assertNull(emailConstraint.findChild("value"))
    }

    // =========================================================================
    // Schritt 2b – flatMap-basierte Index-Strukturen prüfen
    // =========================================================================

    @Test
    fun attributeIndexWirdMitFlatMapErzeugt() {
        val index = codeModel.findChild("attributeIndex") as NodeCollection
        val rows = index.toList()

        assertEquals(15, rows.size)

        assertTrue(rows.any {
            it.edge("businessObject").value == "Dozent" &&
                    it.edge("attribute").value == "email" &&
                    it.edge("qualifiedName").value == "Dozent.email" &&
                    it.edge("type").value == "String" &&
                    it.edge("packageName").value == "de.thws.fiw.lehrverwaltung"
        })

        assertTrue(rows.any {
            it.edge("businessObject").value == "Modul" &&
                    it.edge("attribute").value == "ects" &&
                    it.edge("qualifiedName").value == "Modul.ects" &&
                    it.edge("type").value == "Int"
        })

        assertTrue(rows.any {
            it.edge("businessObject").value == "Veranstaltung" &&
                    it.edge("attribute").value == "dauerMinuten" &&
                    it.edge("qualifiedName").value == "Veranstaltung.dauerMinuten" &&
                    it.edge("type").value == "Int"
        })
    }

    @Test
    fun attributeIndexEnthaeltHasDefaultFlag() {
        val index = (codeModel.findChild("attributeIndex") as NodeCollection).toList()

        val ects = index.first {
            it.edge("businessObject").value == "Modul" &&
                    it.edge("attribute").value == "ects"
        }

        val titel = index.first {
            it.edge("businessObject").value == "Modul" &&
                    it.edge("attribute").value == "titel"
        }

        assertEquals(true, ects.edge("hasDefault").value)
        assertEquals(false, titel.edge("hasDefault").value)
    }

    @Test
    fun relationshipIndexWirdMitFlatMapErzeugt() {
        val index = codeModel.findChild("relationshipIndex") as NodeCollection
        val rows = index.toList()

        assertEquals(5, rows.size)

        assertTrue(rows.any {
            it.edge("source").value == "Dozent" &&
                    it.edge("name").value == "hatModule" &&
                    it.edge("target").value == "Modul" &&
                    it.edge("multiplicity").value == "ONE_TO_MANY" &&
                    it.edge("qualifiedName").value == "Dozent.hatModule"
        })

        assertTrue(rows.any {
            it.edge("source").value == "Modul" &&
                    it.edge("name").value == "geleitetVon" &&
                    it.edge("target").value == "Dozent" &&
                    it.edge("multiplicity").value == "MANY_TO_ONE" &&
                    it.edge("qualifiedName").value == "Modul.geleitetVon"
        })

        assertTrue(rows.any {
            it.edge("source").value == "Veranstaltung" &&
                    it.edge("name").value == "gehoertZu" &&
                    it.edge("target").value == "Modul" &&
                    it.edge("multiplicity").value == "MANY_TO_ONE" &&
                    it.edge("qualifiedName").value == "Veranstaltung.gehoertZu"
        })
    }

    @Test
    fun requiredImportsWirdMitFlatMapErzeugt() {
        val imports = codeModel.findChild("requiredImports") as NodeCollection
        val rows = imports.toList()

        assertEquals(15, rows.size)

        val types = rows.map { it.edge("type").value }.toSet()

        assertTrue("UUID" in types)
        assertTrue("String" in types)
        assertTrue("Int" in types)
        assertTrue("LocalDate" in types)
        assertTrue("LocalTime" in types)
    }

    // =========================================================================
    // Schritt 3 – Kotlin-Code generieren
    // =========================================================================

    @Test
    fun generiertKotlinCodeMitPaketnamenAusRootScope() {
        val code = KotlinTemplateGenerator.generate(codeModel)
        assertTrue(code.startsWith("package de.thws.fiw.lehrverwaltung"))
    }

    @Test
    fun generiertDozentKlasse() {
        val code = KotlinTemplateGenerator.generate(codeModel)

        assertTrue(code.contains("data class Dozent("))
        assertTrue(code.contains("val id: UUID"))
        assertTrue(code.contains("var firstname: String"))
        assertTrue(code.contains("var lastname: String"))
        assertTrue(code.contains("var email: String"))
        assertTrue(code.contains("var hatModule: List<Modul> = emptyList()"))
    }

    @Test
    fun generiertModulKlasse() {
        val code = KotlinTemplateGenerator.generate(codeModel)

        assertTrue(code.contains("data class Modul("))
        assertTrue(code.contains("val id: UUID"))
        assertTrue(code.contains("var titel: String"))
        assertTrue(code.contains("val geleitetVon: Dozent"))
        assertTrue(code.contains("val findetStattIn: Raum"))
        assertTrue(code.contains("val ects: Int = 5"))
        assertTrue(code.contains("var sprache: String = \"de\""))
        assertTrue(code.contains("var hatTermine: List<Veranstaltung> = emptyList()"))

        assertTrue(code.contains("require(ects >= 1)"))
        assertTrue(code.contains("require(ects <= 10)"))
    }

    @Test
    fun generiertRaumKlasse() {
        val code = KotlinTemplateGenerator.generate(codeModel)

        assertTrue(code.contains("data class Raum("))
        assertTrue(code.contains("val id: UUID"))
        assertTrue(code.contains("var bezeichnung: String"))
        assertTrue(code.contains("var kapazitaet: Int = 30"))
        assertTrue(code.contains("require(kapazitaet >= 1)"))
    }

    @Test
    fun generiertVeranstaltungKlasse() {
        val code = KotlinTemplateGenerator.generate(codeModel)

        assertTrue(code.contains("data class Veranstaltung("))
        assertTrue(code.contains("val id: UUID"))
        assertTrue(code.contains("var datum: LocalDate"))
        assertTrue(code.contains("var startzeit: LocalTime"))
        assertTrue(code.contains("val gehoertZu: Modul"))
        assertTrue(code.contains("var dauerMinuten: Int = 90"))

        assertTrue(code.contains("require(dauerMinuten >= 15)"))
        assertTrue(code.contains("require(dauerMinuten <= 240)"))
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
        val file = File("src-gen/de/thws/fiw/lehrverwaltung/Hochschule.kt")

        file.parentFile.mkdirs()
        file.writeText(code)

        assertTrue(file.exists())
        assertTrue(file.readText().startsWith("package de.thws.fiw.lehrverwaltung"))
    }

    // =========================================================================
    // Hilfsfunktionen
    // =========================================================================

    private fun loadDomain(): Node {
        val yaml = Thread.currentThread().contextClassLoader
            .getResourceAsStream("hochschule.yaml")!!
            .bufferedReader()
            .readText()

        return YamlParser().parseString(yaml)
    }

    private fun transform(domain: Node): Node {
        val reg = FunctionRegistry.withBuiltins().also { r ->
            r.register("toMutability") { v ->
                if (v == true) "VAR" else "VAL"
            }

            r.registerMulti("concat") { args ->
                args.joinToString(separator = "") { it?.toString() ?: "" }
            }

            r.register("hasValue") { v ->
                v != null
            }
        }

        return domain.transformFrom(loadLam(), reg)
    }

    private fun loadLam(): String {
        return Thread.currentThread().contextClassLoader
            .getResourceAsStream("hochschule.lam")!!
            .bufferedReader()
            .readText()
    }

    private fun businessObject(name: String): Node {
        val bos = domain.findChild("businessObjects") as NodeCollection
        return bos.toList().first { it.edge("name").value == name }
    }

    private fun declaration(name: String): Node {
        val decls = codeModel.findChild("declarations") as NodeCollection
        return decls.toList().first { it.edge("name").value == name }
    }

    private fun constructorParams(declarationName: String): List<Node> {
        return (declaration(declarationName).findChild("constructorParams") as NodeCollection)
            .toList()
    }

    private fun properties(declarationName: String): List<Node> {
        val props = declaration(declarationName).findChild("properties") as? NodeCollection
        return props?.toList() ?: emptyList()
    }
}
