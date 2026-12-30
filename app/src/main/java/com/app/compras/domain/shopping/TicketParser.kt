package com.app.compras.domain.shopping

import com.app.compras.data.local.*
import java.time.LocalDate

data class ScanDraft(val raw: String,val hash: String,val store: String,val date: String,val total: String,val lines: List<PurchaseLine>)

private val currency = """(?:[1-9]\d{0,2}(?:,\d{3}){1,2}(?:\.\d{2})?|\d{1,9}(?:[.,]\d{2})?)"""
private val totalLine = Regex("""(?i)^\s*(?:gran\s+)?total(?:\s+(?:a pagar|llevar\s+c/\s*iva|c/\s*iva|mxn|m\.n\.))?\s*[:$ ]*($currency)\s*$""")
private val itemLine = Regex("""^(.+?)\s+[$ ]*($currency)$""")
private val quantityLine = Regex("""^(\d+(?:[.,]\d{1,3})?)\s*[xX@]\s*(.+?)\s+[$ ]*($currency)$""")
private val productFirst = Regex("""^(.+?)\s+(\d+(?:[.,]\d{1,3})?)\s*[xX@]\s*[$ ]*($currency)$""")
private val summary = Regex("""(?i)\b(total|subtotal|iva|ieps|impuesto|efectivo|cambio|tarjeta|pago|ahorro|descuento|importe|saldo|redondeo|recibido)\b""")

internal fun parseTicket(raw: String,hash: String): ScanDraft {
    val rows = raw.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
    val header = rows.indexOfFirst { Regex("""(?i)(?:\b(?:cant?|cantidad)\b.*\b(?:art[ií]culos|descr\w*)\b|art[ií]culos.*(?:p\.?\s*u\.?|monto))""").containsMatchIn(it) }
    val candidates = rows.drop(header + 1)
    val total = candidates.firstNotNullOfOrNull { totalLine.matchEntire(it)?.groupValues?.get(1) }.orEmpty()
    val footer = Regex("""(?i)^(?:sub\s*t[o0]ta[l1i\]]|t[o0]ta[l1i\]]|pagos?\b|t[. ]?[cd]\b|[i1l][. ]*v[. ]*a\b|efectivo\b|recibido\b|cambio\b)""")
    val dateMatch = Regex("""\b(\d{4}|\d{2})[-/](\d{2})[-/](\d{4}|\d{2})\b""").find(raw)
    val monthNames = listOf("ene","feb","mar","abr","may","jun","jul","ago","sep","oct","nov","dic")
    val named = Regex("""(?i)\b(\d{1,2})\s+(?:de\s+)?([a-záé]{3})[a-záé]*\.?\s+(?:de\s+)?(\d{4})\b""").find(raw)
    val date = dateMatch?.destructured?.let { (a,b,c) -> runCatching {
        if (a.length == 4) LocalDate.of(a.toInt(),b.toInt(),c.toInt())
        else LocalDate.of(if (c.length == 2) 2000 + c.toInt() else c.toInt(),b.toInt(),a.toInt())
    }.getOrNull() } ?: named?.destructured?.let { (d,m,y) -> runCatching { LocalDate.of(y.toInt(),monthNames.indexOf(m.lowercase()) + 1,d.toInt()) }.getOrNull() }
    val lines = mutableListOf<PurchaseLine>()
    for (row in candidates.takeWhile { !footer.containsMatchIn(it) }) {
        if (summary.containsMatchIn(row)) continue
        val (description,extended) = itemLine.matchEntire(row)?.destructured ?: continue
        if (!description.any(Char::isLetter)) continue
        if (header < 0 && !extended.contains('.') && !extended.contains(',')) continue
        val explicit = quantityLine.matchEntire(description)
        val trailing = productFirst.matchEntire(description)
        val columns = if (explicit == null && trailing == null) Regex("""^(\d{1,4})\s+(.+?)$""").matchEntire(description) else null
        val extendedCents = amount(extended) ?: continue
        val quantity = (explicit?.groupValues?.get(1) ?: trailing?.groupValues?.get(2) ?: columns?.groupValues?.get(1))?.replace(',','.') ?: "1"
        val body = columns?.groupValues?.get(2) ?: description
        val unitColumn = if (columns != null) itemLine.matchEntire(body) else null
        val name = explicit?.groupValues?.get(2) ?: trailing?.groupValues?.get(1) ?: unitColumn?.groupValues?.get(1) ?: body.trimStart('·','•',' ')
        val unit = explicit?.groupValues?.get(3) ?: trailing?.groupValues?.get(3) ?: unitColumn?.groupValues?.get(2)
        val price = if (unit != null) amount(unit) ?: continue else if (columns != null) {
            val count = quantity.toLong()
            if (count == 0L || extendedCents % count != 0L) continue
            extendedCents / count
        } else extendedCents
        if (runCatching { subtotal(quantity,price) }.getOrNull() != amount(extended)) continue
        lines += PurchaseLine("",lines.size,name,quantity,price)
    }
    val store = rows.take(6).map { it.replace(Regex("""(?i)\bORD\s*[:#].*$"""), "").trim() }.firstOrNull { it.any(Char::isLetter) && !summary.containsMatchIn(it) && !itemLine.matches(it) }.orEmpty()
    return ScanDraft(raw,hash,store,date?.toString().orEmpty(),total,lines)
}
