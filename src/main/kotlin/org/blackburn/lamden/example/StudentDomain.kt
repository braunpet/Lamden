package org.blackburn.lamden.example

import org.blackburn.lamden.treemodel.Node

object StudentDomain {

    fun build(): Node {
        val root = Node()
        root.edge("name").value = "Partnerhochschulen und Incoming-Studenten"
        root.edge("boundedContext").value = "Exchange Office"

        buildEnumerations(root)
        buildValueObjects(root)
        buildBusinessObjects(root)

        return root
    }

    // -------------------------------------------------------------------------
    // Enumerations
    // -------------------------------------------------------------------------

    private fun buildEnumerations(root: Node) {
        root.edges("enumerations").add().also { e ->
            e.edge("name").value = "StudentStatus"
            e.edge("description").value = "Aktueller Status eines Incoming-Studenten im Bewerbungs- und Studienprozess"
            for (lit in listOf("BEWORBEN", "ZUGELASSEN", "EINGESCHRIEBEN", "AKTIV", "ABGESCHLOSSEN", "ABGEBROCHEN")) {
                e.edges("literals").add().also { it.edge("name").value = lit }
            }
        }

        root.edges("enumerations").add().also { e ->
            e.edge("name").value = "KursBereich"
            e.edge("description").value = "Fachbereich, dem ein Kurs zugeordnet ist"
            for (lit in listOf("WIRTSCHAFT", "INFORMATIK", "NATURWISSENSCHAFT", "SOZIALWISSENSCHAFT", "SPRACHEN")) {
                e.edges("literals").add().also { it.edge("name").value = lit }
            }
        }

        root.edges("enumerations").add().also { e ->
            e.edge("name").value = "WahlStatus"
            e.edge("description").value = "Status einer einzelnen Kurswahlentscheidung"
            for (lit in listOf("VORGEMERKT", "BESTAETIGT", "ABGELEHNT", "ZURUECKGEZOGEN")) {
                e.edges("literals").add().also { it.edge("name").value = lit }
            }
        }
    }

    // -------------------------------------------------------------------------
    // Value Objects
    // -------------------------------------------------------------------------

    private fun buildValueObjects(root: Node) {
        root.edges("valueObjects").add().also { vo ->
            vo.edge("name").value = "Adresse"
            vo.edge("description").value = "Physische Anschrift einer Hochschule"

            vo.edges("attributes").add().also { a ->
                a.edge("name").value = "strasse"
                a.edge("description").value = "Straße und Hausnummer"
                a.edge("required").value = true
                a.edge("mutable").value = true
                a.edge("type").also { t -> t.edge("typeName").value = "String"; t.edge("nullable").value = false; t.edge("multiplicity").value = "ONE" }
            }
            vo.edges("attributes").add().also { a ->
                a.edge("name").value = "plz"
                a.edge("required").value = true
                a.edge("mutable").value = true
                a.edge("type").also { t -> t.edge("typeName").value = "String"; t.edge("nullable").value = false; t.edge("multiplicity").value = "ONE" }
                a.edges("constraints").add().also { c ->
                    c.edge("kind").value = "PATTERN"
                    c.edge("value").value = "[0-9]{4,10}"
                    c.edge("message").value = "PLZ muss 4–10 Ziffern enthalten"
                }
            }
            vo.edges("attributes").add().also { a ->
                a.edge("name").value = "stadt"
                a.edge("required").value = true
                a.edge("mutable").value = true
                a.edge("type").also { t -> t.edge("typeName").value = "String"; t.edge("nullable").value = false; t.edge("multiplicity").value = "ONE" }
            }
            vo.edges("attributes").add().also { a ->
                a.edge("name").value = "land"
                a.edge("required").value = true
                a.edge("mutable").value = false
                a.edge("type").also { t -> t.edge("typeName").value = "String"; t.edge("nullable").value = false; t.edge("multiplicity").value = "ONE" }
            }

            vo.edges("rules").add().also { r ->
                r.edge("name").value = "LandDarfNichtGeaendertWerden"
                r.edge("description").value = "Das Land einer einmal gespeicherten Adresse ist unveränderlich"
                r.edge("kind").value = "INVARIANT"
                r.edge("severity").value = "ERROR"
                r.edge("expression").value = "mutable(land) == false"
            }
        }
    }

    // -------------------------------------------------------------------------
    // Business Objects
    // -------------------------------------------------------------------------

    private fun buildBusinessObjects(root: Node) {
        buildPartneruniversitaet(root)
        buildIncomingStudent(root)
        buildKurs(root)
        buildKurswahl(root)
    }

    private fun buildPartneruniversitaet(root: Node) {
        root.edges("businessObjects").add().also { bo ->
            bo.edge("name").value = "Partneruniversitaet"
            bo.edge("description").value = "Eine Hochschule, mit der ein aktives Austauschprogramm besteht"
            bo.edge("kind").value = "ENTITY"

            // --- Attributes ---
            bo.edges("attributes").add().also { a ->
                a.edge("name").value = "id"
                a.edge("required").value = true
                a.edge("mutable").value = false
                a.edge("type").also { t -> t.edge("typeName").value = "UUID"; t.edge("nullable").value = false; t.edge("multiplicity").value = "ONE" }
                a.edges("constraints").add().also { c -> c.edge("kind").value = "NOT_NULL"; c.edge("message").value = "ID darf nicht null sein" }
            }
            bo.edges("attributes").add().also { a ->
                a.edge("name").value = "name"
                a.edge("required").value = true
                a.edge("mutable").value = true
                a.edge("type").also { t -> t.edge("typeName").value = "String"; t.edge("nullable").value = false; t.edge("multiplicity").value = "ONE" }
                a.edges("constraints").add().also { c -> c.edge("kind").value = "MAX"; c.edge("value").value = 200; c.edge("message").value = "Name darf maximal 200 Zeichen haben" }
            }
            bo.edges("attributes").add().also { a ->
                a.edge("name").value = "erasmusCode"
                a.edge("description").value = "Offizieller ERASMUS-Kenncode (z. B. D MUNICH01)"
                a.edge("required").value = false
                a.edge("mutable").value = true
                a.edge("type").also { t -> t.edge("typeName").value = "String"; t.edge("nullable").value = true; t.edge("multiplicity").value = "ONE" }
                a.edges("constraints").add().also { c ->
                    c.edge("kind").value = "PATTERN"
                    c.edge("value").value = "[A-Z]{1,3} [A-Z]+\\d+"
                    c.edge("message").value = "Kein gültiger ERASMUS-Code"
                }
            }
            bo.edges("attributes").add().also { a ->
                a.edge("name").value = "maxIncomingStudenten"
                a.edge("description").value = "Maximale Anzahl an Incoming-Studenten pro Semester"
                a.edge("required").value = true
                a.edge("mutable").value = true
                a.edge("defaultValue").value = 10
                a.edge("type").also { t -> t.edge("typeName").value = "Int"; t.edge("nullable").value = false; t.edge("multiplicity").value = "ONE" }
                a.edges("constraints").add().also { c -> c.edge("kind").value = "MIN"; c.edge("value").value = 1; c.edge("message").value = "Mindestens 1 Platz muss vorhanden sein" }
                a.edges("constraints").add().also { c -> c.edge("kind").value = "MAX"; c.edge("value").value = 100; c.edge("message").value = "Mehr als 100 Incoming-Studenten sind nicht erlaubt" }
            }
            bo.edges("attributes").add().also { a ->
                a.edge("name").value = "adresse"
                a.edge("required").value = true
                a.edge("mutable").value = true
                a.edge("type").also { t -> t.edge("typeName").value = "Adresse"; t.edge("nullable").value = false; t.edge("multiplicity").value = "ONE" }
            }

            // --- Relationships ---
            bo.edges("relationships").add().also { r ->
                r.edge("name").value = "hatIncomingStudenten"
                r.edge("description").value = "Incoming-Studenten, die von dieser Universität kommen"
                r.edge("source").value = "Partneruniversitaet"
                r.edge("target").value = "IncomingStudent"
                r.edge("kind").value = "ASSOCIATION"
                r.edge("multiplicity").value = "ONE_TO_MANY"
            }
            bo.edges("relationships").add().also { r ->
                r.edge("name").value = "hatKooperationsvertrag"
                r.edge("source").value = "Partneruniversitaet"
                r.edge("target").value = "Kooperationsvertrag"
                r.edge("kind").value = "COMPOSITION"
                r.edge("multiplicity").value = "ONE_TO_ONE"
            }

            // --- Operations ---
            bo.edges("operations").add().also { op ->
                op.edge("name").value = "kapazitaetPruefen"
                op.edge("description").value = "Prüft, ob noch Plätze für Incoming-Studenten verfügbar sind"
                op.edges("parameters").add().also { p ->
                    p.edge("name").value = "semester"
                    p.edge("type").also { t -> t.edge("typeName").value = "String"; t.edge("nullable").value = false; t.edge("multiplicity").value = "ONE" }
                }
                op.edge("returnType").also { t -> t.edge("typeName").value = "Boolean"; t.edge("nullable").value = false; t.edge("multiplicity").value = "ONE" }
                op.edges("preconditions").add().also { r ->
                    r.edge("name").value = "SemesterAngegeben"
                    r.edge("kind").value = "VALIDATION"
                    r.edge("expression").value = "semester != null && semester.isNotBlank()"
                    r.edge("severity").value = "ERROR"
                }
                op.edges("postconditions").add().also { r ->
                    r.edge("name").value = "ErgebnisKorrekt"
                    r.edge("kind").value = "INVARIANT"
                    r.edge("expression").value = "result == (aktuelleAnzahl < maxIncomingStudenten)"
                    r.edge("severity").value = "ERROR"
                }
            }

            // --- Rules ---
            bo.edges("rules").add().also { r ->
                r.edge("name").value = "ErasmusCodeEindeutig"
                r.edge("description").value = "Kein ERASMUS-Code darf doppelt vergeben sein"
                r.edge("kind").value = "INVARIANT"
                r.edge("appliesTo").value = "Partneruniversitaet.erasmusCode"
                r.edge("expression").value = "unique(Partneruniversitaet.erasmusCode)"
                r.edge("severity").value = "ERROR"
            }
            bo.edges("rules").add().also { r ->
                r.edge("name").value = "AktivePartnerschaftErforderlich"
                r.edge("description").value = "Incoming-Studenten können nur von aktiven Partnerhochschulen kommen"
                r.edge("kind").value = "POLICY"
                r.edge("appliesTo").value = "Partneruniversitaet"
                r.edge("severity").value = "WARNING"
            }
        }
    }

    private fun buildIncomingStudent(root: Node) {
        root.edges("businessObjects").add().also { bo ->
            bo.edge("name").value = "IncomingStudent"
            bo.edge("description").value = "Ein Gaststudent von einer Partneruniversität"
            bo.edge("kind").value = "ENTITY"

            // --- Attributes ---
            bo.edges("attributes").add().also { a ->
                a.edge("name").value = "id"
                a.edge("required").value = true
                a.edge("mutable").value = false
                a.edge("type").also { t -> t.edge("typeName").value = "UUID"; t.edge("nullable").value = false; t.edge("multiplicity").value = "ONE" }
            }
            bo.edges("attributes").add().also { a ->
                a.edge("name").value = "vorname"
                a.edge("required").value = true
                a.edge("mutable").value = true
                a.edge("type").also { t -> t.edge("typeName").value = "String"; t.edge("nullable").value = false; t.edge("multiplicity").value = "ONE" }
            }
            bo.edges("attributes").add().also { a ->
                a.edge("name").value = "nachname"
                a.edge("required").value = true
                a.edge("mutable").value = true
                a.edge("type").also { t -> t.edge("typeName").value = "String"; t.edge("nullable").value = false; t.edge("multiplicity").value = "ONE" }
            }
            bo.edges("attributes").add().also { a ->
                a.edge("name").value = "email"
                a.edge("required").value = true
                a.edge("mutable").value = true
                a.edge("type").also { t -> t.edge("typeName").value = "String"; t.edge("nullable").value = false; t.edge("multiplicity").value = "ONE" }
                a.edges("constraints").add().also { c ->
                    c.edge("kind").value = "PATTERN"
                    c.edge("value").value = "^[^@]+@[^@]+\\.[^@]+\$"
                    c.edge("message").value = "Keine gültige E-Mail-Adresse"
                }
            }
            bo.edges("attributes").add().also { a ->
                a.edge("name").value = "status"
                a.edge("required").value = true
                a.edge("mutable").value = true
                a.edge("defaultValue").value = "BEWORBEN"
                a.edge("type").also { t -> t.edge("typeName").value = "StudentStatus"; t.edge("nullable").value = false; t.edge("multiplicity").value = "ONE" }
            }
            bo.edges("attributes").add().also { a ->
                a.edge("name").value = "kreditpunktePflicht"
                a.edge("description").value = "Mindestanzahl an ECTS, die pro Semester belegt werden müssen"
                a.edge("required").value = true
                a.edge("mutable").value = false
                a.edge("defaultValue").value = 15
                a.edge("type").also { t -> t.edge("typeName").value = "Int"; t.edge("nullable").value = false; t.edge("multiplicity").value = "ONE" }
                a.edges("constraints").add().also { c -> c.edge("kind").value = "MIN"; c.edge("value").value = 5; c.edge("message").value = "Mindestens 5 ECTS erforderlich" }
                a.edges("constraints").add().also { c -> c.edge("kind").value = "MAX"; c.edge("value").value = 30; c.edge("message").value = "Maximal 30 ECTS pro Semester" }
            }

            // --- Relationships ---
            bo.edges("relationships").add().also { r ->
                r.edge("name").value = "kommtVon"
                r.edge("description").value = "Herkunftsuniversität des Studenten"
                r.edge("source").value = "IncomingStudent"
                r.edge("target").value = "Partneruniversitaet"
                r.edge("kind").value = "ASSOCIATION"
                r.edge("multiplicity").value = "MANY_TO_ONE"
            }
            bo.edges("relationships").add().also { r ->
                r.edge("name").value = "hatKurswahlen"
                r.edge("source").value = "IncomingStudent"
                r.edge("target").value = "Kurswahl"
                r.edge("kind").value = "COMPOSITION"
                r.edge("multiplicity").value = "ONE_TO_MANY"
            }

            // --- Operations ---
            bo.edges("operations").add().also { op ->
                op.edge("name").value = "kursAnmelden"
                op.edge("description").value = "Meldet den Studenten für einen Kurs an und erzeugt eine Kurswahl"
                op.edges("parameters").add().also { p ->
                    p.edge("name").value = "kurs"
                    p.edge("type").also { t -> t.edge("typeName").value = "Kurs"; t.edge("nullable").value = false; t.edge("multiplicity").value = "ONE" }
                }
                op.edge("returnType").also { t -> t.edge("typeName").value = "Kurswahl"; t.edge("nullable").value = false; t.edge("multiplicity").value = "ONE" }
                op.edges("preconditions").add().also { r ->
                    r.edge("name").value = "KursNochOffen"
                    r.edge("kind").value = "VALIDATION"
                    r.edge("expression").value = "kurs.freierPlatz() == true"
                    r.edge("severity").value = "ERROR"
                }
                op.edges("preconditions").add().also { r ->
                    r.edge("name").value = "NochNichtAngemeldet"
                    r.edge("kind").value = "VALIDATION"
                    r.edge("expression").value = "!this.istAngemeldetFuer(kurs)"
                    r.edge("severity").value = "ERROR"
                }
                op.edges("postconditions").add().also { r ->
                    r.edge("name").value = "WahlVorgemerkt"
                    r.edge("kind").value = "INVARIANT"
                    r.edge("expression").value = "result.status == 'VORGEMERKT'"
                    r.edge("severity").value = "ERROR"
                }
            }
            bo.edges("operations").add().also { op ->
                op.edge("name").value = "kursAbmelden"
                op.edge("description").value = "Zieht die Anmeldung für einen Kurs zurück"
                op.edges("parameters").add().also { p ->
                    p.edge("name").value = "kurswahl"
                    p.edge("type").also { t -> t.edge("typeName").value = "Kurswahl"; t.edge("nullable").value = false; t.edge("multiplicity").value = "ONE" }
                }
                op.edges("preconditions").add().also { r ->
                    r.edge("name").value = "WahlNochAenderbar"
                    r.edge("kind").value = "VALIDATION"
                    r.edge("expression").value = "kurswahl.status in ['VORGEMERKT']"
                    r.edge("severity").value = "ERROR"
                }
            }

            // --- Rules ---
            bo.edges("rules").add().also { r ->
                r.edge("name").value = "MindestkreditpunkteEinhalten"
                r.edge("description").value = "Die Summe der belegten ECTS muss die Pflichtgrenze erreichen"
                r.edge("kind").value = "VALIDATION"
                r.edge("appliesTo").value = "IncomingStudent"
                r.edge("expression").value = "summe(kurswahlen.kurs.creditpoints) >= kreditpunktePflicht"
                r.edge("severity").value = "WARNING"
            }
            bo.edges("rules").add().also { r ->
                r.edge("name").value = "SprachkenntnisseErforderlich"
                r.edge("description").value = "Student muss die Kurssprache auf mindestens B2-Niveau beherrschen"
                r.edge("kind").value = "POLICY"
                r.edge("appliesTo").value = "IncomingStudent"
                r.edge("severity").value = "ERROR"
            }
        }
    }

    private fun buildKurs(root: Node) {
        root.edges("businessObjects").add().also { bo ->
            bo.edge("name").value = "Kurs"
            bo.edge("description").value = "Eine buchbare Lehrveranstaltung an der Gasthochschule"
            bo.edge("kind").value = "ENTITY"

            // --- Attributes ---
            bo.edges("attributes").add().also { a ->
                a.edge("name").value = "id"
                a.edge("required").value = true
                a.edge("mutable").value = false
                a.edge("type").also { t -> t.edge("typeName").value = "UUID"; t.edge("nullable").value = false; t.edge("multiplicity").value = "ONE" }
            }
            bo.edges("attributes").add().also { a ->
                a.edge("name").value = "kursNummer"
                a.edge("description").value = "Interne Kursnummer nach Schema XXX-YYYY-NN (z. B. INF-2024-01)"
                a.edge("required").value = true
                a.edge("mutable").value = false
                a.edge("type").also { t -> t.edge("typeName").value = "String"; t.edge("nullable").value = false; t.edge("multiplicity").value = "ONE" }
                a.edges("constraints").add().also { c ->
                    c.edge("kind").value = "PATTERN"
                    c.edge("value").value = "[A-Z]{2,5}-\\d{4}-\\d{2}"
                    c.edge("message").value = "Kursnummer muss Format XXX-YYYY-NN haben"
                }
                a.edges("constraints").add().also { c ->
                    c.edge("kind").value = "UNIQUE"
                    c.edge("message").value = "Kursnummer muss eindeutig sein"
                }
            }
            bo.edges("attributes").add().also { a ->
                a.edge("name").value = "titel"
                a.edge("required").value = true
                a.edge("mutable").value = true
                a.edge("type").also { t -> t.edge("typeName").value = "String"; t.edge("nullable").value = false; t.edge("multiplicity").value = "ONE" }
            }
            bo.edges("attributes").add().also { a ->
                a.edge("name").value = "creditpoints"
                a.edge("description").value = "ECTS-Punkte für diesen Kurs"
                a.edge("required").value = true
                a.edge("mutable").value = false
                a.edge("type").also { t -> t.edge("typeName").value = "Int"; t.edge("nullable").value = false; t.edge("multiplicity").value = "ONE" }
                a.edges("constraints").add().also { c -> c.edge("kind").value = "MIN"; c.edge("value").value = 1; c.edge("message").value = "Mindestens 1 ECTS" }
                a.edges("constraints").add().also { c -> c.edge("kind").value = "MAX"; c.edge("value").value = 10; c.edge("message").value = "Maximal 10 ECTS" }
            }
            bo.edges("attributes").add().also { a ->
                a.edge("name").value = "sprache"
                a.edge("description").value = "Unterrichtssprache (ISO-639-1, z. B. 'de', 'en')"
                a.edge("required").value = true
                a.edge("mutable").value = true
                a.edge("type").also { t -> t.edge("typeName").value = "String"; t.edge("nullable").value = false; t.edge("multiplicity").value = "ONE" }
                a.edges("constraints").add().also { c ->
                    c.edge("kind").value = "PATTERN"
                    c.edge("value").value = "[a-z]{2}"
                    c.edge("message").value = "Sprache muss ein zweistelliger ISO-639-1-Code sein"
                }
            }
            bo.edges("attributes").add().also { a ->
                a.edge("name").value = "maxTeilnehmer"
                a.edge("required").value = true
                a.edge("mutable").value = true
                a.edge("defaultValue").value = 20
                a.edge("type").also { t -> t.edge("typeName").value = "Int"; t.edge("nullable").value = false; t.edge("multiplicity").value = "ONE" }
                a.edges("constraints").add().also { c -> c.edge("kind").value = "MIN"; c.edge("value").value = 1; c.edge("message").value = "Mindestens 1 Teilnehmerplatz" }
            }
            bo.edges("attributes").add().also { a ->
                a.edge("name").value = "bereich"
                a.edge("required").value = true
                a.edge("mutable").value = true
                a.edge("type").also { t -> t.edge("typeName").value = "KursBereich"; t.edge("nullable").value = false; t.edge("multiplicity").value = "ONE" }
            }

            // --- Relationships ---
            bo.edges("relationships").add().also { r ->
                r.edge("name").value = "hatAnmeldungen"
                r.edge("description").value = "Alle bestätigten und vorgemerkten Kurswahlen für diesen Kurs"
                r.edge("source").value = "Kurs"
                r.edge("target").value = "Kurswahl"
                r.edge("kind").value = "ASSOCIATION"
                r.edge("multiplicity").value = "ONE_TO_MANY"
            }

            // --- Operations ---
            bo.edges("operations").add().also { op ->
                op.edge("name").value = "freierPlatz"
                op.edge("description").value = "Gibt zurück, ob noch ein Platz für einen weiteren Teilnehmer verfügbar ist"
                op.edge("returnType").also { t -> t.edge("typeName").value = "Boolean"; t.edge("nullable").value = false; t.edge("multiplicity").value = "ONE" }
                op.edges("postconditions").add().also { r ->
                    r.edge("name").value = "KapazitaetKorrekt"
                    r.edge("kind").value = "INVARIANT"
                    r.edge("expression").value = "result == (anmeldungen.size < maxTeilnehmer)"
                    r.edge("severity").value = "ERROR"
                }
            }

            // --- Rules ---
            bo.edges("rules").add().also { r ->
                r.edge("name").value = "KapazitaetNichtUeberschreiten"
                r.edge("description").value = "Die Anzahl bestätigter Anmeldungen darf maxTeilnehmer nie übersteigen"
                r.edge("kind").value = "INVARIANT"
                r.edge("appliesTo").value = "Kurs"
                r.edge("expression").value = "anmeldungen.size <= maxTeilnehmer"
                r.edge("severity").value = "ERROR"
            }
        }
    }

    private fun buildKurswahl(root: Node) {
        root.edges("businessObjects").add().also { bo ->
            bo.edge("name").value = "Kurswahl"
            bo.edge("description").value = "Verbindet einen Incoming-Studenten mit einem Kurs und verwaltet den Anmeldestatus"
            bo.edge("kind").value = "ENTITY"

            // --- Attributes ---
            bo.edges("attributes").add().also { a ->
                a.edge("name").value = "id"
                a.edge("required").value = true
                a.edge("mutable").value = false
                a.edge("type").also { t -> t.edge("typeName").value = "UUID"; t.edge("nullable").value = false; t.edge("multiplicity").value = "ONE" }
            }
            bo.edges("attributes").add().also { a ->
                a.edge("name").value = "anmeldedatum"
                a.edge("required").value = true
                a.edge("mutable").value = false
                a.edge("type").also { t -> t.edge("typeName").value = "LocalDate"; t.edge("nullable").value = false; t.edge("multiplicity").value = "ONE" }
            }
            bo.edges("attributes").add().also { a ->
                a.edge("name").value = "status"
                a.edge("required").value = true
                a.edge("mutable").value = true
                a.edge("defaultValue").value = "VORGEMERKT"
                a.edge("type").also { t -> t.edge("typeName").value = "WahlStatus"; t.edge("nullable").value = false; t.edge("multiplicity").value = "ONE" }
            }
            bo.edges("attributes").add().also { a ->
                a.edge("name").value = "prioritaet"
                a.edge("description").value = "Priorität des Studenten für diesen Kurs (1 = höchste Priorität)"
                a.edge("required").value = false
                a.edge("mutable").value = true
                a.edge("type").also { t -> t.edge("typeName").value = "Int"; t.edge("nullable").value = true; t.edge("multiplicity").value = "ONE" }
                a.edges("constraints").add().also { c ->
                    c.edge("kind").value = "MIN"
                    c.edge("value").value = 1
                    c.edge("message").value = "Priorität muss mindestens 1 sein"
                }
            }

            // --- Relationships ---
            bo.edges("relationships").add().also { r ->
                r.edge("name").value = "gehoertZu"
                r.edge("description").value = "Der Student, dem diese Kurswahl gehört"
                r.edge("source").value = "Kurswahl"
                r.edge("target").value = "IncomingStudent"
                r.edge("kind").value = "ASSOCIATION"
                r.edge("multiplicity").value = "MANY_TO_ONE"
            }
            bo.edges("relationships").add().also { r ->
                r.edge("name").value = "betrifftKurs"
                r.edge("description").value = "Der Kurs, für den sich angemeldet wurde"
                r.edge("source").value = "Kurswahl"
                r.edge("target").value = "Kurs"
                r.edge("kind").value = "ASSOCIATION"
                r.edge("multiplicity").value = "MANY_TO_ONE"
            }

            // --- Rules ---
            bo.edges("rules").add().also { r ->
                r.edge("name").value = "StatusuebergangGueltig"
                r.edge("description").value = "Nur erlaubte Statusübergänge sind zulässig: VORGEMERKT→BESTAETIGT|ABGELEHNT|ZURUECKGEZOGEN"
                r.edge("kind").value = "INVARIANT"
                r.edge("appliesTo").value = "Kurswahl.status"
                r.edge("expression").value = "status in transitions[previousStatus]"
                r.edge("severity").value = "ERROR"
            }
            bo.edges("rules").add().also { r ->
                r.edge("name").value = "AnmeldedatumUnveraenderlich"
                r.edge("description").value = "Das Anmeldedatum darf nach Erstellung nicht geändert werden"
                r.edge("kind").value = "INVARIANT"
                r.edge("appliesTo").value = "Kurswahl.anmeldedatum"
                r.edge("expression").value = "mutable(anmeldedatum) == false"
                r.edge("severity").value = "ERROR"
            }
        }
    }
}
