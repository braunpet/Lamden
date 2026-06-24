package org.blackburn.lamden.example

import org.blackburn.lamden.treemodel.NodeCollection
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TestAirportExample {

    @Test
    fun grundstrukturStimmt() {
        val airport = AirportExample.build()

        assertEquals("Flughafen München International", airport.edge("name").value)
        assertEquals("MUC", airport.edge("iata").value)
        assertEquals(3, airport.edges("aircraft").size())
    }

    @Test
    fun jedesFlugzeugHatPassagiereUndGepaeck() {
        val airport = AirportExample.build()
        val aircraft = airport.edges("aircraft")

        for (i in 0 until aircraft.size()) {
            val a = aircraft[i]
            assertTrue(a.edges("passengers").size() > 0, "aircraft[$i] hat keine Passagiere")
            assertTrue(a.edges("luggage").size() > 0,    "aircraft[$i] hat kein Gepäck")
        }
    }

    @Test
    fun gesamtpassagierzahlUeberAlleFlugzeuge() {
        val airport = AirportExample.build()
        val aircraft = airport.edges("aircraft")

        val total = (0 until aircraft.size()).sumOf { aircraft[it].edges("passengers").size() }
        assertEquals(10, total)  // 3 + 3 + 4

        assertEquals("Müller", aircraft[0].edges("passengers")[0].edge("lastName").value)
    }

    @Test
    fun drittesMaschineHatFuenfGepaeckstuecke() {
        val airport = AirportExample.build()
        assertEquals(5, airport.edges("aircraft")[2].edges("luggage").size())
    }

    @Test
    fun statusKannDirektGeaendertWerden() {
        val airport = AirportExample.build()

        airport.edges("aircraft")[0].edge("status").value = "departed"

        assertEquals("departed", airport.edges("aircraft")[0].edge("status").value)
    }

    @Test
    fun passagierKannDirektHinzugefuegtWerden() {
        val airport = AirportExample.build()

        airport.edges("aircraft")[1].edges("passengers").add().also {
            it.edge("firstName").value  = "Kurt"
            it.edge("lastName").value   = "Meier"
            it.edge("seat").value       = "33A"
            it.edge("ticketClass").value = "Economy"
        }

        assertEquals(4, airport.edges("aircraft")[1].edges("passengers").size())
        assertEquals("Kurt", airport.edges("aircraft")[1].edges("passengers")[3].edge("firstName").value)
    }

    @Test
    fun gepaeckstueckKannDirektGeloeschtWerden() {
        val airport = AirportExample.build()

        airport.edges("aircraft")[0].edges("luggage").remove(0)

        assertEquals(2, airport.edges("aircraft")[0].edges("luggage").size())
        assertEquals("MUC-001235", airport.edges("aircraft")[0].edges("luggage")[0].edge("tag").value)
    }
}
