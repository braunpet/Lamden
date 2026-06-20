package org.blackburn.lamden.treemodel

import org.blackburn.lamden.example.AirportExample
import org.blackburn.lamden.optics.Lens
import kotlin.test.Test

class TestTreePrinter {

    @Test
    fun drucktAusgangsbaum() {
        val airport = AirportExample.build()
        println("=== Ausgangsbaum ===")
        airport.printTree()
    }

    @Test
    fun drucktExtrahiertenTeilbaum() {
        val airport = AirportExample.build()

        println("=== Lens: edges(aircraft).edge(type) ===")
        Lens.edges("aircraft").edge("type").get(airport).printTree()

        println()
        println("=== Lens: edge(location) ===")
        Lens.edge("location").get(airport).printTree()

        println()
        println("=== Lens: edges(aircraft).edges(passengers).edge(lastName) ===")
        Lens.edges("aircraft").edges("passengers").edge("lastName").get(airport).printTree()
    }
}
