package org.blackburn.lamden.dsl

import org.blackburn.lamden.example.AirportExample
import org.blackburn.lamden.treemodel.Node
import org.blackburn.lamden.treemodel.NodeCollection
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse

class TestDsl {

    private val airport = AirportExample.build()

    // --- Grundfälle ---

    @Test
    fun umbenennenKopiertWertMitAnderemNamen() {
        val result = airport.transformFrom("""
            .code = .iata
        """.trimIndent())
        assertEquals("MUC", result.edge("code").value)
        assertFalse(result.hasEdge("iata"))
    }

    @Test
    fun whitelistSemantikNurExpliziteFelder() {
        val result = airport.transformFrom(".code = .iata")
        assertFalse(result.hasEdge("name"))
        assertFalse(result.hasEdge("gates"))
    }

    @Test
    fun identitaetskopieBehaeltNamen() {
        val result = airport.transformFrom("""
            .name = .name
            .iata = .iata
        """.trimIndent())
        assertEquals("Flughafen München International", result.edge("name").value)
        assertEquals("MUC", result.edge("iata").value)
    }

    @Test
    fun wurzelNameWirdBeibehalten() {
        val source = Node().also { it.name = "airport" }
        source.edge("iata").value = "MUC"
        val result = source.transformFrom(".code = .iata")
        assertEquals("airport", result.name)
    }

    // --- Literale ---

    @Test
    fun stringLiteralWirdGesetzt() {
        val result = airport.transformFrom(""".format = "airport-v2"""")
        assertEquals("airport-v2", result.edge("format").value)
    }

    @Test
    fun intLiteralWirdGesetzt() {
        val result = airport.transformFrom(".version = 1")
        assertEquals(1, result.edge("version").value)
    }

    @Test
    fun boolLiteralWirdGesetzt() {
        val result = airport.transformFrom(".active = true")
        assertEquals(true, result.edge("active").value)
    }

    // --- Level-Flatten ---

    @Test
    fun levelFlattenEntferntZwischenebene() {
        val result = airport.transformFrom("""
            .city     = .location.city
            .timezone = .location.timezone
        """.trimIndent())
        assertEquals("München",       result.edge("city").value)
        assertEquals("Europe/Berlin", result.edge("timezone").value)
        assertFalse(result.hasEdge("location"))
    }

    // --- Level-Insert ---

    @Test
    fun levelInsertFuegtZwischenebeneEin() {
        val result = airport.transformFrom("""
            .geo.city    = .location.city
            .geo.country = .location.country
        """.trimIndent())
        assertEquals("München",     result.edge("geo").edge("city").value)
        assertEquals("Deutschland", result.edge("geo").edge("country").value)
        assertFalse(result.hasEdge("location"))
    }

    // --- Funktionen ---

    @Test
    fun uppercaseFunktionTransformiertWert() {
        val result = airport.transformFrom(".code = uppercase(.iata)")
        assertEquals("MUC", result.edge("code").value)  // already uppercase
    }

    @Test
    fun lowercaseFunktionTransformiertWert() {
        val result = airport.transformFrom(".code = lowercase(.iata)")
        assertEquals("muc", result.edge("code").value)
    }

    @Test
    fun trimFunktionEntferntWhitespace() {
        val source = Node()
        source.edge("raw").value = "  hello  "
        val result = source.transformFrom(".clean = trim(.raw)")
        assertEquals("hello", result.edge("clean").value)
    }

    @Test
    fun funktionsPipelineWirdKomponiert() {
        val result = airport.transformFrom(".code = trim(lowercase(.iata))")
        assertEquals("muc", result.edge("code").value)
    }

    // --- Collections mit Sub-Regeln ---

    @Test
    fun collectionMitSubRegelnErzeugtTransformierteElemente() {
        val result = airport.transformFrom("""
            .flights[*].model   = .aircraft[*].type
            .flights[*].carrier = .aircraft[*].airline
        """.trimIndent())
        val flights = result.findChild("flights") as NodeCollection
        assertEquals(3, flights.size())
        assertEquals("Boeing 737-800", flights.toList()[0].edge("model").value)
        assertEquals("Lufthansa",      flights.toList()[0].edge("carrier").value)
        assertFalse(flights.toList()[0].hasEdge("type"))
    }

    @Test
    fun collectionSubRuleMitWertTransformation() {
        val result = airport.transformFrom("""
            .flights[*].statusCode = .aircraft[*].status
        """.trimIndent())
        val flights = result.findChild("flights") as NodeCollection
        assertEquals("boarding", flights.toList()[0].edge("statusCode").value)
    }

    @Test
    fun collectionSubRuleMitFunktion() {
        val result = airport.transformFrom("""
            .flights[*].statusCode = uppercase(.aircraft[*].status)
        """.trimIndent())
        val flights = result.findChild("flights") as NodeCollection
        assertEquals("BOARDING", flights.toList()[0].edge("statusCode").value)
        assertEquals("DEPARTED", flights.toList()[1].edge("statusCode").value)
    }

    // --- Filter ---

    @Test
    fun filterMitGleichheitsoperator() {
        val result = airport.transformFrom("""
            .boardingFlights[*].model = .aircraft[?status=="boarding"].type
        """.trimIndent())
        val col = result.findChild("boardingFlights") as NodeCollection
        assertEquals(1, col.size())
        assertEquals("Boeing 737-800", col.toList()[0].edge("model").value)
    }

    @Test
    fun filterLiefertAlleElementeBeiTruePredikat() {
        val result = airport.transformFrom("""
            .all[*].t = .aircraft[?type!="doesNotExist"].type
        """.trimIndent())
        assertEquals(3, (result.findChild("all") as NodeCollection).size())
    }

    @Test
    fun filterLiefertLeereCollectionBeiKeinerUebereinstimmung() {
        val result = airport.transformFrom("""
            .none[*].t = .aircraft[?status=="unknown"].type
        """.trimIndent())
        assertEquals(0, (result.findChild("none") as NodeCollection).size())
    }

    // --- Nested Collections ---

    @Test
    fun verschachtelteCollectionsMitFilter() {
        val result = airport.transformFrom("""
            .flights[*].typ            = .aircraft[*].type
            .flights[*].bizPax[*].name = .aircraft[*].passengers[?ticketClass=="Business"].lastName
            .flights[*].bizPax[*].seat = .aircraft[*].passengers[?ticketClass=="Business"].seat
        """.trimIndent())
        val flights = result.findChild("flights") as NodeCollection
        assertEquals(3, flights.size())

        val bp0 = flights.toList()[0].findChild("bizPax") as NodeCollection
        assertEquals(1, bp0.size())
        assertEquals("Schmidt", bp0.toList()[0].edge("name").value)
        assertEquals("1C",      bp0.toList()[0].edge("seat").value)

        val bp1 = flights.toList()[1].findChild("bizPax") as NodeCollection
        assertEquals(1, bp1.size())
        assertEquals("Fischer", bp1.toList()[0].edge("name").value)
    }

    // --- Kombinierte Quellen mit + ---

    @Test
    fun plusKombiniertZweiCollectionsPerConcat() {
        val source = Node().also {
            it.edges("a").add().also { n -> n.edge("x").value = "alpha" }
            it.edges("b").add().also { n -> n.edge("x").value = "beta" }
            it.edges("b").add().also { n -> n.edge("x").value = "gamma" }
        }
        val result = source.transformFrom("""
            .combined[*].x = .a[*].x + .b[*].x
        """.trimIndent())
        val combined = result.findChild("combined") as NodeCollection
        assertEquals(3, combined.size())
        assertEquals("alpha", combined.toList()[0].edge("x").value)
        assertEquals("beta",  combined.toList()[1].edge("x").value)
        assertEquals("gamma", combined.toList()[2].edge("x").value)
    }

    // --- Join ---

    @Test
    fun joinByKeyMatchtNachFeld() {
        val source = Node()
        source.edges("preise").add().also { it.edge("code").value = "A1"; it.edge("preis").value = 10 }
        source.edges("preise").add().also { it.edge("code").value = "B2"; it.edge("preis").value = 20 }
        source.edges("labels").add().also { it.edge("code").value = "B2"; it.edge("label").value = "Beta" }
        source.edges("labels").add().also { it.edge("code").value = "A1"; it.edge("label").value = "Alpha" }

        val result = source.transformFrom("""
            .items[*].code  = .preise[*].code join[code] .labels[*].code
            .items[*].preis = .preise[*].code join[code] .labels[*].preis
        """.trimIndent())

        val items = result.findChild("items") as NodeCollection
        assertEquals(2, items.size())
        assertEquals("A1",  items.toList()[0].edge("code").value)
    }

    @Test
    fun blockSyntaxMitJoinByKey() {
        val source = Node()
        source.edges("preise").add().also { it.edge("code").value = "A1"; it.edge("preis").value = 10 }
        source.edges("preise").add().also { it.edge("code").value = "B2"; it.edge("preis").value = 20 }
        source.edges("labels").add().also { it.edge("code").value = "B2"; it.edge("label").value = "Beta" }
        source.edges("labels").add().also { it.edge("code").value = "A1"; it.edge("label").value = "Alpha" }

        val result = source.transformFrom("""
            .items[*] from .preise[*] join[code] .labels[*] {
                .code  = .code
                .preis = .preis
                .label = .label
            }
        """.trimIndent())

        val items = result.findChild("items") as NodeCollection
        assertEquals(2, items.size())
        assertEquals("A1",    items.toList()[0].edge("code").value)
        assertEquals(10,      items.toList()[0].edge("preis").value)
        assertEquals("Alpha", items.toList()[0].edge("label").value)
        assertEquals("B2",    items.toList()[1].edge("code").value)
        assertEquals(20,      items.toList()[1].edge("preis").value)
        assertEquals("Beta",  items.toList()[1].edge("label").value)
    }

    @Test
    fun blockSyntaxMitJoinByIndex() {
        val source = Node()
        source.edges("namen").add().also { it.edge("name").value = "Alice" }
        source.edges("namen").add().also { it.edge("name").value = "Bob" }
        source.edges("rollen").add().also { it.edge("rolle").value = "Admin" }
        source.edges("rollen").add().also { it.edge("rolle").value = "User" }

        val result = source.transformFrom("""
            .personen[*] from .namen[*] join[index] .rollen[*] {
                .name  = .name
                .rolle = .rolle
            }
        """.trimIndent())

        val personen = result.findChild("personen") as NodeCollection
        assertEquals(2, personen.size())
        assertEquals("Alice", personen.toList()[0].edge("name").value)
        assertEquals("Admin", personen.toList()[0].edge("rolle").value)
        assertEquals("Bob",   personen.toList()[1].edge("name").value)
        assertEquals("User",  personen.toList()[1].edge("rolle").value)
    }

    // --- Registrierte Custom-Funktion ---

    @Test
    fun customFunktionAusRegistry() {
        val registry = FunctionRegistry.withBuiltins().also {
            it.register("statusCode") { v ->
                when (v) { "boarding" -> "B"; "departed" -> "D"; else -> "?" }
            }
        }
        val result = airport.transformFrom(
            ".flights[*].status = statusCode(.aircraft[*].status)",
            registry
        )
        val flights = result.findChild("flights") as NodeCollection
        assertEquals("B", flights.toList()[0].edge("status").value)
        assertEquals("D", flights.toList()[1].edge("status").value)
        assertEquals("?", flights.toList()[2].edge("status").value)
    }

    // --- Fehlerfall ---

    @Test
    fun unbekannteFunktionWirftException() {
        assertFailsWith<IllegalStateException> {
            airport.transformFrom(".x = gibtsNicht(.iata)")
        }
    }

    // --- Kommentare und Leerzeilen ---

    @Test
    fun kommentareUndLeerzeilen() {
        val result = airport.transformFrom("""
            # Dieser Kommentar wird ignoriert
            .code = .iata

            # Nochmal ein Kommentar
            .name = .name
        """.trimIndent())
        assertEquals("MUC", result.edge("code").value)
        assertEquals("Flughafen München International", result.edge("name").value)
    }

    // --- Prädikats-Filter ---

    @Test
    fun praedikatOhneArgumentUebergibtGanzenKnoten() {
        val source = Node()
        source.edges("items").add().also { it.edge("weight").value = 8000 }
        source.edges("items").add().also { it.edge("weight").value = 3000 }
        source.edges("items").add().also { it.edge("weight").value = 6000 }

        val registry = FunctionRegistry.withBuiltins().also {
            it.registerPredicate("isHeavy") { args ->
                val node = args[0] as? Node ?: return@registerPredicate false
                (node.edge("weight").value as? Int ?: 0) > 5000
            }
        }
        val result = source.transformFrom("""
            .heavy[*] from .items[?isHeavy()] {
                .weight = .weight
            }
        """.trimIndent(), registry)

        val heavy = result.findChild("heavy") as NodeCollection
        assertEquals(2, heavy.size())
        assertEquals(8000, heavy.toList()[0].edge("weight").value)
        assertEquals(6000, heavy.toList()[1].edge("weight").value)
    }

    @Test
    fun praedikatMitPfadArgumentAufsEigenesKind() {
        val source = Node()
        source.edges("items").add().also { it.edge("status").value = "active" }
        source.edges("items").add().also { it.edge("status").value = "inactive" }
        source.edges("items").add().also { it.edge("status").value = "active" }

        val registry = FunctionRegistry.withBuiltins().also {
            it.registerPredicate("isActive") { args ->
                args[0]?.toString() == "active"
            }
        }
        val result = source.transformFrom("""
            .active[*] from .items[?isActive(.status)] {
                .status = .status
            }
        """.trimIndent(), registry)

        val active = result.findChild("active") as NodeCollection
        assertEquals(2, active.size())
        assertEquals("active", active.toList()[0].edge("status").value)
        assertEquals("active", active.toList()[1].edge("status").value)
    }

    @Test
    fun praedikatMitPfadUndSkalarArgument() {
        val source = Node()
        source.edges("items").add().also { it.edge("score").value = 90 }
        source.edges("items").add().also { it.edge("score").value = 40 }
        source.edges("items").add().also { it.edge("score").value = 75 }

        val registry = FunctionRegistry.withBuiltins().also {
            it.registerPredicate("isAbove") { args ->
                val actual    = (args[0] as? Number)?.toDouble() ?: return@registerPredicate false
                val threshold = (args[1] as? Number)?.toDouble() ?: return@registerPredicate false
                actual > threshold
            }
        }
        val result = source.transformFrom("""
            .passing[*] from .items[?isAbove(.score, 60)] {
                .score = .score
            }
        """.trimIndent(), registry)

        val passing = result.findChild("passing") as NodeCollection
        assertEquals(2, passing.size())
        assertEquals(90, passing.toList()[0].edge("score").value)
        assertEquals(75, passing.toList()[1].edge("score").value)
    }

    @Test
    fun praedikatMitMehrerenArgumenten() {
        val source = Node()
        source.edges("items").add().also { it.edge("score").value = 90; it.edge("level").value = 2 }
        source.edges("items").add().also { it.edge("score").value = 80; it.edge("level").value = 1 }
        source.edges("items").add().also { it.edge("score").value = 40; it.edge("level").value = 3 }

        val registry = FunctionRegistry.withBuiltins().also {
            it.registerPredicate("isInRange") { args ->
                val v   = (args[0] as? Number)?.toDouble() ?: return@registerPredicate false
                val min = (args[1] as? Number)?.toDouble() ?: return@registerPredicate false
                val max = (args[2] as? Number)?.toDouble() ?: return@registerPredicate false
                v in min..max
            }
        }
        val result = source.transformFrom("""
            .hits[*] from .items[?isInRange(.score, 70, 95)] {
                .score = .score
            }
        """.trimIndent(), registry)

        val hits = result.findChild("hits") as NodeCollection
        assertEquals(2, hits.size())
        assertEquals(90, hits.toList()[0].edge("score").value)
        assertEquals(80, hits.toList()[1].edge("score").value)
    }

    @Test
    fun praedikatMitTiefemPfad() {
        val source = Node()
        source.edges("items").add().also {
            it.edge("meta").edge("active").value = true
        }
        source.edges("items").add().also {
            it.edge("meta").edge("active").value = false
        }

        val registry = FunctionRegistry.withBuiltins().also {
            it.registerPredicate("isTrue") { args -> args[0] == true }
        }
        val result = source.transformFrom("""
            .active[*] from .items[?isTrue(.meta.active)] {
                .active = .meta.active
            }
        """.trimIndent(), registry)

        val active = result.findChild("active") as NodeCollection
        assertEquals(1, active.size())
        assertEquals(true, active.toList()[0].edge("active").value)
    }

    // --- hasEdge-Filter ---

    @Test
    fun existenzFilterBehaeltNurElementeMitFeld() {
        val source = Node()
        source.edges("items").add().also { it.edge("name").value = "A"; it.edge("optional").value = "x" }
        source.edges("items").add().also { it.edge("name").value = "B" }
        source.edges("items").add().also { it.edge("name").value = "C"; it.edge("optional").value = "y" }

        val result = source.transformFrom("""
            .hits[*] from .items[?optional] {
                .name = .name
            }
        """.trimIndent())

        val hits = result.findChild("hits") as NodeCollection
        assertEquals(2, hits.size())
        assertEquals("A", hits.toList()[0].edge("name").value)
        assertEquals("C", hits.toList()[1].edge("name").value)
    }

    @Test
    fun negierterExistenzFilterBehaeltNurElementeOhneFeld() {
        val source = Node()
        source.edges("items").add().also { it.edge("name").value = "A"; it.edge("optional").value = "x" }
        source.edges("items").add().also { it.edge("name").value = "B" }
        source.edges("items").add().also { it.edge("name").value = "C" }

        val result = source.transformFrom("""
            .hits[*] from .items[?!optional] {
                .name = .name
            }
        """.trimIndent())

        val hits = result.findChild("hits") as NodeCollection
        assertEquals(2, hits.size())
        assertEquals("B", hits.toList()[0].edge("name").value)
        assertEquals("C", hits.toList()[1].edge("name").value)
    }

    // --- Vollständiges Beispiel ---

    @Test
    fun vollstaendigesBeispielAusdemPlan() {
        val statusCode = FunctionRegistry.withBuiltins().also {
            it.register("statusCode") { v ->
                when (v) { "boarding" -> "B"; "departed" -> "D"; else -> "?" }
            }
        }
        val result = airport.transformFrom("""
            .code  = .iata
            .stadt = .location.city
            .flights[*].modell       = .aircraft[*].type
            .flights[*].carrier      = .aircraft[*].airline
            .flights[*].statusCode   = statusCode(.aircraft[*].status)
            .flights[*].details.tor  = .aircraft[*].gate
            .flights[*].details.ken  = .aircraft[*].registration
            .flights[*].bizPax[*].name = .aircraft[*].passengers[?ticketClass=="Business"].lastName
            .flights[*].bizPax[*].sitz = .aircraft[*].passengers[?ticketClass=="Business"].seat
        """.trimIndent(), statusCode)

        assertEquals("MUC",     result.edge("code").value)
        assertEquals("München", result.edge("stadt").value)
        assertFalse(result.hasEdge("iata"))
        assertFalse(result.hasEdge("location"))

        val flights = result.findChild("flights") as NodeCollection
        assertEquals(3, flights.size())

        val f0 = flights.toList()[0]
        assertEquals("Boeing 737-800", f0.edge("modell").value)
        assertEquals("Lufthansa",      f0.edge("carrier").value)
        assertEquals("B",              f0.edge("statusCode").value)
        assertEquals("G21",            f0.edge("details").edge("tor").value)
        assertEquals("D-ABCD",         f0.edge("details").edge("ken").value)

        val bp0 = f0.findChild("bizPax") as NodeCollection
        assertEquals(1, bp0.size())
        assertEquals("Schmidt", bp0.toList()[0].edge("name").value)
        assertEquals("1C",      bp0.toList()[0].edge("sitz").value)
    }
}
