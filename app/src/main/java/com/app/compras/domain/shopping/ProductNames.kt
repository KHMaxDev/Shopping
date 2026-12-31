package com.app.compras.domain.shopping

import java.text.Normalizer

/** Name stored for the part of a ticket the user chose not to break down. Saved as data: renaming it needs a migration. */
internal const val otherProducts = "Otros productos"

private val accents = Regex("[\\u0300\\u0301\\u0308]")
private val unitSpace = Regex("""(\d)\s+(?=(?:kg|g|ml|l|pzas?|piezas?)\b)""")

/** Compares names regardless of case, accents and spacing. The ñ and the presentation still count. */
internal fun productKey(name: String): String {
    val plain = Normalizer.normalize(name.trim().lowercase(), Normalizer.Form.NFD).replace(accents, "")
    return Normalizer.normalize(plain, Normalizer.Form.NFC).replace(Regex("""\s+"""), " ").replace(unitSpace, "$1")
}

internal fun isOtherProducts(name: String) = productKey(name) == productKey(otherProducts)
