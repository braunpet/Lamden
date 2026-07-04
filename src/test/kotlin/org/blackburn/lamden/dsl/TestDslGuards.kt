package org.blackburn.lamden.dsl

import org.blackburn.lamden.treemodel.Node
import org.blackburn.lamden.treemodel.NodeCollection
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Tests für `required(...)`, `optional(...)` und `default(..., fallback)` in der externen DSL:
 * explizite Behandlung fehlender Quellwerte, ergänzend zur bestehenden Null-Skip-Semantik.
 */
class TestDslGuards {

    // --- 1. required mit vorhandenem Pfad ---

    @Test
    fun requiredMitVorhandenemPfad() {
        val source = Node()
        source.edge("iata").value = "MUC"

        val result = source.transformFrom(".code = required(.iata)")
        assertEquals("MUC", result.edge("code").value)
    }

    // --- 2. required mit fehlendem Pfad ---

    @Test
    fun requiredMitFehlendemPfad() {
        val source = Node()

        val ex = assertFailsWith<IllegalStateException> {
            source.transformFrom(".code = required(.iata)")
        }
        assertTrue(ex.message!!.contains("required", ignoreCase = true))
        assertTrue(ex.message!!.contains(".iata"))
        assertTrue(ex.message!!.contains(".code"))
    }

    // --- 3. optional mit vorhandenem Pfad ---

    @Test
    fun optionalMitVorhandenemPfad() {
        val source = Node()
        source.edge("location").edge("timezone").value = "Europe/Berlin"

        val result = source.transformFrom(".timezone = optional(.location.timezone)")
        assertEquals("Europe/Berlin", result.edge("timezone").value)
    }

    // --- 4. optional mit fehlendem Pfad ---

    @Test
    fun optionalMitFehlendemPfad() {
        val source = Node()
        source.edge("location").edge("city").value = "Munich"

        val result = source.transformFrom(".timezone = optional(.location.timezone)")
        assertFalse(result.hasEdge("timezone"))
    }

    // --- 5. default mit vorhandenem Pfad ---

    @Test
    fun defaultMitVorhandenemPfad() {
        val source = Node()
        source.edge("location").edge("country").value = "France"

        val result = source.transformFrom("""
            .country = default(.location.country, "Germany")
        """.trimIndent())
        assertEquals("France", result.edge("country").value)
    }

    // --- 6. default mit fehlendem Pfad ---

    @Test
    fun defaultMitFehlendemPfad() {
        val source = Node()
        source.edge("location").edge("city").value = "Munich"

        val result = source.transformFrom("""
            .country = default(.location.country, "Germany")
        """.trimIndent())
        assertEquals("Germany", result.edge("country").value)
    }

    // --- 7. default mit Zahl und Boolean ---

    @Test
    fun defaultMitZahlUndBoolean() {
        val source = Node()

        val result = source.transformFrom("""
            .gates  = default(.gates, 0)
            .active = default(.active, true)
        """.trimIndent())
        assertEquals(0, result.edge("gates").value)
        assertEquals(true, result.edge("active").value)
    }

    // --- 8. bestehende Null-Skip-Semantik bleibt erhalten ---

    @Test
    fun bestehendeNullSkipSemantikBleibtErhalten() {
        val source = Node()
        source.edge("location").edge("city").value = "Munich"

        val result = source.transformFrom(".timezone = .location.timezone")
        assertFalse(result.hasEdge("timezone"))
    }

    // --- 9. required in Collection-Block ---

    @Test
    fun requiredInCollectionBlockSchlaegtFehl() {
        val source = Node()
        val a1 = source.edges("aircraft").add()
        a1.edge("type").value = "A320"
        val a2 = source.edges("aircraft").add()
        // a2 hat kein "type"

        assertFailsWith<IllegalStateException> {
            source.transformFrom("""
                .flights[*] from .aircraft[*] as aircraft {
                    .model = required(aircraft.type)
                }
            """.trimIndent())
        }
    }

    // --- 10. default in Collection-Block ---

    @Test
    fun defaultInCollectionBlock() {
        val source = Node()
        val a1 = source.edges("aircraft").add()
        a1.edge("type").value = "A320"
        a1.edge("airline").value = "Lufthansa"
        val a2 = source.edges("aircraft").add()
        a2.edge("type").value = "B737"
        // a2 hat keine "airline"

        val result = source.transformFrom("""
            .flights[*] from .aircraft[*] as aircraft {
                .model   = required(aircraft.type)
                .carrier = default(aircraft.airline, "unknown")
            }
        """.trimIndent())

        val flights = result.findChild("flights") as NodeCollection
        assertEquals("Lufthansa", flights.toList()[0].edge("carrier").value)
        assertEquals("unknown",   flights.toList()[1].edge("carrier").value)
    }

    // --- 11. optional in Collection-Block ---

    @Test
    fun optionalInCollectionBlock() {
        val source = Node()
        val a1 = source.edges("aircraft").add()
        a1.edge("type").value = "A320"
        a1.edge("registration").value = "D-ABCD"
        val a2 = source.edges("aircraft").add()
        a2.edge("type").value = "B737"
        // a2 hat keine "registration"

        val result = source.transformFrom("""
            .flights[*] from .aircraft[*] as aircraft {
                .model        = required(aircraft.type)
                .registration = optional(aircraft.registration)
            }
        """.trimIndent())

        val flights = result.findChild("flights") as NodeCollection
        assertEquals("D-ABCD", flights.toList()[0].edge("registration").value)
        assertFalse(flights.toList()[1].hasEdge("registration"))
    }

    // --- 12. required, default, optional in flatMap ---

    @Test
    fun guardsInFlatMap() {
        val source = Node()
        val o1 = source.edges("orders").add()
        o1.edge("orderNo").value = "A-100"
        val i1 = o1.edges("items").add()
        i1.edge("product").value = "Book"
        i1.edge("quantity").value = 3
        i1.edge("comment").value = "fragile"
        val i2 = o1.edges("items").add()
        i2.edge("product").value = "Pen"
        // i2 hat keine "quantity" und kein "comment"

        val result = source.transformFrom("""
            .orderLines[*] from .orders[*] as order flatMap .items[*] as item {
                .orderNo  = required(order.orderNo)
                .product  = required(item.product)
                .quantity = default(item.quantity, 1)
                .comment  = optional(item.comment)
            }
        """.trimIndent())

        val lines = result.findChild("orderLines") as NodeCollection
        assertEquals(2, lines.size())
        assertEquals("A-100", lines.toList()[0].edge("orderNo").value)
        assertEquals("Book",  lines.toList()[0].edge("product").value)
        assertEquals(3,       lines.toList()[0].edge("quantity").value)
        assertEquals("fragile", lines.toList()[0].edge("comment").value)

        assertEquals("Pen", lines.toList()[1].edge("product").value)
        assertEquals(1,     lines.toList()[1].edge("quantity").value)
        assertFalse(lines.toList()[1].hasEdge("comment"))
    }

    @Test
    fun requiredInFlatMapSchlaegtFehlBeiFehlendemFeld() {
        val source = Node()
        val o1 = source.edges("orders").add()
        o1.edge("orderNo").value = "A-100"
        val i1 = o1.edges("items").add()
        // i1 hat kein "product"

        assertFailsWith<IllegalStateException> {
            source.transformFrom("""
                .orderLines[*] from .orders[*] as order flatMap .items[*] as item {
                    .product = required(item.product)
                }
            """.trimIndent())
        }
    }

    // --- 13. root() in required ---

    @Test
    fun rootInRequiredMitVorhandenemPfad() {
        val source = Node()
        source.edge("iata").value = "MUC"
        source.edges("aircraft").add()

        val result = source.transformFrom("""
            .flights[*] from .aircraft[*] {
                .airportCode = required(root().iata)
            }
        """.trimIndent())
        val flights = result.findChild("flights") as NodeCollection
        assertEquals("MUC", flights.toList()[0].edge("airportCode").value)
    }

    @Test
    fun rootInRequiredMitFehlendemPfad() {
        val source = Node()
        source.edges("aircraft").add()
        // kein "iata" auf root

        assertFailsWith<IllegalStateException> {
            source.transformFrom("""
                .flights[*] from .aircraft[*] {
                    .airportCode = required(root().iata)
                }
            """.trimIndent())
        }
    }

    // --- 14. parent() in required ---

    @Test
    fun parentInRequiredMitVorhandenemPfad() {
        val source = Node()
        val a1 = source.edges("aircraft").add()
        a1.edge("type").value = "A320"
        val p1 = a1.edges("passengers").add()
        p1.edge("lastName").value = "Miller"

        val result = source.transformFrom("""
            .flights[*] from .aircraft[*] {
                .passengers[*] from .passengers[*] {
                    .aircraftType = required(parent().type)
                    .name         = required(.lastName)
                }
            }
        """.trimIndent())

        val flights = result.findChild("flights") as NodeCollection
        val passengers = flights.toList()[0].findChild("passengers") as NodeCollection
        assertEquals("A320",   passengers.toList()[0].edge("aircraftType").value)
        assertEquals("Miller", passengers.toList()[0].edge("name").value)
    }

    @Test
    fun parentInRequiredMitFehlendemPfadImParent() {
        val source = Node()
        val a1 = source.edges("aircraft").add()
        // a1 hat kein "type"
        val p1 = a1.edges("passengers").add()
        p1.edge("lastName").value = "Miller"

        assertFailsWith<IllegalStateException> {
            source.transformFrom("""
                .flights[*] from .aircraft[*] {
                    .passengers[*] from .passengers[*] {
                        .aircraftType = required(parent().type)
                        .name         = required(.lastName)
                    }
                }
            """.trimIndent())
        }
    }

    @Test
    fun parentOhneUmschliessendenScopeIstFehlerNichtMissing() {
        val source = Node()
        source.edge("type").value = "A320"

        assertFailsWith<IllegalStateException> {
            source.transformFrom(".x = required(parent().type)")
        }
    }

    // --- 15. Ungültiger Alias bleibt Fehler in optional ---

    @Test
    fun unbekannterAliasBleibtFehlerInOptional() {
        val source = Node()
        source.edge("name").value = "test"

        assertFailsWith<IllegalStateException> {
            source.transformFrom(".x = optional(unknownAlias.name)")
        }
    }

    // --- 16. Ungültiger Alias bleibt Fehler in default ---

    @Test
    fun unbekannterAliasBleibtFehlerInDefault() {
        val source = Node()
        source.edge("name").value = "test"

        assertFailsWith<IllegalStateException> {
            source.transformFrom(""".x = default(unknownAlias.name, "fallback")""")
        }
    }

    // --- 17. required um Funktionsaufruf ---

    @Test
    fun requiredUmFunktionsaufrufMitVorhandenenFeldern() {
        val source = Node()
        source.edge("firstName").value = "Jane"
        source.edge("lastName").value = "Doe"

        val result = source.transformFrom("""
            .label = required(concat(.firstName, " ", .lastName))
        """.trimIndent())
        assertEquals("Jane Doe", result.edge("label").value)
    }

    @Test
    fun requiredUmFunktionsaufrufMitFehlendemFeld() {
        val source = Node()
        source.edge("firstName").value = "Jane"
        // kein "lastName"

        assertFailsWith<IllegalStateException> {
            source.transformFrom("""
                .label = required(concat(.firstName, " ", .lastName))
            """.trimIndent())
        }
    }

    // --- 18. default um Funktionsaufruf ---

    @Test
    fun defaultUmFunktionsaufrufMitFehlendemFeld() {
        val source = Node()
        source.edge("firstName").value = "Jane"
        // kein "lastName"

        val result = source.transformFrom("""
            .label = default(concat(.firstName, " ", .lastName), "unknown")
        """.trimIndent())
        assertEquals("unknown", result.edge("label").value)
    }

    // --- 19. Parserfehler bei falscher Argumentanzahl ---

    @Test
    fun falscheArgumentanzahlBeiRequired() {
        val source = Node()
        assertFailsWith<IllegalStateException> {
            source.transformFrom(".x = required()")
        }
    }

    @Test
    fun falscheArgumentanzahlBeiOptional() {
        val source = Node()
        assertFailsWith<IllegalStateException> {
            source.transformFrom(".y = optional()")
        }
    }

    @Test
    fun falscheArgumentanzahlBeiDefaultZuWenig() {
        val source = Node()
        assertFailsWith<IllegalStateException> {
            source.transformFrom(".z = default(.a)")
        }
    }

    @Test
    fun falscheArgumentanzahlBeiDefaultZuViele() {
        val source = Node()
        assertFailsWith<IllegalStateException> {
            source.transformFrom(""".w = default(.a, "x", "y")""")
        }
    }

    // --- 20. User-Funktionen dürfen required/optional/default nicht überschreiben ---

    @Test
    fun userFunktionDarfRequiredNichtUeberschreiben() {
        val registry = FunctionRegistry.withBuiltins()
        assertFailsWith<IllegalStateException> {
            registry.register("required") { it }
        }
    }

    @Test
    fun userFunktionDarfOptionalNichtUeberschreiben() {
        val registry = FunctionRegistry.withBuiltins()
        assertFailsWith<IllegalStateException> {
            registry.registerMulti("optional") { it.firstOrNull() }
        }
    }

    @Test
    fun userFunktionDarfDefaultNichtUeberschreiben() {
        val registry = FunctionRegistry.withBuiltins()
        assertFailsWith<IllegalStateException> {
            registry.registerPredicate("default") { true }
        }
    }
}
