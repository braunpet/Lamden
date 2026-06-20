package org.blackburn.lamden.treemodel

import org.blackburn.lamden.example.AirportExample
import org.blackburn.lamden.optics.Lens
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

        val a = Lens.edge("location").get(airport)!!
        val b = Lens.edge("location").get(airport)!!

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
        val airport = AirportExample.build()

        val withType    = Lens.edges("aircraft").edge("type").get(airport)!!
        val withAirline = Lens.edges("aircraft").edge("airline").get(airport)!!

        val merged = withType.mergeWith(withAirline) as NodeCollection  // Auto = default

        assertEquals(3, merged.size())
        assertEquals("Boeing 737-800", merged.toList()[0].edge("type").value)
        assertEquals("Lufthansa",      merged.toList()[0].edge("airline").value)
        assertEquals("Airbus A320neo", merged.toList()[1].edge("type").value)
        assertEquals("Bayern Air",     merged.toList()[1].edge("airline").value)
    }

    @Test
    fun mergeAutoIdBasiertRobustBeiAndererReihenfolge() {
        val airport = AirportExample.build()

        val withType    = Lens.edges("aircraft").edge("type").get(airport)!! as NodeCollection
        val withAirline = Lens.edges("aircraft").edge("airline").get(airport)!! as NodeCollection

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
        val airport = AirportExample.build()

        val first  = Lens.edges("aircraft").get(airport)!!  // 3 Flugzeuge
        val second = Lens.edges("aircraft").get(airport)!!  // nochmal 3

        val merged = first.mergeWith(second, Concat) as NodeCollection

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
}
