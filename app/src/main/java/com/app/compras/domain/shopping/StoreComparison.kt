package com.app.compras.domain.shopping

import com.app.compras.data.local.*
import java.time.LocalDate

internal data class StoreOffer(val purchase: Purchase, val unitCents: Long)
internal data class StoreChoice(val entry: ListEntry, val lowest: List<StoreOffer>, val storeCount: Int)

private fun recentBranchPrices(entries: List<ListEntry>, receipts: List<Receipt>, today: LocalDate): Map<String,Map<Pair<String,String>,StoreOffer>> {
    val products = entries.map { it.product.trim().lowercase() }.toSet()
    val dates = today.minusDays(7).toString()..today.toString()
    val prices = mutableMapOf<String, MutableMap<Pair<String,String>,StoreOffer>>()
    // The DAO returns newest purchases first within a date. Stable sorting preserves that order.
    for ((purchase, lines) in receipts.filter { it.purchase.date in dates }.sortedByDescending { it.purchase.date }) {
        val store = purchase.store.trim().lowercase() to purchase.branch.trim().lowercase()
        for (line in lines.sortedBy { it.position }) {
            val name = line.product.trim().lowercase()
            if (name in products) prices.getOrPut(name) { mutableMapOf() }
                .putIfAbsent(store, StoreOffer(purchase, line.unitCents))
        }
    }
    return prices
}

internal fun storeChoices(entries: List<ListEntry>, receipts: List<Receipt>, today: LocalDate): List<StoreChoice> {
    val pending = entries.filterNot { it.bought }
    val prices = recentBranchPrices(pending, receipts, today)
    return pending.map { entry ->
        val offers = prices[entry.product.trim().lowercase()]?.values.orEmpty()
        val minimum = offers.minOfOrNull { it.unitCents }
        StoreChoice(entry, offers.filter { it.unitCents == minimum }.sortedBy { storeLabel(it.purchase) }, offers.size)
    }
}

internal data class BasketPrice(val label: String, val knownCents: Long, val missing: List<ListEntry>)

internal fun basketPrices(entries: List<ListEntry>, receipts: List<Receipt>, date: LocalDate): List<BasketPrice> {
    val prices = recentBranchPrices(entries,receipts,date)
    val branches = prices.values.flatMap { it.entries }.associate { it.key to storeLabel(it.value.purchase) }
    return branches.map { (branch,label) ->
        var known = 0L
        val missing = mutableListOf<ListEntry>()
        for (entry in entries) {
            val offer = prices[entry.product.trim().lowercase()]?.get(branch)
            if (offer == null) missing.add(entry) else known += subtotal(entry.quantity,offer.unitCents)
        }
        BasketPrice(label,known,missing)
    }.sortedWith(compareBy<BasketPrice> { it.missing.size }.thenBy { it.knownCents }.thenBy { it.label })
}
