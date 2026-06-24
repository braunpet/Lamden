package org.blackburn.lamden.transform

import org.blackburn.lamden.example.AirportExample
import org.blackburn.lamden.treemodel.CollectionMergeStrategy.ByKey
import org.blackburn.lamden.treemodel.Node
import org.blackburn.lamden.treemodel.NodeCollection
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TestTransform {

    private val airport = AirportExample.build()

    // --- Grundfälle ---

    @Test
    fun umbenennenKopiertWertMitAnderemNamen() {
        val result = airport.transform {
            edge("code") from edge("iata")
        }
        assertEquals("MUC", result.edge("code").value)
        assertFalse(result.hasEdge("iata"))
    }

    @Test
    fun whitelistSemantikNurExpliziteFelder() {
        val result = airport.transform {
            edge("code") from edge("iata")
        }
        assertFalse(result.hasEdge("name"))
        assertFalse(result.hasEdge("gates"))
    }

    @Test
    fun einfacheKopieOhneUmbenennung() {
        val result = airport.transform {
            edge("name") from edge("name")
            edge("iata") from edge("iata")
        }
        assertEquals("Flughafen München International", result.edge("name").value)
        assertEquals("MUC", result.edge("iata").value)
    }

    // --- Level-Flatten ---

    @Test
    fun levelFlattenEntferntZwischenebene() {
        val result = airport.transform {
            edge("stadt")    from edge("location") / edge("city")
            edge("zeitzone") from edge("location") / edge("timezone")
        }
        assertEquals("München",       result.edge("stadt").value)
        assertEquals("Europe/Berlin", result.edge("zeitzone").value)
        assertFalse(result.hasEdge("location"))
    }

    // --- Level-Insert ---

    @Test
    fun levelInsertFuegtZwischenebeneEin() {
        val result = airport.transform {
            edge("geo") / edge("stadt") from edge("location") / edge("city")
            edge("geo") / edge("land")  from edge("location") / edge("country")
        }
        assertEquals("München",     result.edge("geo").edge("stadt").value)
        assertEquals("Deutschland", result.edge("geo").edge("land").value)
        assertFalse(result.hasEdge("location"))
    }

    // --- Wert-Transformation mit then ---

    @Test
    fun thenTransformiertLeafWert() {
        val result = airport.transform {
            edge("code") from edge("iata") then { (it as String).lowercase() }
        }
        assertEquals("muc", result.edge("code").value)
    }

    @Test
    fun thenPipelineKomponieertTransformationen() {
        val result = airport.transform {
            edge("code") from edge("iata") then { (it as String).lowercase() } then { "[$it]" }
        }
        assertEquals("[muc]", result.edge("code").value)
    }

    // --- Collections mit Sub-Regeln ---

    @Test
    fun collectionMitSubRegelnErzeugtTransformierteElemente() {
        val result = airport.transform {
            edges("flüge").from(edges("aircraft")) {
                edge("modell")   from edge("type")
                edge("carrier")  from edge("airline")
            }
        }
        val flüge = result.findChild("flüge") as NodeCollection
        assertEquals(3, flüge.size())
        assertEquals("Boeing 737-800", flüge.toList()[0].edge("modell").value)
        assertEquals("Lufthansa",      flüge.toList()[0].edge("carrier").value)
        assertFalse(flüge.toList()[0].hasEdge("type"))
    }

    @Test
    fun collectionSubRegelnMitWertTransformation() {
        val result = airport.transform {
            edges("flüge").from(edges("aircraft")) {
                edge("statusKürzel") from edge("status") then {
                    when (it) { "boarding" -> "B"; "departed" -> "D"; else -> "?" }
                }
            }
        }
        val flüge = result.findChild("flüge") as NodeCollection
        assertEquals("B", flüge.toList()[0].edge("statusKürzel").value)
        assertEquals("D", flüge.toList()[1].edge("statusKürzel").value)
        assertEquals("?", flüge.toList()[2].edge("statusKürzel").value)
    }

    // --- Filter mit where ---

    @Test
    fun whereFiltertCollectionElemente() {
        val result = airport.transform {
            edges("boardingFlüge").from(edges("aircraft") where { it.edge("status").value == "boarding" }) {
                edge("typ") from edge("type")
            }
        }
        val boardingFlüge = result.findChild("boardingFlüge") as NodeCollection
        assertEquals(1, boardingFlüge.size())
        assertEquals("Boeing 737-800", boardingFlüge.toList()[0].edge("typ").value)
    }

    @Test
    fun wherePassiertAlleElementeWennPredikatImmerTrue() {
        val result = airport.transform {
            edges("alle").from(edges("aircraft") where { true }) {
                edge("name") from edge("type")
            }
        }
        assertEquals(3, (result.findChild("alle") as NodeCollection).size())
    }

    @Test
    fun whereLiefertLeereCollectionWennPredikatImmerFalse() {
        val result = airport.transform {
            edges("nichts").from(edges("aircraft") where { false }) {
                edge("name") from edge("type")
            }
        }
        assertEquals(0, (result.findChild("nichts") as NodeCollection).size())
    }

    // --- Verschachtelte Collections ---

    @Test
    fun verschachtelteCollectionsMitFilter() {
        val result = airport.transform {
            edges("flüge").from(edges("aircraft")) {
                edge("typ") from edge("type")
                edges("businessPassagiere").from(edges("passengers") where {
                    it.edge("ticketClass").value == "Business"
                }) {
                    edge("name") from edge("lastName")
                    edge("sitz") from edge("seat")
                }
            }
        }
        val flüge = result.findChild("flüge") as NodeCollection
        assertEquals(3, flüge.size())

        val bp0 = flüge.toList()[0].findChild("businessPassagiere") as NodeCollection
        assertEquals(1, bp0.size())  // nur Bob Schmidt (Business)
        assertEquals("Schmidt", bp0.toList()[0].edge("name").value)
        assertEquals("1C",      bp0.toList()[0].edge("sitz").value)
        assertFalse(bp0.toList()[0].hasEdge("ticketClass"))

        val bp1 = flüge.toList()[1].findChild("businessPassagiere") as NodeCollection
        assertEquals(1, bp1.size())  // nur Emma Fischer (Business)
        assertEquals("Fischer", bp1.toList()[0].edge("name").value)
    }

    // --- Kombinierte Quellen mit + ---

    @Test
    fun plusKombiniertZweiCollectionsPerConcat() {
        val source = Node().also {
            it.edges("liste1").add().also { n -> n.edge("x").value = "a" }
            it.edges("liste2").add().also { n -> n.edge("x").value = "b" }
            it.edges("liste2").add().also { n -> n.edge("x").value = "c" }
        }
        val result = source.transform {
            edges("kombiniert").from(edges("liste1") + edges("liste2")) {
                edge("x") from edge("x")
            }
        }
        val kombiniert = result.findChild("kombiniert") as NodeCollection
        assertEquals(3, kombiniert.size())
        assertEquals("a", kombiniert.toList()[0].edge("x").value)
        assertEquals("b", kombiniert.toList()[1].edge("x").value)
        assertEquals("c", kombiniert.toList()[2].edge("x").value)
    }

    @Test
    fun plusMitDreiCollections() {
        val source = Node().also {
            it.edges("a").add().also { n -> n.edge("v").value = 1 }
            it.edges("b").add().also { n -> n.edge("v").value = 2 }
            it.edges("c").add().also { n -> n.edge("v").value = 3 }
        }
        val result = source.transform {
            edges("alle").from(edges("a") + edges("b") + edges("c")) {
                edge("v") from edge("v")
            }
        }
        assertEquals(3, (result.findChild("alle") as NodeCollection).size())
    }

    // --- Node-Transformation mit apply ---

    @Test
    fun applyTransformiertQuellknoten() {
        val result = airport.transform {
            edge("städteInfo") from edge("location") apply { node ->
                Node().also {
                    it.edge("ort").value = node.edge("city").value
                }
            }
        }
        assertEquals("München", result.edge("städteInfo").edge("ort").value)
    }

    // --- Literale ---

    @Test
    fun literalStringWirdDirektGeschrieben() {
        val result = airport.transform {
            edge("kind") from "ENUM_CLASS"
        }
        assertEquals("ENUM_CLASS", result.edge("kind").value)
    }

    @Test
    fun literalZahlUndBooleanWerdenGeschrieben() {
        val result = airport.transform {
            edge("version") from 2
            edge("aktiv")   from true
        }
        assertEquals(2,    result.edge("version").value)
        assertEquals(true, result.edge("aktiv").value)
    }

    @Test
    fun literalInCollectionBlock() {
        val result = airport.transform {
            edges("flüge").from(edges("aircraft")) {
                edge("modell")  from edge("type")
                edge("version") from "v2"
                edge("aktiv")   from true
            }
        }
        val flüge = result.findChild("flüge") as NodeCollection
        assertEquals("Boeing 737-800", flüge.toList()[0].edge("modell").value)
        assertEquals("v2",             flüge.toList()[0].edge("version").value)
        assertEquals(true,             flüge.toList()[0].edge("aktiv").value)
    }

    // --- Mehrstellige Funktionen ---

    @Test
    fun multiVerbindetZweiQuellfelderZuEinemWert() {
        val source = Node().also {
            it.edge("firstName").value = "Alice"
            it.edge("lastName").value  = "Müller"
        }
        val result = source.transform {
            edge("fullName") from multi(edge("firstName"), edge("lastName")) { args ->
                "${args[0]} ${args[1]}"
            }
        }
        assertEquals("Alice Müller", result.edge("fullName").value)
    }

    @Test
    fun multiInCollectionBlock() {
        val result = airport.transform {
            edges("flüge").from(edges("aircraft")) {
                edge("info") from multi(edge("airline"), edge("type")) { args ->
                    "${args[0]}: ${args[1]}"
                }
            }
        }
        val flüge = result.findChild("flüge") as NodeCollection
        assertEquals("Lufthansa: Boeing 737-800", flüge.toList()[0].edge("info").value)
    }

    // --- appendFrom ---

    @Test
    fun appendFromHaengtAnVorhandeneCollectionAn() {
        val source = Node().also {
            it.edges("gruppe1").add().also { n -> n.edge("name").value = "Alice" }
            it.edges("gruppe2").add().also { n -> n.edge("name").value = "Bob" }
            it.edges("gruppe2").add().also { n -> n.edge("name").value = "Carol" }
        }
        val result = source.transform {
            edges("alle").from(edges("gruppe1")) {
                edge("name") from edge("name")
            }
            edges("alle").appendFrom(edges("gruppe2")) {
                edge("name") from edge("name")
            }
        }
        val alle = result.findChild("alle") as NodeCollection
        assertEquals(3, alle.size())
        assertEquals("Alice", alle.toList()[0].edge("name").value)
        assertEquals("Bob",   alle.toList()[1].edge("name").value)
        assertEquals("Carol", alle.toList()[2].edge("name").value)
    }

    @Test
    fun appendFromMitDreiQuellenBehältReihenfolge() {
        val source = Node().also {
            it.edges("req").add().also { n -> n.edge("name").value = "a" }
            it.edges("mid").add().also { n -> n.edge("name").value = "b" }
            it.edges("opt").add().also { n -> n.edge("name").value = "c" }
        }
        val result = source.transform {
            edges("params").from(edges("req")) { edge("name") from edge("name") }
            edges("params").appendFrom(edges("mid")) { edge("name") from edge("name") }
            edges("params").appendFrom(edges("opt")) {
                edge("name")    from edge("name")
                edge("version") from "v1"
            }
        }
        val params = result.findChild("params") as NodeCollection
        assertEquals(3, params.size())
        assertEquals("a",  params.toList()[0].edge("name").value)
        assertEquals("b",  params.toList()[1].edge("name").value)
        assertEquals("c",  params.toList()[2].edge("name").value)
        assertEquals("v1", params.toList()[2].edge("version").value)
    }

    // --- Quellname nicht vorhanden ---

    @Test
    fun fehlenderQuellpfadWirdIgnoriert() {
        val result = airport.transform {
            edge("vorhanden") from edge("iata")
            edge("nichtda")   from edge("gibtsNicht")
        }
        assertEquals("MUC", result.edge("vorhanden").value)
        assertFalse(result.hasEdge("nichtda"))
    }

    // --- Root-Name erhalten ---

    @Test
    fun ergebnisBehältNameDesQuellknotens() {
        val airport2 = Node().also { it.name = "airport" }
        airport2.edge("iata").value = "MUC"
        val result = airport2.transform { edge("code") from edge("iata") }
        assertEquals("airport", result.name)
    }

    // --- Vollständiges Beispiel aus dem Plan ---

    @Test
    fun vollständigesBeispielAusdemPlan() {
        val result = airport.transform {
            edge("code")  from edge("iata")
            edge("stadt") from edge("location") / edge("city")

            edges("flüge").from(edges("aircraft")) {
                edge("modell")     from edge("type")
                edge("carrier")    from edge("airline")
                edge("statusCode") from edge("status") then {
                    when (it) { "boarding" -> "B"; "departed" -> "D"; else -> "?" }
                }
                edge("details") / edge("tor")      from edge("gate")
                edge("details") / edge("kennung")  from edge("registration")

                edges("passagiere").from(edges("passengers") where {
                    it.edge("ticketClass").value == "Business"
                }) {
                    edge("name") from edge("lastName")
                    edge("sitz") from edge("seat")
                }
            }
        }

        assertEquals("MUC", result.edge("code").value)
        assertEquals("München", result.edge("stadt").value)
        assertFalse(result.hasEdge("iata"))
        assertFalse(result.hasEdge("location"))

        val flüge = result.findChild("flüge") as NodeCollection
        assertEquals(3, flüge.size())

        val flug0 = flüge.toList()[0]
        assertEquals("Boeing 737-800", flug0.edge("modell").value)
        assertEquals("Lufthansa",      flug0.edge("carrier").value)
        assertEquals("B",              flug0.edge("statusCode").value)
        assertEquals("G21",            flug0.edge("details").edge("tor").value)
        assertEquals("D-ABCD",         flug0.edge("details").edge("kennung").value)
        assertFalse(flug0.hasEdge("type"))
        assertFalse(flug0.hasEdge("status"))

        val pass0 = flug0.findChild("passagiere") as NodeCollection
        assertEquals(1, pass0.size())  // nur Bob Schmidt (Business)
        assertEquals("Schmidt", pass0.toList()[0].edge("name").value)
        assertEquals("1C",      pass0.toList()[0].edge("sitz").value)
        assertFalse(pass0.toList()[0].hasEdge("firstName"))
        assertFalse(pass0.toList()[0].hasEdge("passport"))
    }
}
