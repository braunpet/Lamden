package org.blackburn.lamden.example

import org.blackburn.lamden.treemodel.Node
import org.blackburn.lamden.treemodel.NodeCollection
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TestCodeGeneration {

    private val domain    = StudentDomain.build()
    private val codeModel = DomainToCode.transform(domain, "org.blackburn.exchange")

    // -------------------------------------------------------------------------
    // CodeModel-Struktur
    // -------------------------------------------------------------------------

    @Test
    fun paketNameWirdUebernommen() {
        assertEquals("org.blackburn.exchange", codeModel.edge("packageName").value)
    }

    @Test
    fun alleDeclarationsVorhanden() {
        val decls = codeModel.findChild("declarations") as NodeCollection
        val names = decls.toList().map { it.edge("name").value }
        // 3 Enums + 1 ValueObject + 4 BusinessObjects = 8 Declarations
        assertEquals(8, decls.size())
        assertTrue("StudentStatus" in names)
        assertTrue("KursBereich"   in names)
        assertTrue("WahlStatus"    in names)
        assertTrue("Adresse"       in names)
        assertTrue("Partneruniversitaet" in names)
        assertTrue("IncomingStudent"     in names)
        assertTrue("Kurs"               in names)
        assertTrue("Kurswahl"           in names)
    }

    // -------------------------------------------------------------------------
    // Enumerations
    // -------------------------------------------------------------------------

    @Test
    fun enumerationWirdAlsEnumClassAbgebildet() {
        val decl = declaration("StudentStatus")
        assertEquals("ENUM_CLASS", decl.edge("kind").value)
        assertEquals("PUBLIC",     decl.edge("visibility").value)
    }

    @Test
    fun enumerationLiteralsWerdenZuEntries() {
        val entries = declaration("StudentStatus")
            .findChild("entries") as NodeCollection
        val names = entries.toList().map { it.edge("name").value }
        assertEquals(listOf("BEWORBEN","ZUGELASSEN","EINGESCHRIEBEN","AKTIV","ABGESCHLOSSEN","ABGEBROCHEN"), names)
    }

    // -------------------------------------------------------------------------
    // ValueObjects
    // -------------------------------------------------------------------------

    @Test
    fun valueObjectWirdAlsDataClassAbgebildet() {
        val decl = declaration("Adresse")
        assertEquals("DATA_CLASS", decl.edge("kind").value)
    }

    @Test
    fun attributeWerdenZuConstructorParams() {
        val params = declaration("Adresse")
            .findChild("constructorParams") as NodeCollection
        val names = params.toList().map { it.edge("name").value }
        assertTrue("strasse" in names)
        assertTrue("land"    in names)
    }

    @Test
    fun mutableAttributWirdVarParam() {
        val params = declaration("Adresse").findChild("constructorParams") as NodeCollection
        val strasse = params.toList().first { it.edge("name").value == "strasse" }
        assertEquals("VAR", strasse.edge("mutability").value)
    }

    @Test
    fun immutableAttributWirdValParam() {
        val params = declaration("Adresse").findChild("constructorParams") as NodeCollection
        val land = params.toList().first { it.edge("name").value == "land" }
        assertEquals("VAL", land.edge("mutability").value)
    }

    @Test
    fun typNameWirdKorrektUebertragen() {
        val params = declaration("Adresse").findChild("constructorParams") as NodeCollection
        val strasse = params.toList().first { it.edge("name").value == "strasse" }
        assertEquals("String", strasse.edge("type").edge("name").value)
        assertEquals(false,    strasse.edge("type").edge("nullable").value)
    }

    // -------------------------------------------------------------------------
    // BusinessObjects — Attribute & Defaults
    // -------------------------------------------------------------------------

    @Test
    fun defaultValueFuerEnumWirdMitTypPraefixFormatiert() {
        val params = declaration("IncomingStudent").findChild("constructorParams") as NodeCollection
        val status = params.toList().first { it.edge("name").value == "status" }
        assertEquals("StudentStatus.BEWORBEN", status.edge("defaultValue").value)
    }

    @Test
    fun defaultValueFuerIntBleibtUnveraendert() {
        val params = declaration("IncomingStudent").findChild("constructorParams") as NodeCollection
        val ects = params.toList().first { it.edge("name").value == "kreditpunktePflicht" }
        assertEquals("15", ects.edge("defaultValue").value)
    }

    // -------------------------------------------------------------------------
    // BusinessObjects — Relationships
    // -------------------------------------------------------------------------

    @Test
    fun manyToOneRelationshipWirdZuConstructorParam() {
        val params = declaration("IncomingStudent").findChild("constructorParams") as NodeCollection
        val names = params.toList().map { it.edge("name").value }
        assertTrue("kommtVon" in names)
        val kommtVon = params.toList().first { it.edge("name").value == "kommtVon" }
        assertEquals("Partneruniversitaet", kommtVon.edge("type").edge("name").value)
        assertEquals("VAL", kommtVon.edge("mutability").value)
    }

    @Test
    fun oneToManyRelationshipWirdZuBodyProperty() {
        val props = declaration("IncomingStudent").findChild("properties") as NodeCollection
        val names = props.toList().map { it.edge("name").value }
        assertTrue("hatKurswahlen" in names)
        val prop = props.toList().first { it.edge("name").value == "hatKurswahlen" }
        assertEquals("List",      prop.edge("type").edge("name").value)
        assertEquals("Kurswahl",  prop.edge("type").edge("typeArg").value)
        assertEquals("emptyList()", prop.edge("defaultValue").value)
    }

    @Test
    fun parameterReihenfolgeRequiredVorOptional() {
        val params = declaration("IncomingStudent").findChild("constructorParams") as NodeCollection
        val list = params.toList()
        val idxId     = list.indexOfFirst { it.edge("name").value == "id" }
        val idxStatus = list.indexOfFirst { it.edge("name").value == "status" }  // hat Default
        assertTrue(idxId < idxStatus, "id (kein Default) muss vor status (mit Default) kommen")
    }

    // -------------------------------------------------------------------------
    // BusinessObjects — Operationen
    // -------------------------------------------------------------------------

    @Test
    fun operationWirdZuAbstracterFunktion() {
        val fns = declaration("IncomingStudent").findChild("functions") as NodeCollection
        val fn = fns.toList().first { it.edge("name").value == "kursAnmelden" }
        assertEquals(true, fn.edge("abstract").value)
        val params = fn.findChild("parameters") as NodeCollection
        assertEquals("kurs", params.toList().first().edge("name").value)
        assertEquals("Kurs", params.toList().first().edge("type").edge("name").value)
        assertEquals("Kurswahl", fn.edge("returnType").edge("name").value)
    }

    @Test
    fun operationOhneRueckgabetypHatKeinReturnType() {
        val fns = declaration("IncomingStudent").findChild("functions") as NodeCollection
        val fn = fns.toList().first { it.edge("name").value == "kursAbmelden" }
        assertTrue(!fn.hasEdge("returnType"))
    }

    // -------------------------------------------------------------------------
    // BusinessObjects — Constraints → InitBlocks
    // -------------------------------------------------------------------------

    @Test
    fun minConstraintAmKonstruktorParam() {
        val params = declaration("IncomingStudent").findChild("constructorParams") as NodeCollection
        val kreditpunkte = params.toList().first { it.edge("name").value == "kreditpunktePflicht" }
        val constraints = (kreditpunkte.findChild("constraints") as NodeCollection).toList()
        assertTrue(constraints.any { it.edge("kind").value == "MIN" && it.edge("value").value == 5 })
    }

    @Test
    fun maxConstraintAmKonstruktorParam() {
        val params = declaration("IncomingStudent").findChild("constructorParams") as NodeCollection
        val kreditpunkte = params.toList().first { it.edge("name").value == "kreditpunktePflicht" }
        val constraints = (kreditpunkte.findChild("constraints") as NodeCollection).toList()
        assertTrue(constraints.any { it.edge("kind").value == "MAX" && it.edge("value").value == 30 })
    }

    @Test
    fun patternConstraintWirdNurAlsAnnotationAbgebildet() {
        // @Pattern erscheint als Annotation am Konstruktor-Parameter — kein redundanter Constraint
        val params = declaration("IncomingStudent").findChild("constructorParams") as NodeCollection
        val email = params.toList().first { it.edge("name").value == "email" }
        val anns = email.findChild("annotations") as NodeCollection
        assertEquals(1, anns.size())
        assertEquals("Pattern", anns.toList().first().edge("name").value)

        // PATTERN darf nicht als MIN/MAX-Constraint am Param landen
        val emailConstraints = email.findChild("constraints")
        assertTrue(emailConstraints == null || (emailConstraints as? NodeCollection)?.toList()?.isEmpty() ?: true)
    }

    // -------------------------------------------------------------------------
    // Code-Generierung
    // -------------------------------------------------------------------------

    @Test
    fun generierterCodeEnthaeltPaketname() {
        val code = KotlinTemplateGenerator.generate(codeModel)
        assertTrue(code.startsWith("package org.blackburn.exchange"))
    }

    @Test
    fun enumClassWirdKorrektGeneriert() {
        val code = KotlinTemplateGenerator.generate(codeModel)
        assertTrue(code.contains("enum class StudentStatus {"))
        assertTrue(code.contains("    BEWORBEN,"))
        assertTrue(code.contains("    ABGEBROCHEN"))   // letzter Eintrag ohne Komma
    }

    @Test
    fun dataClassMitKonstruktorWirdGeneriert() {
        val code = KotlinTemplateGenerator.generate(codeModel)
        assertTrue(code.contains("data class IncomingStudent("))
        assertTrue(code.contains("val id: UUID"))
        assertTrue(code.contains("var vorname: String"))
        assertTrue(code.contains("var status: StudentStatus = StudentStatus.BEWORBEN"))
    }

    @Test
    fun listPropertyWirdKorrektGeneriert() {
        val code = KotlinTemplateGenerator.generate(codeModel)
        assertTrue(code.contains("var hatKurswahlen: List<Kurswahl> = emptyList()"))
    }

    @Test
    fun abstrakteFunktionWirdGeneriert() {
        val code = KotlinTemplateGenerator.generate(codeModel)
        assertTrue(code.contains("abstract fun kursAnmelden(kurs: Kurs): Kurswahl"))
    }

    @Test
    fun initBlockWirdGeneriert() {
        val code = KotlinTemplateGenerator.generate(codeModel)
        assertTrue(code.contains("init {"))
        assertTrue(code.contains("require("))
    }

    @Test
    fun vollstaendigerGenerierterCodeZurSichtpruefung() {
        val code = KotlinTemplateGenerator.generate(codeModel)
        println("\n===== Generierter Kotlin-Code =====\n")
        println(code)
        println("===================================\n")
        assertTrue(code.isNotBlank())
    }

    // -------------------------------------------------------------------------

    private fun declaration(name: String): Node {
        val decls = codeModel.findChild("declarations") as NodeCollection
        return decls.toList().first { it.edge("name").value == name }
    }
}
