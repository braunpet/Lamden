# Aufgabe: Bottom-up Reverse Engineering eines Kotlin-Repositories zu Meta-Modell + FreeMarker-Templates

## Kontext

Dieses Repository enthält ein Beispiel für eine hexagonale Architektur in Kotlin
(Schichten: Domäne, Application, Ports, Adapter). Langfristiges Ziel ist es, **jede
einzelne Kotlin-Datei im Repository durch Codegenerierung reproduzieren zu können** –
aus der Kombination von:

1. einem **Meta-Modell** (JSON Schema), das beschreibt, welche Modell-Instanzen gültig sind, und
2. einer **FreeMarker-Vorlage** (.ftl), die eine solche Modell-Instanz in Kotlin-Quelltext rendert.

Es geht in diesem Schritt **nicht** um die Codegenerierung selbst, sondern um die
Analyse des Bestandscodes, aus der Meta-Modell und Templates abgeleitet werden.

## Vorgehen: strikt bottom-up

Arbeite **klassenweise von unten nach oben**, nicht architektur-first. Das heißt: du
gehst nicht von "die Domänenschicht hat halt Entities" aus, sondern siehst dir
tatsächlich **jede** `.kt`-Datei im Repository an und leitest Familien aus dem, was du
wirklich vorfindest, ab.

### Schritt 1 – Inventur
Liste alle `.kt`-Dateien im Repository auf, gruppiert nach Package/Verzeichnis
(Domäne, Application, Ports, Adapter, ggf. weitere). Notiere zu jeder Datei:
- Art der Deklaration (data class, class, interface, object, enum class, sealed
  class/interface, ...)
- Konstruktor-Parameter, Properties, Funktionen, Sichtbarkeiten
- Implementierte Interfaces / Basisklassen
- Annotationen (Framework-Annotationen wie z. B. Spring, Ktor, Serialization etc.)
- Sonderfälle: Generics, Extension-Functions, companion object, secondary
  constructors, Default-Werte, KDoc-Kommentare

### Schritt 2 – Clustern nach struktureller Ähnlichkeit
Gruppiere die Dateien zu **Familien gleichartiger Klassen** – rein auf Basis dessen,
was du in Schritt 1 beobachtet hast (Beispiele, keine Vorgabe): Domain-Entities,
Value-Objects, Port-Interfaces (i. d. R. Ein-Methoden-Interfaces), Application-
Use-Cases (Klasse mit injizierten Ports + einer zentralen Methode), Adapter-
Implementierungen eines Ports, Repository-Interfaces, DTOs/Mapper, Exceptions, etc.
Eine Familie ist eine Gruppe von Klassen, die sich mit **derselben** Vorlage und
demselben Modell-Fragment erzeugen ließe.

### Schritt 3 – Repräsentant je Familie auswählen und Template + Meta-Modell ableiten
Wähle pro Familie 1–2 repräsentative Klassen (bei Varianz innerhalb der Familie ruhig
2, um die Bandbreite zu sehen) und leite daraus ab:

a) **FreeMarker-Template** (`.ftl`), das den Quelltext dieser Klasse(n) erzeugt.
b) **Meta-Modell** (JSON Schema, Draft 2020-12), das beschreibt, welche
   Modell-Instanzen für diese Familie gültig sind (Pflichtfelder vs. optionale
   Felder anhand der tatsächlich beobachteten Varianz, nicht spekulativ erweitert).

### Schritt 4 – Round-Trip-Verifikation
Baue für **jede weitere Klasse derselben Familie** manuell eine Modell-Instanz,
rendere sie mit dem Template und vergleiche das Ergebnis mit der Original-Datei
(diff). Bei Abweichungen: Template/Meta-Modell verfeinern (z. B. optionales Feld
ergänzen), nicht die Klasse als Sonderfall aus der Familie herausnehmen, solange sie
strukturell wirklich dazugehört.

### Schritt 5 – Ausreißer
Erst wenn eine Klasse nach ernsthaftem Versuch in keine bestehende Familie passt,
wird eine neue Familie (neues Template + neues Meta-Modell) angelegt. Vermeide sowohl
eine einzige Mega-Vorlage für alles als auch unnötig viele Mini-Familien für
letztlich gleichartige Klassen.

### Schritt 6 – Wiederholen bis vollständig
Wiederhole Schritt 3–5, bis jede Datei aus der Inventur (Schritt 1) einer Familie
mit Template + Meta-Modell zugeordnet ist.

## Erwartete Lieferung

- `schemas/<familie>.schema.json` – ein Meta-Modell pro Familie (JSON Schema,
  `additionalProperties: false`, Pflichtfelder nur wo durch den Code belegt)
- `templates/<familie>.ftl` – eine FreeMarker-Vorlage pro Familie
- Eine Zuordnungstabelle: Datei → Familie → verwendetes Template/Schema
- Ein kurzer Bericht: welche Klassen keiner Familie zugeordnet werden konnten und
  warum (z. B. echte Einzelstücke, Framework-Spezialfälle)
- Für mindestens eine Klasse pro Familie: Nachweis des erfolgreichen Round-Trips
  (gerendertes Ergebnis neben Original, Diff leer oder nur bei bewusst getroffenen
  Entscheidungen wie z. B. dem Verwerfen von Kommentaren)

## Leitplanken

- Alles muss aus dem tatsächlichen Code abgeleitet sein – keine angenommenen Felder,
  keine Vorwegnahme zukünftiger Anforderungen.
- Sichtbarkeiten, Annotationen, Vererbung/Interfaces und Default-Werte sind Teil der
  Struktur und gehören ins Meta-Modell, nicht nur Name/Typ.
- Wenn Kommentare/KDoc im Original vorhanden sind: bewusst entscheiden, ob sie Teil
  des Modells werden oder explizit weggelassen werden – und das dokumentieren.
- Bei Unsicherheit, ob zwei Klassen wirklich zur selben Familie gehören: lieber genauer
  hinsehen (Schritt 4, Round-Trip) als früh zu entscheiden.
