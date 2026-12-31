package com.app.compras.feature.purchases

import androidx.compose.runtime.saveable.listSaver
import com.app.compras.data.local.PurchaseLine
import com.app.compras.data.local.subtotal
import com.app.compras.domain.shopping.*

/** A product under review. [entryId] is the list entry it was accepted as; [declined] means it was not the proposed one. */
internal data class DraftLine(val product: String, val quantity: String, val cents: Long, val category: String = unclassified,
    val entryId: String = "", val declined: Boolean = false) {
    val total get() = subtotal(quantity, cents)
}

/** Text typed next to a list entry. Without a price the entry is not part of the purchase. */
internal data class ListPrice(val quantity: String, val price: String)

internal fun PurchaseLine.draft() = DraftLine(product, quantity, unitCents, category)

internal val draftSaver = listSaver<List<DraftLine>, String>(
    save = { lines -> lines.flatMap { listOf(it.product, it.quantity, it.cents.toString(), it.category, it.entryId, it.declined.toString()) } },
    restore = { saved -> saved.chunked(6).map { DraftLine(it[0], it[1], it[2].toLong(), it[3], it[4], it[5].toBoolean()) } })

internal val priceSaver = listSaver<Map<String, ListPrice>, String>(
    save = { prices -> prices.flatMap { (id, value) -> listOf(id, value.quantity, value.price) } },
    restore = { saved -> saved.chunked(3).associate { it[0] to ListPrice(it[1], it[2]) } })

/** The quantity with a decimal point, or null when it cannot be bought. */
internal fun validQuantity(text: String): String? = text.trim().replace(',', '.').takeIf { runCatching { subtotal(it, 0) }.isSuccess }
