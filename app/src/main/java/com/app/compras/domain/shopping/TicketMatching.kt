package com.app.compras.domain.shopping

import com.app.compras.data.local.ListEntry
import java.math.BigDecimal

/** A purchased product and what the user answered about its relation to the list. */
internal data class TicketProduct(val name: String, val entryId: String = "", val declined: Boolean = false)
/** Only a [confirmed] link may rename the product or mark the entry as bought. */
internal data class ListLink(val entry: ListEntry, val confirmed: Boolean)

private val sizePattern = Regex("""^(\d+(?:[.,]\d+)?)(kg|kgs|g|gr|grs|ml|l|lt|lts)$""")
private val connectors = setOf("de", "del", "la", "el", "los", "las", "con", "en", "y", "para")

private class NameParts(name: String) {
    private val tokens = productKey(name).replace(Regex("""(\d)\s+(?=(?:kgs|grs?|lts?)\b)"""), "$1").split(Regex("""[\s·,;/()*-]+""")).filter { it.isNotEmpty() }
    val sizes = tokens.mapNotNull { token ->
        val (amount, unit) = sizePattern.matchEntire(token)?.destructured ?: return@mapNotNull null
        val value = BigDecimal(amount.replace(',', '.'))
        val small = unit.startsWith("g") || unit == "ml"
        (if (small) value.movePointLeft(3) else value).stripTrailingZeros() to (if ("l" in unit) "l" else "kg")
    }.toSet()
    val words = tokens.filter { token -> token.any(Char::isLetter) && !sizePattern.matches(token) && token !in connectors }
}

/** Tickets drop letters from a word but keep the first one: LECH, ARZ, HUEVO for huevos. */
private fun abbreviates(short: String, word: String): Boolean {
    if (short == word) return true
    if (short.length < 3 || short.first() != word.first()) return short == word.dropLast(1) && word.endsWith("s")
    if (short == word + "s" || short == word + "es") return true
    var at = 0
    for (letter in word) if (at < short.length && short[at] == letter) at++
    return at == short.length
}

private fun similarity(ticket: NameParts, listed: NameParts): Double {
    if (listed.words.isEmpty() || (ticket.sizes.isNotEmpty() && listed.sizes.isNotEmpty() && ticket.sizes != listed.sizes)) return 0.0
    val found = listed.words.map { word -> ticket.words.any { abbreviates(it, word) } }
    if (!found.first()) return 0.0
    val share = found.count { it }.toDouble() / found.size
    return if (share < 0.5) 0.0 else share + (if (ticket.sizes.isNotEmpty() && ticket.sizes == listed.sizes) 0.5 else 0.0)
}

/** Relates each product to at most one entry, and each entry to at most one product. */
internal fun linkToList(products: List<TicketProduct>, entries: List<ListEntry>): List<ListLink?> {
    val links = arrayOfNulls<ListLink>(products.size)
    val free = entries.associateBy { it.id }.toMutableMap()
    products.forEachIndexed { i, product -> free.remove(product.entryId)?.let { links[i] = ListLink(it, true) } }
    products.forEachIndexed { i, product ->
        if (links[i] != null || product.declined) return@forEachIndexed
        free.values.firstOrNull { productKey(it.product) == productKey(product.name) }?.let { free.remove(it.id); links[i] = ListLink(it, true) }
    }
    val listed = free.mapValues { NameParts(it.value.product) }
    products.indices.filter { links[it] == null && !products[it].declined }
        .flatMap { i -> val parts = NameParts(products[i].name); listed.map { (id, other) -> Triple(i, id, similarity(parts, other)) } }
        .filter { it.third > 0 }.sortedByDescending { it.third }
        .forEach { (i, id, _) -> if (links[i] == null) free.remove(id)?.let { links[i] = ListLink(it, false) } }
    return links.toList()
}
