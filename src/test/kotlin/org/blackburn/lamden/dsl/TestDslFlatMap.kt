package org.blackburn.lamden.dsl

import org.blackburn.lamden.treemodel.Node
import org.blackburn.lamden.treemodel.NodeCollection
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Tests für `flatMap` in der externen DSL: verschachtelte Collection-Iteration, die in eine
 * einzige flache Ziel-Collection mündet.
 */
class TestDslFlatMap {

    /**
     * ```
     * root
     * └─ orders[*]
     *    ├─ [0] A-100 / Miller / open / vip
     *    │      └─ items: Book(qty=2), Pen(qty=0)
     *    └─ [1] A-200 / Smith / closed / regular
     *           └─ items: Lamp(qty=1)
     * ```
     * The first item (Book) additionally carries one discount, for the nested-block test.
     */
    private fun buildOrdersSource(): Node {
        val root = Node()

        val o1 = root.edges("orders").add()
        o1.edge("orderNo").value = "A-100"
        o1.edge("customer").value = "Miller"
        o1.edge("status").value = "open"
        o1.edge("customerType").value = "vip"
        val o1Book = o1.edges("items").add()
        o1Book.edge("product").value = "Book"
        o1Book.edge("quantity").value = 2
        val discount = o1Book.edges("discounts").add()
        discount.edge("code").value = "D1"
        discount.edge("amount").value = 5
        val o1Pen = o1.edges("items").add()
        o1Pen.edge("product").value = "Pen"
        o1Pen.edge("quantity").value = 0

        val o2 = root.edges("orders").add()
        o2.edge("orderNo").value = "A-200"
        o2.edge("customer").value = "Smith"
        o2.edge("status").value = "closed"
        o2.edge("customerType").value = "regular"
        val o2Lamp = o2.edges("items").add()
        o2Lamp.edge("product").value = "Lamp"
        o2Lamp.edge("quantity").value = 1

        return root
    }

    // --- 1. Einfaches flatMap ---

    @Test
    fun einfachesFlatMap() {
        val result = buildOrdersSource().transformFrom("""
            .orderLines[*] from .orders[*] as order flatMap .items[*] as item {
                .orderNo  = order.orderNo
                .product  = item.product
                .quantity = item.quantity
            }
        """.trimIndent())

        val lines = result.findChild("orderLines") as NodeCollection
        assertEquals(3, lines.size())
        assertEquals("A-100", lines.toList()[0].edge("orderNo").value)
        assertEquals("Book",  lines.toList()[0].edge("product").value)
        assertEquals(2,       lines.toList()[0].edge("quantity").value)
        assertEquals("A-100", lines.toList()[1].edge("orderNo").value)
        assertEquals("Pen",   lines.toList()[1].edge("product").value)
        assertEquals("A-200", lines.toList()[2].edge("orderNo").value)
        assertEquals("Lamp",  lines.toList()[2].edge("product").value)
    }

    // --- 2. flatMap ohne Aliases, mit parent() ---

    @Test
    fun flatMapOhneAliasMitParent() {
        val result = buildOrdersSource().transformFrom("""
            .orderLines[*] from .orders[*] flatMap .items[*] {
                .orderNo  = parent().orderNo
                .product  = .product
                .quantity = .quantity
            }
        """.trimIndent())

        val lines = result.findChild("orderLines") as NodeCollection
        assertEquals(3, lines.size())
        assertEquals("A-100", lines.toList()[0].edge("orderNo").value)
        assertEquals("Book",  lines.toList()[0].edge("product").value)
        assertEquals("A-200", lines.toList()[2].edge("orderNo").value)
        assertEquals("Lamp",  lines.toList()[2].edge("product").value)
    }

    // --- 3. root() im flatMap-Block ---

    @Test
    fun rootImFlatMapBlock() {
        val source = Node()
        source.edge("modelName").value = "ShopModel"
        val cls = source.edges("classes").add()
        cls.edge("name").value = "Order"
        val attr = cls.edges("attributes").add()
        attr.edge("name").value = "total"

        val result = source.transformFrom("""
            .propertyIndex[*] from .classes[*] as cls flatMap .attributes[*] as attr {
                .modelName = root().modelName
                .className = cls.name
                .property  = attr.name
            }
        """.trimIndent())

        val index = result.findChild("propertyIndex") as NodeCollection
        assertEquals(1, index.size())
        assertEquals("ShopModel", index.toList()[0].edge("modelName").value)
        assertEquals("Order",     index.toList()[0].edge("className").value)
        assertEquals("total",     index.toList()[0].edge("property").value)
    }

    // --- 4. Filter auf äußerer Collection ---

    @Test
    fun filterAufAeussererCollection() {
        val result = buildOrdersSource().transformFrom("""
            .orderLines[*] from .orders[?status=="open"] as order flatMap .items[*] as item {
                .orderNo = order.orderNo
                .product = item.product
            }
        """.trimIndent())

        val lines = result.findChild("orderLines") as NodeCollection
        assertEquals(2, lines.size())
        lines.toList().forEach { assertEquals("A-100", it.edge("orderNo").value) }
    }

    // --- 5. Filter auf innerer Collection ---

    @Test
    fun filterAufInnererCollection() {
        val result = buildOrdersSource().transformFrom("""
            .orderLines[*] from .orders[*] as order flatMap .items[?quantity>0] as item {
                .orderNo  = order.orderNo
                .product  = item.product
                .quantity = item.quantity
            }
        """.trimIndent())

        val lines = result.findChild("orderLines") as NodeCollection
        assertEquals(2, lines.size())
        assertEquals("Book", lines.toList()[0].edge("product").value)
        assertEquals("Lamp", lines.toList()[1].edge("product").value)
    }

    // --- 6. Predicate-Filter mit äußerem Alias ---

    @Test
    fun predicateFilterMitAeusseremAlias() {
        val registry = FunctionRegistry.withBuiltins().also {
            it.registerPredicate("isSpecial") { args ->
                val customerType = args[0] as? String
                val product      = args[1] as? String
                customerType == "vip" && product != null
            }
        }
        val result = buildOrdersSource().transformFrom("""
            .specialItems[*] from .orders[*] as order flatMap .items[?isSpecial(order.customerType, .product)] as item {
                .customerType = order.customerType
                .product      = item.product
            }
        """.trimIndent(), registry)

        val items = result.findChild("specialItems") as NodeCollection
        assertEquals(2, items.size())
        items.toList().forEach { assertEquals("vip", it.edge("customerType").value) }
        assertEquals("Book", items.toList()[0].edge("product").value)
        assertEquals("Pen",  items.toList()[1].edge("product").value)
    }

    // --- 7. Multi-Arg-Funktion im Blockkörper ---

    @Test
    fun multiArgFunktionImBlockkoerper() {
        val result = buildOrdersSource().transformFrom("""
            .orderLines[*] from .orders[*] as order flatMap .items[*] as item {
                .label = concat(order.orderNo, "-", item.product)
            }
        """.trimIndent())

        val lines = result.findChild("orderLines") as NodeCollection
        assertEquals("A-100-Book", lines.toList()[0].edge("label").value)
        assertEquals("A-100-Pen",  lines.toList()[1].edge("label").value)
        assertEquals("A-200-Lamp", lines.toList()[2].edge("label").value)
    }

    // --- 8. Nested Block innerhalb eines flatMap-Blocks ---

    @Test
    fun nestedBlockInnerhalbFlatMap() {
        val result = buildOrdersSource().transformFrom("""
            .lines[*] from .orders[*] as order flatMap .items[*] as item {
                .orderNo = order.orderNo
                .product = item.product

                .discounts[*] from .discounts[*] as discount {
                    .code    = discount.code
                    .amount  = discount.amount
                    .product = item.product
                    .orderNo = order.orderNo
                }
            }
        """.trimIndent())

        val lines = result.findChild("lines") as NodeCollection
        assertEquals(3, lines.size())

        val bookLine = lines.toList()[0]
        assertEquals("Book", bookLine.edge("product").value)
        val discounts = bookLine.findChild("discounts") as NodeCollection
        assertEquals(1, discounts.size())
        assertEquals("D1", discounts.toList()[0].edge("code").value)
        assertEquals(5,    discounts.toList()[0].edge("amount").value)
        assertEquals("Book",  discounts.toList()[0].edge("product").value)
        assertEquals("A-100", discounts.toList()[0].edge("orderNo").value)

        // Pen und Lamp haben keine Discounts — der verschachtelte Block wird per Null-Skip übersprungen.
        assertFalse(lines.toList()[1].hasEdge("discounts"))
        assertFalse(lines.toList()[2].hasEdge("discounts"))
    }

    // --- 9. Fehlende innere Collection ---

    @Test
    fun fehlendeInnereCollectionWirdUebersprungen() {
        val source = Node()
        val o1 = source.edges("orders").add()
        o1.edge("orderNo").value = "A-100"
        o1.edges("items").add().also { it.edge("product").value = "Book" }

        val o2 = source.edges("orders").add()
        o2.edge("orderNo").value = "A-999"
        // keine "items"-Collection für diese Order

        val result = source.transformFrom("""
            .orderLines[*] from .orders[*] as order flatMap .items[*] as item {
                .orderNo = order.orderNo
                .product = item.product
            }
        """.trimIndent())

        val lines = result.findChild("orderLines") as NodeCollection
        assertEquals(1, lines.size())
        assertEquals("A-100", lines.toList()[0].edge("orderNo").value)
        assertEquals("Book",  lines.toList()[0].edge("product").value)
    }

    // --- 10. Alias-Shadowing: äußerer == innerer Alias ---

    @Test
    fun aliasShadowingAeussererGleichInnererAlias() {
        assertFailsWith<IllegalStateException> {
            buildOrdersSource().transformFrom("""
                .lines[*] from .orders[*] as x flatMap .items[*] as x {
                    .value = x.orderNo
                }
            """.trimIndent())
        }
    }

    // --- 11. Alias-Shadowing eines umgebenden Alias ---

    @Test
    fun aliasShadowingUmgebenderAlias() {
        assertFailsWith<IllegalStateException> {
            buildOrdersSource().transformFrom("""
                .groups[*] from .orders[*] as group {
                    .lines[*] from .orders[*] as order flatMap .items[*] as group {
                        .x = .product
                    }
                }
            """.trimIndent())
        }
    }

    // --- 12. Verbotene Aliasnamen ---

    @Test
    fun aliasRootIstInFlatMapVerboten() {
        assertFailsWith<IllegalStateException> {
            buildOrdersSource().transformFrom("""
                .lines[*] from .orders[*] as root flatMap .items[*] as item {
                    .x = .product
                }
            """.trimIndent())
        }
    }

    @Test
    fun aliasParentIstInFlatMapVerboten() {
        assertFailsWith<IllegalStateException> {
            buildOrdersSource().transformFrom("""
                .lines[*] from .orders[*] as order flatMap .items[*] as parent {
                    .x = .product
                }
            """.trimIndent())
        }
    }

    // --- 13. Rückwärtskompatibilität ---

    @Test
    fun bestehendeBlockSyntaxOhneFlatMapFunktioniertUnveraendert() {
        val plain = buildOrdersSource().transformFrom("""
            .allOrders[*] from .orders[*] {
                .orderNo = .orderNo
            }
        """.trimIndent())
        val allOrders = plain.findChild("allOrders") as NodeCollection
        assertEquals(2, allOrders.size())
        assertEquals("A-100", allOrders.toList()[0].edge("orderNo").value)

        val withAlias = buildOrdersSource().transformFrom("""
            .allOrders[*] from .orders[*] as order {
                .orderNo = order.orderNo
            }
        """.trimIndent())
        val allOrders2 = withAlias.findChild("allOrders") as NodeCollection
        assertTrue(allOrders2.size() == 2)
        assertEquals("A-200", allOrders2.toList()[1].edge("orderNo").value)
    }
}
