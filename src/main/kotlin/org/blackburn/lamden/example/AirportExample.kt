package org.blackburn.lamden.example

import org.blackburn.lamden.treemodel.Node

object AirportExample {

    fun build(): Node {
        val root = Node()

        root.edge("name").value = "Flughafen München International"
        root.edge("iata").value = "MUC"
        root.edge("gates").value = 208
        root.edge("location").also { loc ->
            loc.edge("city").value = "München"
            loc.edge("country").value = "Deutschland"
            loc.edge("timezone").value = "Europe/Berlin"
        }

        // --- Flugzeug 1: Lufthansa Boeing 737-800 (boarding) ---
        root.edges("aircraft").add().also { a ->
            a.edge("registration").value = "D-ABCD"
            a.edge("type").value = "Boeing 737-800"
            a.edge("airline").value = "Lufthansa"
            a.edge("gate").value = "G21"
            a.edge("status").value = "boarding"

            a.edges("passengers").add().also { p ->
                p.edge("firstName").value = "Alice"
                p.edge("lastName").value = "Müller"
                p.edge("seat").value = "12A"
                p.edge("ticketClass").value = "Economy"
                p.edge("passport").value = "DE-12345678"
            }
            a.edges("passengers").add().also { p ->
                p.edge("firstName").value = "Bob"
                p.edge("lastName").value = "Schmidt"
                p.edge("seat").value = "1C"
                p.edge("ticketClass").value = "Business"
                p.edge("passport").value = "DE-87654321"
            }
            a.edges("passengers").add().also { p ->
                p.edge("firstName").value = "Clara"
                p.edge("lastName").value = "Weber"
                p.edge("seat").value = "14B"
                p.edge("ticketClass").value = "Economy"
                p.edge("passport").value = "AT-99887766"
            }

            a.edges("luggage").add().also { l ->
                l.edge("tag").value = "MUC-001234"
                l.edge("weight").value = 23.5
                l.edge("owner").value = "Alice Müller"
            }
            a.edges("luggage").add().also { l ->
                l.edge("tag").value = "MUC-001235"
                l.edge("weight").value = 8.2
                l.edge("owner").value = "Alice Müller"
            }
            a.edges("luggage").add().also { l ->
                l.edge("tag").value = "MUC-001236"
                l.edge("weight").value = 15.0
                l.edge("owner").value = "Bob Schmidt"
            }
        }

        // --- Flugzeug 2: Bayern Air Airbus A320neo (departed) ---
        root.edges("aircraft").add().also { a ->
            a.edge("registration").value = "D-WXYZ"
            a.edge("type").value = "Airbus A320neo"
            a.edge("airline").value = "Bayern Air"
            a.edge("gate").value = "B07"
            a.edge("status").value = "departed"

            a.edges("passengers").add().also { p ->
                p.edge("firstName").value = "Dieter"
                p.edge("lastName").value = "Huber"
                p.edge("seat").value = "22F"
                p.edge("ticketClass").value = "Economy"
                p.edge("passport").value = "DE-11223344"
            }
            a.edges("passengers").add().also { p ->
                p.edge("firstName").value = "Emma"
                p.edge("lastName").value = "Fischer"
                p.edge("seat").value = "3A"
                p.edge("ticketClass").value = "Business"
                p.edge("passport").value = "DE-55667788"
            }
            a.edges("passengers").add().also { p ->
                p.edge("firstName").value = "Felix"
                p.edge("lastName").value = "Braun"
                p.edge("seat").value = "22D"
                p.edge("ticketClass").value = "Economy"
                p.edge("passport").value = "DE-66778899"
            }

            a.edges("luggage").add().also { l ->
                l.edge("tag").value = "MUC-002100"
                l.edge("weight").value = 18.3
                l.edge("owner").value = "Dieter Huber"
            }
            a.edges("luggage").add().also { l ->
                l.edge("tag").value = "MUC-002101"
                l.edge("weight").value = 22.0
                l.edge("owner").value = "Emma Fischer"
            }
            a.edges("luggage").add().also { l ->
                l.edge("tag").value = "MUC-002102"
                l.edge("weight").value = 6.5
                l.edge("owner").value = "Emma Fischer"
            }
            a.edges("luggage").add().also { l ->
                l.edge("tag").value = "MUC-002103"
                l.edge("weight").value = 9.1
                l.edge("owner").value = "Felix Braun"
            }
        }

        // --- Flugzeug 3: Swiss Air Airbus A380-800 (landed) ---
        root.edges("aircraft").add().also { a ->
            a.edge("registration").value = "HB-JME"
            a.edge("type").value = "Airbus A380-800"
            a.edge("airline").value = "Swiss Air"
            a.edge("gate").value = "H42"
            a.edge("status").value = "landed"

            a.edges("passengers").add().also { p ->
                p.edge("firstName").value = "Greta"
                p.edge("lastName").value = "Bauer"
                p.edge("seat").value = "2B"
                p.edge("ticketClass").value = "First"
                p.edge("passport").value = "DE-77889900"
            }
            a.edges("passengers").add().also { p ->
                p.edge("firstName").value = "Hans"
                p.edge("lastName").value = "Koch"
                p.edge("seat").value = "46A"
                p.edge("ticketClass").value = "Economy"
                p.edge("passport").value = "DE-44556677"
            }
            a.edges("passengers").add().also { p ->
                p.edge("firstName").value = "Irene"
                p.edge("lastName").value = "Wolf"
                p.edge("seat").value = "46B"
                p.edge("ticketClass").value = "Economy"
                p.edge("passport").value = "CH-33221144"
            }
            a.edges("passengers").add().also { p ->
                p.edge("firstName").value = "Jan"
                p.edge("lastName").value = "Richter"
                p.edge("seat").value = "12C"
                p.edge("ticketClass").value = "Business"
                p.edge("passport").value = "DE-22334455"
            }

            a.edges("luggage").add().also { l ->
                l.edge("tag").value = "MUC-003300"
                l.edge("weight").value = 32.0
                l.edge("owner").value = "Greta Bauer"
            }
            a.edges("luggage").add().also { l ->
                l.edge("tag").value = "MUC-003301"
                l.edge("weight").value = 12.5
                l.edge("owner").value = "Greta Bauer"
            }
            a.edges("luggage").add().also { l ->
                l.edge("tag").value = "MUC-003302"
                l.edge("weight").value = 19.8
                l.edge("owner").value = "Hans Koch"
            }
            a.edges("luggage").add().also { l ->
                l.edge("tag").value = "MUC-003303"
                l.edge("weight").value = 28.1
                l.edge("owner").value = "Irene Wolf"
            }
            a.edges("luggage").add().also { l ->
                l.edge("tag").value = "MUC-003304"
                l.edge("weight").value = 7.4
                l.edge("owner").value = "Jan Richter"
            }
        }

        return root
    }
}
