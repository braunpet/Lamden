package org.blackburn.lamden.treemodel

import org.blackburn.lamden.example.AirportExample
import org.blackburn.lamden.treemodel.CollectionMergeStrategy.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class TestTreeMerge {

    // --- Node-Merge ---

    @Test
    fun mergeNodesVereinigtKinder() {
        val a = Node().also { it.name = "location" }
        a.edge("city").value = "München"

        val b = Node().also { it.name = "location" }
        b.edge("timezone").value = "Europe/Berlin"

        val merged = a.mergeWith(b) as Node

        assertEquals("location",      merged.name)
        assertEquals("München",       merged.edge("city").value)
        assertEquals("Europe/Berlin", merged.edge("timezone").value)
    }

    @Test
    fun mergeBehältNurEineKopieBeiBeidenVorhandenenKindern() {
        val airport = AirportExample.build()

        val a = airport.findChild("location")!!
        val b = airport.findChild("location")!!

        val merged = a.mergeWith(b) as Node
        assertEquals(3, merged.allEdges().size)
    }

    @Test
    fun mergeWirftExceptionBeiWertkonflikt() {
        val a = Node().also { it.name = "status"; it.value = "boarding" }
        val b = Node().also { it.name = "status"; it.value = "departed" }

        assertFailsWith<IllegalArgumentException> { a.mergeWith(b) }
    }

    @Test
    fun mergeWirftExceptionBeiUnterschiedlichenNamen() {
        val a = Node().also { it.name = "city" }
        val b = Node().also { it.name = "country" }

        assertFailsWith<IllegalArgumentException> { a.mergeWith(b) }
    }

    // --- Auto (ID-basiert, da Nodes automatisch UUIDs bekommen) ---

    @Test
    fun mergeAutoIdBasiertVereinigtFelder() {
        val airport  = AirportExample.build()
        val aircraft = airport.findChild("aircraft") as NodeCollection

        // Zwei Projektionen: einmal nur "type", einmal nur "airline" — jeweils mit Original-ID
        val withType    = projectEdge(aircraft, "type")
        val withAirline = projectEdge(aircraft, "airline")

        val merged = withType.mergeWith(withAirline) as NodeCollection   // Auto = default

        assertEquals(3, merged.size())
        assertEquals("Boeing 737-800", merged.toList()[0].edge("type").value)
        assertEquals("Lufthansa",      merged.toList()[0].edge("airline").value)
        assertEquals("Airbus A320neo", merged.toList()[1].edge("type").value)
        assertEquals("Bayern Air",     merged.toList()[1].edge("airline").value)
    }

    @Test
    fun mergeAutoIdBasiertRobustBeiAndererReihenfolge() {
        val airport  = AirportExample.build()
        val aircraft = airport.findChild("aircraft") as NodeCollection

        val withType    = projectEdge(aircraft, "type")
        val withAirline = projectEdge(aircraft, "airline")

        val reversed = NodeCollection().also { it.name = "aircraft" }
        withAirline.toList().reversed().forEach { reversed.addNode(it.deepCopy() as Node) }

        val merged = withType.mergeWith(reversed) as NodeCollection

        assertEquals(3, merged.size())
        assertEquals("Boeing 737-800", merged.toList()[0].edge("type").value)
        assertEquals("Lufthansa",      merged.toList()[0].edge("airline").value)
    }

    // --- ByIndex ---

    @Test
    fun mergeByIndexAlsFallback() {
        val a = NodeCollection().also { it.name = "items" }
        val b = NodeCollection().also { it.name = "items" }

        a.add().also { it.id = null; it.edge("x").value = 1 }
        a.add().also { it.id = null; it.edge("x").value = 2 }
        b.add().also { it.id = null; it.edge("y").value = "A" }
        b.add().also { it.id = null; it.edge("y").value = "B" }

        val merged = a.mergeWith(b, ByIndex) as NodeCollection

        assertEquals(2, merged.size())
        assertEquals(1,   merged.toList()[0].edge("x").value)
        assertEquals("A", merged.toList()[0].edge("y").value)
        assertEquals(2,   merged.toList()[1].edge("x").value)
        assertEquals("B", merged.toList()[1].edge("y").value)
    }

    // --- Concat ---

    @Test
    fun mergeConcatHängtElemeneteHintereinander() {
        val airport  = AirportExample.build()
        val aircraft = airport.findChild("aircraft") as NodeCollection

        val merged = aircraft.mergeWith(aircraft, Concat) as NodeCollection

        assertEquals(6, merged.size())
    }

    @Test
    fun mergeConcatBehältAlleElementeBeider() {
        val a = NodeCollection().also { it.name = "tags" }
        a.add().also { it.edge("value").value = "alpha" }
        a.add().also { it.edge("value").value = "beta" }

        val b = NodeCollection().also { it.name = "tags" }
        b.add().also { it.edge("value").value = "gamma" }

        val merged = a.mergeWith(b, Concat) as NodeCollection

        assertEquals(3, merged.size())
        assertEquals("alpha", merged.toList()[0].edge("value").value)
        assertEquals("beta",  merged.toList()[1].edge("value").value)
        assertEquals("gamma", merged.toList()[2].edge("value").value)
    }

    // --- Mehrebenen-Strategie ---

    @Test
    fun mergeVerschiedeneStrategienJeEbene() {
        val airport  = AirportExample.build()
        val aircraft = airport.findChild("aircraft") as NodeCollection

        // Projektion: jedes Flugzeug behält nur seine "passengers"-Collection, ID bleibt erhalten
        val a = projectChildCollection(aircraft, "passengers")
        val b = projectChildCollection(aircraft, "passengers")

        // Ebene 0 (aircraft): Auto → per ID matchen
        // Ebene 1 (passengers): Concat → Passagierlisten anhängen
        val merged = a.mergeWith(b, Auto, Concat) as NodeCollection

        // 3 Flugzeuge (Auto, ID-basiert)
        assertEquals(3, merged.size())

        // aircraft[0] hatte 3 Passagiere → nach Concat 6
        val passengers0 = merged.toList()[0].findChild("passengers") as NodeCollection
        assertEquals(6, passengers0.size())

        // aircraft[2] hatte 4 Passagiere → nach Concat 8
        val passengers2 = merged.toList()[2].findChild("passengers") as NodeCollection
        assertEquals(8, passengers2.size())
    }

    @Test
    fun mergeLetzteStrategieWirdWiederholt() {
        val a = NodeCollection().also { it.name = "outer" }
        val inner1 = NodeCollection().also { it.name = "inner" }
        inner1.add().also { it.edge("v").value = "a1" }
        a.add().also { it.addChild(inner1) }

        val b = NodeCollection().also { it.name = "outer" }
        val inner2 = NodeCollection().also { it.name = "inner" }
        inner2.add().also { it.edge("v").value = "b1" }
        b.add().also { it.addChild(inner2) }

        // Nur Concat angegeben → gilt für Ebene 0 UND Ebene 1
        val merged = a.mergeWith(b, Concat) as NodeCollection
        assertEquals(2, merged.size())  // outer: Concat → 1 + 1 = 2
    }

    // --- ByKey ---

    @Test
    fun mergeByKeyMatchtNachGemeinsamenFeld() {
        val a = NodeCollection().also { it.name = "items" }
        a.add().also { it.edge("code").value = "A1"; it.edge("price").value = 10 }
        a.add().also { it.edge("code").value = "B2"; it.edge("price").value = 20 }

        val b = NodeCollection().also { it.name = "items" }
        b.add().also { it.edge("code").value = "B2"; it.edge("label").value = "Beta" }
        b.add().also { it.edge("code").value = "A1"; it.edge("label").value = "Alpha" }

        val merged = a.mergeWith(b, ByKey { it.edge("code").value }) as NodeCollection

        assertEquals(2, merged.size())
        assertEquals("A1",    merged.toList()[0].edge("code").value)
        assertEquals(10,      merged.toList()[0].edge("price").value)
        assertEquals("Alpha", merged.toList()[0].edge("label").value)
        assertEquals("B2",    merged.toList()[1].edge("code").value)
        assertEquals(20,      merged.toList()[1].edge("price").value)
        assertEquals("Beta",  merged.toList()[1].edge("label").value)
    }

    // --- Hilfsfunktionen ---

    /** Erzeugt eine Projektion: Collection mit denselben IDs, aber nur dem benannten Leaf-Edge. */
    private fun projectEdge(source: NodeCollection, edgeName: String): NodeCollection {
        val result = NodeCollection().also { it.name = source.name }
        source.toList().forEach { node ->
            val projected = Node().also { it.id = node.id }
            projected.addChild(node.findChild(edgeName)!!.deepCopy())
            result.addNode(projected)
        }
        return result
    }

    /** Erzeugt eine Projektion: Collection mit denselben IDs, aber nur der benannten Kind-Collection. */
    private fun projectChildCollection(source: NodeCollection, childName: String): NodeCollection {
        val result = NodeCollection().also { it.name = source.name }
        source.toList().forEach { node ->
            val projected = Node().also { it.id = node.id }
            node.findChild(childName)?.let { projected.addChild(it.deepCopy()) }
            result.addNode(projected)
        }
        return result
    }
}
