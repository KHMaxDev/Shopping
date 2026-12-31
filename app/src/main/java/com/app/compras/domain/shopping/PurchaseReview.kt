package com.app.compras.domain.shopping

import com.app.compras.data.local.*
import java.time.LocalDate

private const val comparisonDays = 90L

/** What is known about other stores for a purchased product. [savedCents] is the difference for the quantity bought. */
internal data class LinePrice(val line: PurchaseLine, val comparedStores: Int, val cheaper: StoreOffer?, val savedCents: Long)

private fun storeKey(p: Purchase) = p.store.trim().lowercase() to p.branch.trim().lowercase()

/** Compares with the latest price of every other store in the 90 days before the purchase. */
internal fun reviewPrices(receipt: Receipt, receipts: List<Receipt>): List<LinePrice> {
    val date = LocalDate.parse(receipt.purchase.date)
    val dates = date.minusDays(comparisonDays).toString()..date.toString()
    val prices = mutableMapOf<String, MutableMap<Pair<String,String>, StoreOffer>>()
    for ((purchase, lines) in receipts.filter { it.purchase.date in dates }.sortedByDescending { it.purchase.date }) {
        if (storeKey(purchase) == storeKey(receipt.purchase)) continue
        for (line in lines.sortedBy { it.position }) if (line.unitCents > 0 && !isOtherProducts(line.product))
            prices.getOrPut(productKey(line.product)) { mutableMapOf() }.putIfAbsent(storeKey(purchase), StoreOffer(purchase, line.unitCents))
    }
    return receipt.lines.sortedBy { it.position }.map { line ->
        val offers = prices[productKey(line.product)]?.values.orEmpty()
        val cheaper = offers.minByOrNull { it.unitCents }?.takeIf { it.unitCents < line.unitCents }
        LinePrice(line, offers.size, cheaper, cheaper?.let { subtotal(line.quantity, line.unitCents) - subtotal(line.quantity, it.unitCents) } ?: 0L)
    }
}

internal data class BudgetStatus(val period: String, val limit: Long, val spent: Long) { val remaining get() = limit - spent }

/** The budget in force on [date]. With several, the one people plan with most: month first. */
internal fun budgetStatus(budgets: List<Budget>, receipts: List<Receipt>, movements: List<Movement>, date: LocalDate): BudgetStatus? {
    for (period in listOf("Mensual","Quincenal","Semanal","Anual","Diario")) {
        val (start,end) = periodDates(date,period)
        val budget = budgetFor(budgets,period,start) ?: continue
        return BudgetStatus(period, budget.cents, dailyTotals(start,end,receipts,movements).sumOf { it.spent })
    }
    return null
}
