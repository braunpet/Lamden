package org.blackburn.lamden.dsl

import org.blackburn.lamden.example.AirportExample
import org.blackburn.lamden.treemodel.NodeCollection
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/**
 * Tests für `root()`, `parent()` und benannte Außenscopes (`as alias`) in der externen DSL.
 */
class TestDslScope {

    private val airport = AirportExample.build()

    // --- root() ---

    @Test
    fun rootInTopLevelZuweisung() {
        val result = airport.transformFrom(".airportCode = root().iata")
        assertEquals("MUC", result.edge("airportCode").value)
    }

    @Test
    fun rootInCollectionBlock() {
        val result = airport.transformFrom("""
            .flights[*] from .aircraft[*] {
                .model       = .type
                .airportCode = root().iata
            }
        """.trimIndent())
        val flights = result.findChild("flights") as NodeCollection
        assertEquals(3, flights.size())
        flights.toList().forEach { assertEquals("MUC", it.edge("airportCode").value) }
    }

    // --- parent() ---

    @Test
    fun parentInTopLevelCollectionBlock() {
        val result = airport.transformFrom("""
            .flights[*] from .aircraft[*] {
                .model       = .type
                .airportName = parent().name
            }
        """.trimIndent())
        val flights = result.findChild("flights") as NodeCollection
        flights.toList().forEach {
            assertEquals("Flughafen München International", it.edge("airportName").value)
        }
    }

    @Test
    fun parentInVerschachteltemCollectionBlock() {
        val result = airport.transformFrom("""
            .flights[*] from .aircraft[*] {
                .model = .type

                .passengers[*] from .passengers[*] {
                    .name     = .lastName
                    .aircraft = parent().type
                }
            }
        """.trimIndent())
        val flights = result.findChild("flights") as NodeCollection
        val f0 = flights.toList()[0]
        val passengers = f0.findChild("passengers") as NodeCollection
        assertEquals(3, passengers.size())
        passengers.toList().forEach { assertEquals("Boeing 737-800", it.edge("aircraft").value) }
    }

    @Test
    fun parentOhneParentScopeWirftFehler() {
        assertFailsWith<IllegalStateException> {
            airport.transformFrom(".x = parent().name")
        }
    }

    // --- as alias ---

    @Test
    fun benannterAliasImAktuellenBlock() {
        val result = airport.transformFrom("""
            .flights[*] from .aircraft[*] as aircraft {
                .model   = aircraft.type
                .carrier = aircraft.airline
            }
        """.trimIndent())
        val flights = result.findChild("flights") as NodeCollection
        assertEquals("Boeing 737-800", flights.toList()[0].edge("model").value)
        assertEquals("Lufthansa",      flights.toList()[0].edge("carrier").value)
    }

    @Test
    fun aeussererAliasIstInInnerenBlockSichtbar() {
        val result = airport.transformFrom("""
            .flights[*] from .aircraft[*] as aircraft {
                .model = aircraft.type

                .passengers[*] from .passengers[*] as passenger {
                    .name     = passenger.lastName
                    .seat     = passenger.seat
                    .aircraft = aircraft.type
                }
            }
        """.trimIndent())
        val flights = result.findChild("flights") as NodeCollection
        val f0 = flights.toList()[0]
        val passengers = f0.findChild("passengers") as NodeCollection
        assertEquals(3, passengers.size())
        passengers.toList().forEach { assertEquals("Boeing 737-800", it.edge("aircraft").value) }
        assertEquals("Müller", passengers.toList()[0].edge("name").value)
    }

    @Test
    fun aliasInMehrstelligerFunktion() {
        val result = airport.transformFrom("""
            .flights[*] from .aircraft[*] as aircraft {
                .label = concat(root().iata, "-", aircraft.airline)
            }
        """.trimIndent())
        val flights = result.findChild("flights") as NodeCollection
        assertEquals("MUC-Lufthansa", flights.toList()[0].edge("label").value)
        assertEquals("MUC-Bayern Air", flights.toList()[1].edge("label").value)
    }

    @Test
    fun rootInPredicateFilter() {
        val registry = FunctionRegistry.withBuiltins().also {
            it.registerPredicate("airportIs") { args -> args[0] == "MUC" }
        }
        val result = airport.transformFrom("""
            .flights[*] from .aircraft[?airportIs(root().iata)] {
                .model = .type
            }
        """.trimIndent(), registry)
        val flights = result.findChild("flights") as NodeCollection
        assertEquals(3, flights.size())
    }

    @Test
    fun aliasInPredicateFilter() {
        val registry = FunctionRegistry.withBuiltins().also {
            it.registerPredicate("isBusinessOnKnownAirline") { args ->
                val airline      = args[0] as? String
                val ticketClass  = args[1] as? String
                airline != null && ticketClass == "Business"
            }
        }
        val result = airport.transformFrom("""
            .flights[*] from .aircraft[*] as aircraft {
                .model = aircraft.type

                .bizPax[*] from .passengers[?isBusinessOnKnownAirline(aircraft.airline, .ticketClass)] as pax {
                    .name = pax.lastName
                }
            }
        """.trimIndent(), registry)
        val flights = result.findChild("flights") as NodeCollection
        val bp0 = flights.toList()[0].findChild("bizPax") as NodeCollection
        assertEquals(1, bp0.size())
        assertEquals("Schmidt", bp0.toList()[0].edge("name").value)
    }

    // --- Fehlerfälle ---

    @Test
    fun unbekannterAliasWirftFehler() {
        assertFailsWith<IllegalStateException> {
            airport.transformFrom(".x = unknownAlias.name")
        }
    }

    @Test
    fun aliasRootIstVerboten() {
        assertFailsWith<IllegalStateException> {
            airport.transformFrom("""
                .items[*] from .aircraft[*] as root {
                    .x = .type
                }
            """.trimIndent())
        }
    }

    @Test
    fun aliasParentIstVerboten() {
        assertFailsWith<IllegalStateException> {
            airport.transformFrom("""
                .items[*] from .aircraft[*] as parent {
                    .x = .type
                }
            """.trimIndent())
        }
    }

    @Test
    fun aliasShadowingWirftFehler() {
        assertFailsWith<IllegalStateException> {
            airport.transformFrom("""
                .items[*] from .aircraft[*] as item {
                    .children[*] from .passengers[*] as item {
                        .x = .lastName
                    }
                }
            """.trimIndent())
        }
    }

    // --- Rückwärtskompatibilität ---

    @Test
    fun bestehendesSkriptOhneAliasFunktioniertUnveraendert() {
        val result = airport.transformFrom("""
            .code = .iata
            .flights[*].model   = .aircraft[*].type
            .flights[*].carrier = .aircraft[*].airline
        """.trimIndent())
        assertEquals("MUC", result.edge("code").value)
        val flights = result.findChild("flights") as NodeCollection
        assertEquals(3, flights.size())
        assertEquals("Boeing 737-800", flights.toList()[0].edge("model").value)
    }
}
