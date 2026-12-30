package com.app.compras.domain.shopping

import com.app.compras.data.local.*
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.temporal.ChronoUnit

internal const val unclassified = "Sin clasificar"
internal val categories = listOf(unclassified,"Alimentos","Bebidas","Limpieza","Higiene","Salud","Hogar","Otros")
internal val storeTypes = listOf(unclassified,"Supermercado","Mercado","Tianguis","Tienda de abarrotes","Comercio informal","Otro")
internal fun storeLabel(p: Purchase) = listOf(p.store,p.branch).filter { it.isNotBlank() }.joinToString(" · ")

internal data class UnitQuote(val product: String, val unit: String, val cents: BigDecimal)

private val presentation = Regex("""^(.+?)\s+(\d+(?:[.,]\d+)?)\s*(kg|g|ml|l|pzas?|piezas?)\.?$""", RegexOption.IGNORE_CASE)

internal fun unitQuote(name: String, cents: Long): UnitQuote? {
    val match = presentation.matchEntire(name.trim()) ?: return null
    val product = match.groupValues[1].trim()
    if (Regex("""\d\s*[x×]\s*$""", RegexOption.IGNORE_CASE).containsMatchIn(product)) return null
    val size = match.groupValues[2].replace(',', '.').toBigDecimal()
    if (size.signum() <= 0) return null
    val unit = match.groupValues[3].lowercase()
    val base = if (unit in listOf("ml","g")) size.movePointLeft(3) else size
    val dimension = when (unit) {
        "kg","g" -> "kg"
        "l","ml" -> "L"
        else -> "pieza"
    }
    return UnitQuote(product.lowercase(),dimension,cents.toBigDecimal().divide(base,8,RoundingMode.HALF_UP))
}

internal fun observationLabel(p: Purchase, today: LocalDate): String {
    val days = ChronoUnit.DAYS.between(LocalDate.parse(p.date),today)
    val age = when {
        days < 0 -> "Fecha futura"
        days == 0L -> "Reciente"
        days < 4 -> "Referencia reciente"
        days <= 7 -> "Por verificar"
        else -> "Antiguo"
    }
    val source = if (p.ticketHash == null) "Compra manual" else "Ticket escaneado"
    return listOf(p.date,storeLabel(p),source,age).joinToString(" · ")
}
