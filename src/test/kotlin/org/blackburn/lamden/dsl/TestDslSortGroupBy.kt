package org.blackburn.lamden.dsl

import org.blackburn.lamden.treemodel.Node
import org.blackburn.lamden.treemodel.NodeCollection
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Tests für die `sortBy`- und `groupBy`-Collection-Operatoren der externen DSL.
 */
class TestDslSortGroupBy {

    // =========================================================================
    // sortBy
    // =========================================================================

    private fun namesSource(vararg names: String): Node {
        val root = Node()
        names.forEach { root.edges("items").add().edge("name").value = it }
        return root
    }

    // --- 1. Einfache Sortierung aufsteigend ---

    @Test
    fun einfacheSortierungAufsteigend() {
        val result = namesSource("zeta", "alpha", "beta").transformFrom("""
            .sorted[*] from .items[*] sortBy .name {
                .name = .name
            }
        """.trimIndent())

        val names = (result.findChild("sorted") as NodeCollection).toList().map { it.edge("name").value }
        assertEquals(listOf("alpha", "beta", "zeta"), names)
    }

    // --- 2. Sortierung absteigend ---

    @Test
    fun sortierungAbsteigend() {
        val result = namesSource("zeta", "alpha", "beta").transformFrom("""
            .sorted[*] from .items[*] sortBy .name desc {
                .name = .name
            }
        """.trimIndent())

        val names = (result.findChild("sorted") as NodeCollection).toList().map { it.edge("name").value }
        assertEquals(listOf("zeta", "beta", "alpha"), names)
    }

    // --- 3. Mehrere Sortierschlüssel ---

    @Test
    fun mehrereSortierschluessel() {
        val root = Node()
        root.edges("items").add().also { it.edge("required").value = false; it.edge("name").value = "zeta" }
        root.edges("items").add().also { it.edge("required").value = true; it.edge("name").value = "beta" }
        root.edges("items").add().also { it.edge("required").value = true; it.edge("name").value = "alpha" }

        val result = root.transformFrom("""
            .sorted[*] from .items[*] sortBy .required desc, .name asc {
                .name = .name
                .required = .required
            }
        """.trimIndent())

        val names = (result.findChild("sorted") as NodeCollection).toList().map { it.edge("name").value }
        assertEquals(listOf("alpha", "beta", "zeta"), names)
    }

    // --- 4. Sortierung nach Alias-Pfad ---

    @Test
    fun sortierungNachAliasPfad() {
        val result = namesSource("zeta", "alpha", "beta").transformFrom("""
            .sorted[*] from .items[*] as item sortBy item.name {
                .name = item.name
            }
        """.trimIndent())

        val names = (result.findChild("sorted") as NodeCollection).toList().map { it.edge("name").value }
        assertEquals(listOf("alpha", "beta", "zeta"), names)
    }

    // --- 5. Sortierung mit default ---

    @Test
    fun sortierungMitDefault() {
        val root = Node()
        root.edges("items").add().edge("name").value = "beta"
        root.edges("items").add() // kein "name"
        root.edges("items").add().edge("name").value = "alpha"

        val result = root.transformFrom("""
            .sorted[*] from .items[*] sortBy default(.name, "zzz") {
                .name = optional(.name)
            }
        """.trimIndent())

        val names = (result.findChild("sorted") as NodeCollection).toList().map { it.edge("name").value }
        assertEquals(listOf("alpha", "beta", null), names)
    }

    // --- 6. Sortierung mit required ---

    @Test
    fun sortierungMitRequiredSchlaegtFehl() {
        val root = Node()
        root.edges("items").add().edge("name").value = "beta"
        root.edges("items").add() // kein "name"

        assertFailsWith<IllegalStateException> {
            root.transformFrom("""
                .sorted[*] from .items[*] sortBy required(.name) {
                    .name = .name
                }
            """.trimIndent())
        }
    }

    // --- 7. Sortierung nach Filter ---

    @Test
    fun sortierungNachFilter() {
        val root = Node()
        root.edges("items").add().also { it.edge("active").value = true; it.edge("name").value = "zeta" }
        root.edges("items").add().also { it.edge("active").value = false; it.edge("name").value = "alpha" }
        root.edges("items").add().also { it.edge("active").value = true; it.edge("name").value = "beta" }

        val result = root.transformFrom("""
            .sorted[*] from .items[?active==true] sortBy .name {
                .name = .name
            }
        """.trimIndent())

        val names = (result.findChild("sorted") as NodeCollection).toList().map { it.edge("name").value }
        assertEquals(listOf("beta", "zeta"), names)
    }

    // --- 8. Sortierung mit flatMap ---

    @Test
    fun sortierungMitFlatMap() {
        val root = Node()
        val o2 = root.edges("orders").add().also { it.edge("orderNo").value = "A-200" }
        o2.edges("items").add().edge("product").value = "Zed"
        val o1 = root.edges("orders").add().also { it.edge("orderNo").value = "A-100" }
        o1.edges("items").add().edge("product").value = "Beta"
        o1.edges("items").add().edge("product").value = "Alpha"

        val result = root.transformFrom("""
            .lines[*] from .orders[*] as order flatMap .items[*] as item sortBy order.orderNo asc, item.product asc {
                .orderNo = order.orderNo
                .product = item.product
            }
        """.trimIndent())

        val lines = (result.findChild("lines") as NodeCollection).toList()
            .map { it.edge("orderNo").value to it.edge("product").value }
        assertEquals(
            listOf("A-100" to "Alpha", "A-100" to "Beta", "A-200" to "Zed"),
            lines
        )
    }

    // --- Fehlerfälle: unbekannter Alias / inkompatible Typen ---

    @Test
    fun sortByMitUnbekanntemAliasIstFehler() {
        assertFailsWith<IllegalStateException> {
            namesSource("a").transformFrom("""
                .sorted[*] from .items[*] sortBy unknownAlias.name {
                    .name = .name
                }
            """.trimIndent())
        }
    }

    @Test
    fun sortByMitInkompatiblenTypenIstFehler() {
        val root = Node()
        root.edges("items").add().edge("mixedType").value = "text"
        root.edges("items").add().edge("mixedType").value = 5

        assertFailsWith<IllegalStateException> {
            root.transformFrom("""
                .sorted[*] from .items[*] sortBy .mixedType {
                    .name = .name
                }
            """.trimIndent())
        }
    }

    // =========================================================================
    // groupBy
    // =========================================================================

    private fun buildAircraftSource(vararg statuses: String): Node {
        val root = Node()
        statuses.forEach { s ->
            root.edges("aircraft").add().also {
                it.edge("status").value = s
                it.edge("type").value = "T-$s"
                it.edge("airline").value = "AL-$s"
            }
        }
        return root
    }

    // --- 9. Einfache Gruppierung ---

    @Test
    fun einfacheGruppierung() {
        val result = buildAircraftSource("boarding", "parked", "boarding").transformFrom("""
            .statusSummary[*] from .aircraft[*] groupBy .status as group {
                .status = group.key
                .count  = group.count
            }
        """.trimIndent())

        val rows = (result.findChild("statusSummary") as NodeCollection).toList()
            .associate { it.edge("status").value to it.edge("count").value }
        assertEquals(mapOf<Any?, Any?>("boarding" to 2, "parked" to 1), rows)
    }

    // --- 10. Gruppenreihenfolge nach erstem Auftreten ---

    @Test
    fun gruppenreihenfolgeNachErstemAuftreten() {
        val root = Node()
        listOf("B", "A", "B", "C").forEach { c -> root.edges("items").add().edge("category").value = c }

        val result = root.transformFrom("""
            .summary[*] from .items[*] groupBy .category as group {
                .category = group.key
            }
        """.trimIndent())

        val order = (result.findChild("summary") as NodeCollection).toList().map { it.edge("category").value }
        assertEquals(listOf("B", "A", "C"), order)
    }

    // --- 11. Gruppierung mit Sortierung der Gruppen ---

    @Test
    fun gruppierungMitSortierungDerGruppen() {
        val root = Node()
        listOf("B", "A", "B", "C").forEach { c -> root.edges("items").add().edge("category").value = c }

        val result = root.transformFrom("""
            .summary[*] from .items[*] groupBy .category as group sortBy group.key {
                .category = group.key
                .count    = group.count
            }
        """.trimIndent())

        val order = (result.findChild("summary") as NodeCollection).toList().map { it.edge("category").value }
        assertEquals(listOf("A", "B", "C"), order)
    }

    @Test
    fun gruppierungMitSortierungNachCountAbsteigend() {
        val result = buildAircraftSource("boarding", "parked", "boarding").transformFrom("""
            .statusSummary[*] from .aircraft[*] as aircraft groupBy aircraft.status as group sortBy group.count desc {
                .status = group.key
                .count  = group.count
            }
        """.trimIndent())

        val order = (result.findChild("statusSummary") as NodeCollection).toList().map { it.edge("status").value }
        assertEquals(listOf("boarding", "parked"), order)
    }

    // --- 12. Gruppierung mit Alias-Pfad ---

    @Test
    fun gruppierungMitAliasPfad() {
        val root = Node()
        listOf("B", "A", "B").forEach { c -> root.edges("items").add().edge("category").value = c }

        val result = root.transformFrom("""
            .summary[*] from .items[*] as item groupBy item.category as group {
                .category = group.key
                .count    = group.count
            }
        """.trimIndent())

        val rows = (result.findChild("summary") as NodeCollection).toList()
            .associate { it.edge("category").value to it.edge("count").value }
        assertEquals(mapOf<Any?, Any?>("B" to 2, "A" to 1), rows)
    }

    // --- 13. Gruppierung mit default ---

    @Test
    fun gruppierungMitDefault() {
        val root = Node()
        root.edges("items").add().edge("category").value = "X"
        root.edges("items").add() // keine category

        val result = root.transformFrom("""
            .summary[*] from .items[*] groupBy default(.category, "unknown") as group {
                .category = group.key
                .count    = group.count
            }
        """.trimIndent())

        val rows = (result.findChild("summary") as NodeCollection).toList()
            .associate { it.edge("category").value to it.edge("count").value }
        assertEquals(mapOf<Any?, Any?>("X" to 1, "unknown" to 1), rows)
    }

    // --- 14. Gruppierung mit fehlendem Key ohne Default ---

    @Test
    fun gruppierungMitFehlendemKeyWirdUebersprungen() {
        val root = Node()
        root.edges("items").add().edge("category").value = "X"
        root.edges("items").add() // keine category -> wird nicht gruppiert

        val result = root.transformFrom("""
            .summary[*] from .items[*] groupBy .category as group {
                .category = group.key
                .count    = group.count
            }
        """.trimIndent())

        val groups = (result.findChild("summary") as NodeCollection).toList()
        assertEquals(1, groups.size)
        assertEquals("X", groups[0].edge("category").value)
        assertEquals(1, groups[0].edge("count").value)
    }

    // --- 15. Gruppierung mit required ---

    @Test
    fun gruppierungMitRequiredSchlaegtFehl() {
        val root = Node()
        root.edges("items").add().edge("category").value = "X"
        root.edges("items").add() // keine category

        assertFailsWith<IllegalStateException> {
            root.transformFrom("""
                .summary[*] from .items[*] groupBy required(.category) as group {
                    .category = group.key
                    .count    = group.count
                }
            """.trimIndent())
        }
    }

    // --- 16. Zugriff auf group.items[*] ---

    @Test
    fun zugriffAufGroupItems() {
        val result = buildAircraftSource("boarding", "parked", "boarding").transformFrom("""
            .statusSummary[*] from .aircraft[*] as aircraft groupBy aircraft.status as group {
                .status = group.key
                .count  = group.count

                .members[*] from .items[*] as member {
                    .type    = member.type
                    .airline = member.airline
                }
            }
        """.trimIndent())

        val boarding = (result.findChild("statusSummary") as NodeCollection).toList()
            .first { it.edge("status").value == "boarding" }
        val members = (boarding.findChild("members") as NodeCollection).toList()
        assertEquals(2, members.size)
        assertTrue(members.all { it.edge("type").value == "T-boarding" && it.edge("airline").value == "AL-boarding" })
    }

    // --- 17. Gruppierung nach flatMap ---

    @Test
    fun gruppierungNachFlatMap() {
        val root = Node()
        val bo1 = root.edges("businessObjects").add().also { it.edge("name").value = "Dozent" }
        bo1.edges("attributes").add().edge("type").edge("typeName").value = "String"
        bo1.edges("attributes").add().edge("type").edge("typeName").value = "UUID"
        val bo2 = root.edges("businessObjects").add().also { it.edge("name").value = "Modul" }
        bo2.edges("attributes").add().edge("type").edge("typeName").value = "String"

        val result = root.transformFrom("""
            .typeSummary[*] from .businessObjects[*] as bo flatMap .attributes[*] as attr groupBy attr.type.typeName as group sortBy group.key {
                .type  = group.key
                .count = group.count
            }
        """.trimIndent())

        val rows = (result.findChild("typeSummary") as NodeCollection).toList()
            .map { it.edge("type").value to it.edge("count").value }
        assertEquals(listOf("String" to 2, "UUID" to 1), rows)
    }

    // --- 18. Fehler bei fehlendem Group-Alias ---

    @Test
    fun fehlerBeiFehlendemGroupAlias() {
        assertFailsWith<IllegalStateException> {
            namesSource("a").transformFrom("""
                .summary[*] from .items[*] groupBy .name {
                    .name = .name
                }
            """.trimIndent())
        }
    }

    // --- 19. Fehler bei reserviertem Group-Alias ---

    @Test
    fun fehlerBeiReserviertemGroupAlias() {
        assertFailsWith<IllegalStateException> {
            namesSource("a").transformFrom("""
                .summary[*] from .items[*] groupBy .name as root {
                    .name = root.key
                }
            """.trimIndent())
        }
    }

    // --- 20. Fehler bei Alias-Shadowing ---

    @Test
    fun fehlerBeiAliasShadowing() {
        assertFailsWith<IllegalStateException> {
            namesSource("a").transformFrom("""
                .summary[*] from .items[*] as item groupBy item.name as item {
                    .name = item.key
                }
            """.trimIndent())
        }
    }

    @Test
    fun groupByMitUnbekanntemAliasIstFehler() {
        assertFailsWith<IllegalStateException> {
            namesSource("a").transformFrom("""
                .summary[*] from .items[*] groupBy unknownAlias.category as group {
                    .category = group.key
                }
            """.trimIndent())
        }
    }
}
