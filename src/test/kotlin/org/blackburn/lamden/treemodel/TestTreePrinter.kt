package org.blackburn.lamden.treemodel

import org.blackburn.lamden.example.AirportExample
import kotlin.test.Test

class TestTreePrinter {

    @Test
    fun drucktAusgangsbaum() {
        val airport = AirportExample.build()
        println("=== Ausgangsbaum ===")
        airport.printTree()
    }

    @Test
    fun drucktTeilbaeume() {
        val airport = AirportExample.build()

        println("=== edge(location) ===")
        airport.findChild("location").printTree()

        println()
        println("=== edges(aircraft)[0] ===")
        airport.edges("aircraft")[0].printTree()
    }
}
