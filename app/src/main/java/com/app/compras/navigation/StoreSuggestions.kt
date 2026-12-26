package com.app.compras.navigation

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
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

@Composable
internal fun StoreSuggestions(entries: List<ListEntry>, receipts: List<Receipt>, date: LocalDate) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    TextButton(onClick = { expanded = !expanded }) {
        Text(if (expanded) "Ocultar sugerencias por tienda" else "Dónde comprar los pendientes")
    }
    if (!expanded) return
    val choices = remember(entries,receipts,date) { storeChoices(entries,receipts,date) }
    Text("Último precio por sucursal registrado entre ${date.minusDays(7)} y $date.")
    val groups = choices.groupBy { choice ->
        choice.lowest.singleOrNull()?.purchase?.let { it.store.trim().lowercase() to it.branch.trim().lowercase() }
    }
    for ((store,items) in groups) {
        val heading = if (store == null) "Pendientes sin una única sucursal" else storeLabel(items.first().lowest.single().purchase)
        Text(heading, style = MaterialTheme.typography.titleMedium)
        for ((entry,lowest,count) in items) {
            Text("${entry.quantity} × ${entry.product}", style = MaterialTheme.typography.titleSmall)
            Text(when {
                count == 0 -> "Sin precio reciente para esta presentación"
                count == 1 -> "Una sucursal con precio registrado"
                lowest.size > 1 -> "Empate en el menor precio entre $count sucursales consultadas"
                else -> "Menor precio registrado entre $count sucursales"
            })
            for (offer in lowest) {
                Text(money(offer.unitCents) + " por unidad · " + money(subtotal(entry.quantity,offer.unitCents)) + " por la cantidad indicada")
                Text(observationLabel(offer.purchase,date))
            }
        }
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

@Composable
internal fun CompareBasket(entries: List<ListEntry>, receipts: List<Receipt>, date: LocalDate) {
    var open by rememberSaveable { mutableStateOf(false) }
    TextButton(onClick = { open = !open }) {
        Text(if (open) "Ocultar comparación de la lista" else "Comparar lista completa por sucursal")
    }
    if (!open) return
    val baskets = remember(entries,receipts,date) { basketPrices(entries,receipts,date) }
    Text("Incluye los artículos marcados como comprados. Precios registrados del ${date.minusDays(7)} al $date.")
    if (baskets.isEmpty()) {
        Text("Aún no hay precios recientes para estas presentaciones.")
        return
    }
    val complete = baskets.filter { it.missing.isEmpty() }
    val lowest = complete.firstOrNull()?.knownCents
    val tied = complete.count { it.knownCents == lowest } > 1
    if (complete.isEmpty()) Text("Ninguna sucursal tiene precios registrados para toda la lista.")
    for (basket in baskets) {
        Text(basket.label,style = MaterialTheme.typography.titleMedium)
        if (basket.missing.isEmpty()) {
            Text("Total estimado · " + money(basket.knownCents))
            if (complete.size > 1 && basket.knownCents == lowest)
                Text(if (tied) "Empate en el menor total" else "Menor total estimado")
        } else {
            Text("Subtotal conocido · " + money(basket.knownCents) + " · ${entries.size - basket.missing.size} de ${entries.size} artículos")
            Text("Falta precio de " + basket.missing.joinToString { it.product })
        }
    }
}
