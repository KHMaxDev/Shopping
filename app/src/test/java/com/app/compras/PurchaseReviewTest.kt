package com.app.compras

import com.app.compras.data.local.*
import com.app.compras.domain.shopping.*
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class PurchaseReviewTest {
    private val date = LocalDate.parse("2026-12-30")
    private fun entry(id: String, product: String, bought: Boolean = false) = ListEntry(id, "l", product, "1", bought)
    private fun receipt(id: String, store: String, daysAgo: Long, vararg lines: Triple<String, String, Long>, branch: String = "") = Receipt(
        Purchase(id, store, date.minusDays(daysAgo).toString(), lines.sumOf { subtotal(it.second, it.third) }, branch),
        lines.mapIndexed { i, (name, quantity, cents) -> PurchaseLine(id, i, name, quantity, cents) })

    @Test fun namesIgnoreAccentsSpacingAndCaseButKeepPresentations() {
        assertEquals(productKey("Leche 1 L"), productKey("  leche  1L "))
        assertEquals(productKey("JABON 200 g"), productKey("Jabón 200g"))
        assertNotEquals(productKey("Leche 1 L"), productKey("Leche 900 ml"))
        assertNotEquals(productKey("Caña"), productKey("Cana"))
        assertTrue(isOtherProducts("otros  productos"))
    }

    @Test fun abbreviatedTicketNamesAreProposedOnceAndNeverConfirmedAlone() {
        val entries = listOf(entry("1", "Leche 1 L"), entry("2", "Arroz 1 kg"), entry("3", "Pan"))
        val names = listOf("LECH LALA 1L", "Leche Alpura 1 L", "arroz 1kg", "PANTENE 400ML", "LECHE 900 ML")
        val links = linkToList(names.map { TicketProduct(it) }, entries)
        assertEquals(listOf("1", null, "2", null, null), links.map { it?.entry?.id })
        assertEquals(listOf(false, true), links.filterNotNull().map { it.confirmed })
    }

    @Test fun answersReleaseOrKeepTheListProduct() {
        val entries = listOf(entry("1", "Leche 1 L"))
        val declined = linkToList(listOf(TicketProduct("LECH LALA 1L", declined = true), TicketProduct("LECHE ALPURA 1L")), entries)
        assertNull(declined.first())
        assertEquals("1", declined.last()?.entry?.id)
        val accepted = linkToList(listOf(TicketProduct("LECHE ALPURA 1L"), TicketProduct("Leche 1 L", entryId = "1")), entries)
        assertNull(accepted.first())
        assertTrue(accepted.last()!!.confirmed)
    }

    @Test fun cheaperPriceUsesLatestPerStoreWithinNinetyDaysAndTheBoughtQuantity() {
        val current = receipt("now", "Súper Sol", 0, Triple("Arroz 1 kg", "2", 3000L), Triple("Leche 1 L", "1", 2800L), Triple("Sal", "1", 900L))
        val history = listOf(current,
            receipt("a", "Mercado", 5, Triple("arroz 1kg", "1", 2400L)),
            receipt("b", "Mercado", 20, Triple("Arroz 1 kg", "1", 1000L)),
            receipt("c", "Viejo", 91, Triple("Arroz 1 kg", "1", 500L)),
            receipt("d", "Límite", 90, Triple("Arroz 1 kg", "1", 2500L)),
            receipt("e", "Futuro", -1, Triple("Arroz 1 kg", "1", 100L)),
            receipt("f", "Regalo", 1, Triple("Arroz 1 kg", "1", 0L)),
            receipt("g", " súper sol ", 3, Triple("Arroz 1 kg", "1", 100L)),
            receipt("h", "Mercado", 5, Triple("Leche 1 L", "1", 2800L)))
        val (rice, milk, salt) = reviewPrices(current, history)
        assertEquals("a", rice.cheaper?.purchase?.id)
        assertEquals(1200L, rice.savedCents)
        assertNull(milk.cheaper)
        assertEquals(1, milk.comparedStores)
        assertEquals(0, salt.comparedStores)
    }

    @Test fun otherProductsAreNeitherComparedNorSuggested() {
        val current = receipt("now", "Sol", 0, Triple(otherProducts, "1", 900L))
        val history = listOf(current, receipt("a", "Luna", 1, Triple(otherProducts, "1", 100L)))
        assertEquals(0, reviewPrices(current, history).single().comparedStores)
        assertTrue(frequentProducts(emptyList(), history, date).isEmpty())
    }

    @Test fun budgetStatusPrefersMonthAndCountsPurchasesAndExpenses() {
        val history = listOf(receipt("a", "Sol", 0, Triple("Pan", "1", 1000L)), receipt("b", "Sol", 40, Triple("Pan", "1", 9000L)))
        val movements = listOf(Movement("m", date.toString(), false, 500, ""), Movement("i", date.toString(), true, 9000, ""))
        val month = budgetStatus(listOf(Budget("Diario/$date", 2000), Budget("Mensual/2026-12-01", 5000)), history, movements, date)!!
        assertEquals("Mensual", month.period)
        assertEquals(3500L, month.remaining)
        assertEquals(500L, budgetStatus(listOf(Budget("Diario/$date", 2000)), history, movements, date)!!.remaining)
        assertNull(budgetStatus(listOf(Budget("Diario/2026-12-29", 2000)), history, movements, date))
    }

    @Test fun currentListIsTheNewestWithPendingProducts() {
        val lists = listOf(ShoppingList("new", "Nueva"), ShoppingList("mid", "Media"), ShoppingList("old", "Vieja"))
        val entries = listOf(ListEntry("1", "new", "Pan", "1", true), ListEntry("2", "mid", "Sal", "1"), ListEntry("3", "mid", "Té", "1", true), ListEntry("4", "old", "Pan", "1"))
        val current = currentList(lists, entries)!!
        assertEquals("mid", current.list.id)
        assertEquals(listOf("2"), current.pending.map { it.id })
        assertNull(currentList(lists, emptyList()))
    }

    @Test fun daysReadAsPeopleSayThem() {
        assertEquals("25 de diciembre", dayText(LocalDate.parse("2026-12-25"), date))
        assertEquals("25 de diciembre de 2025", dayText(LocalDate.parse("2025-12-25"), date))
    }
}
