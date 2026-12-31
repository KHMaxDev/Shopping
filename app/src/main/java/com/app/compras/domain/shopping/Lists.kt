package com.app.compras.domain.shopping

import com.app.compras.data.local.*
import java.time.LocalDate

private val quantityPrefix = Regex("""^(\d+(?:[.,]\d+)?)(?:[x×]\s*|\s+×\s*|\s+x\s+|\s+)(.+)$""", RegexOption.IGNORE_CASE)

internal fun parseListRow(row: String): Pair<String,String>? {
    val text = row.trim().trimStart('•').trim()
    if (text.isEmpty() || Regex("""^[+-]\d""").containsMatchIn(text)) return null
    val match = quantityPrefix.matchEntire(text)
    val quantity = match?.groupValues?.get(1)?.replace(',', '.') ?: "1"
    val product = match?.groupValues?.get(2)?.trim() ?: text
    return if (runCatching { subtotal(quantity, 0) }.isSuccess && product.any(Char::isLetter)) product to quantity else null
}

internal fun estimateEntries(entries: List<ListEntry>, receipts: List<Receipt>, date: LocalDate): List<Long> {
    val prices = receipts.filter { it.purchase.date <= date.toString() }.sortedByDescending { it.purchase.date }
        .flatMap { it.lines.sortedBy { line -> line.position } }.distinctBy { productKey(it.product) }
        .associate { productKey(it.product) to it.unitCents }
    return entries.mapNotNull { entry -> prices[productKey(entry.product)]?.let { subtotal(entry.quantity,it) } }
}
internal data class FrequentProduct(val name: String, val purchases: Int, val lastDate: String)

internal fun frequentProducts(entries: List<ListEntry>, receipts: List<Receipt>, date: LocalDate): List<FrequentProduct> {
    val listed = entries.map { productKey(it.product) }.toSet()
    val period = date.minusDays(89).toString()..date.toString()
    val products = mutableMapOf<String, FrequentProduct>()
    for (receipt in receipts.filter { it.purchase.date in period }.sortedByDescending { it.purchase.date }) {
        val names = receipt.lines.map { it.product.trim() }.filterNot(::isOtherProducts).distinctBy(::productKey)
        for (name in names) {
            val key = productKey(name)
            if (key in listed || key.isEmpty()) continue
            val existing = products[key]
            products[key] = existing?.copy(purchases = existing.purchases + 1)
                ?: FrequentProduct(name, 1, receipt.purchase.date)
        }
    }
    return products.values.filter { it.purchases >= 2 }
        .sortedWith(compareByDescending<FrequentProduct> { it.purchases }.thenByDescending { it.lastDate }.thenBy { it.name })
        .take(5)
}

private val spokenQuantities = mapOf(
    "un" to "1", "una" to "1", "uno" to "1", "dos" to "2", "tres" to "3",
    "cuatro" to "4", "cinco" to "5", "seis" to "6", "siete" to "7",
    "ocho" to "8", "nueve" to "9", "diez" to "10"
)
private val nextQuantity = spokenQuantities.keys.joinToString("|")
private val itemSeparator = Regex(
    """[;\n]+|,(?!\d)|\bsiguiente art[íi]culo\b|\s+y\s+(?=(?:$nextQuantity|\d+(?:[.,]\d+)?)\s+\S)""",
    RegexOption.IGNORE_CASE
)

internal fun dictatedRows(text: String): String = itemSeparator.split(text)
    .map { it.trim().trimEnd('.').trim() }
    .filter { it.isNotEmpty() }
    .joinToString("\n") { row ->
        val parts = row.split(Regex("""\s+"""), limit = 2)
        val quantity = spokenQuantities[parts.first().lowercase()]
        if (quantity != null && parts.size == 2) "$quantity x ${parts.last()}" else row
    }

internal data class PendingList(val list: ShoppingList, val pending: List<ListEntry>)

/** The newest list that still has something to buy. [lists] come newest first. */
internal fun currentList(lists: List<ShoppingList>, entries: List<ListEntry>): PendingList? {
    val pending = entries.filterNot { it.bought }.groupBy { it.listId }
    return lists.firstOrNull { it.id in pending }?.let { PendingList(it, pending.getValue(it.id)) }
}
