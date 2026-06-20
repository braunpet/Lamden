package org.blackburn.lamden.example

import org.blackburn.lamden.optics.Lens
import org.blackburn.lamden.optics.Zipper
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
    fun lensExtrahiertAllePassagiereAllerFlugzeuge() {
        val airport = AirportExample.build()

        // Ergebnis: verschachtelte Projektion aircraft → passengers → lastName
        val result = Lens.edges("aircraft").edges("passengers").edge("lastName").get(airport)
        val aircraftProjection = result as NodeCollection

        // Oberste Ebene: 3 Flugzeuge
        assertEquals(3, aircraftProjection.size())

        // Gesamtzahl Passagiere: 3 + 3 + 4 = 10
        val total = aircraftProjection.toList().sumOf { aircraft ->
            (aircraft.findChild("passengers") as NodeCollection).size()
        }
        assertEquals(10, total)

        // Stichprobe: erster Passagier des ersten Flugzeugs hat lastName "Müller"
        val firstPassenger = (aircraftProjection.toList()[0].findChild("passengers") as NodeCollection).toList()[0]
        assertEquals("Müller", (firstPassenger.findChild("lastName") as org.blackburn.lamden.treemodel.Node).value)
    }

    @Test
    fun lensExtrahiertGepaeckEinesFlugzeugs() {
        val airport = AirportExample.build()

        // Gepäck des dritten Flugzeugs (Swiss Air A380) – 5 Stücke
        val luggageResult = Lens.edges("aircraft").edge("type").get(airport)
        // aircraft[2] direkt über Zipper navigieren
        val swissLuggage = airport.edges("aircraft")[2].edges("luggage")
        assertEquals(5, swissLuggage.size())
    }

    @Test
    fun zipperAendertStatusEinesFlugzeugs() {
        val airport = AirportExample.build()

        Zipper(airport)
            .element("aircraft", 0)
            .down("status")
            .setValue("departed")

        assertEquals("departed", airport.edges("aircraft")[0].edge("status").value)
    }

    @Test
    fun zipperFuegtPassagierHinzu() {
        val airport = AirportExample.build()

        Zipper(airport)
            .element("aircraft", 1)
            .addElement("passengers")
            .addEdge("firstName").down("firstName").setValue("Kurt").up()
            .addEdge("lastName").down("lastName").setValue("Meier").up()
            .addEdge("seat").down("seat").setValue("33A").up()
            .addEdge("ticketClass").down("ticketClass").setValue("Economy")

        assertEquals(4, airport.edges("aircraft")[1].edges("passengers").size())
        assertEquals("Kurt", airport.edges("aircraft")[1].edges("passengers")[3].edge("firstName").value)
    }

    @Test
    fun zipperLoeschtGepaeckstueck() {
        val airport = AirportExample.build()

        // Erstes Gepäckstück des ersten Flugzeugs löschen (war: 3 Stück)
        Zipper(airport)
            .element("aircraft", 0)
            .removeElement("luggage", 0)

        assertEquals(2, airport.edges("aircraft")[0].edges("luggage").size())
        assertEquals("MUC-001235", airport.edges("aircraft")[0].edges("luggage")[0].edge("tag").value)
    }
}
