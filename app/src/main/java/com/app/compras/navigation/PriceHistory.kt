package com.app.compras.navigation

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import com.app.compras.core.designsystem.Page
import com.app.compras.data.local.*

internal const val unclassified = "Sin clasificar"
internal val categories = listOf(unclassified,"Alimentos","Bebidas","Limpieza","Higiene","Salud","Hogar","Otros")
internal val storeTypes = listOf(unclassified,"Supermercado","Mercado","Tianguis","Tienda de abarrotes","Comercio informal","Otro")
internal fun storeLabel(p: Purchase) = listOf(p.store,p.branch).filter { it.isNotBlank() }.joinToString(" · ")

@Composable
internal fun SelectValue(label: String,value: String,options: List<String>,select: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { open = true }) { Text("$label · $value ▾") }
        DropdownMenu(open,{ open = false }) {
            options.forEach { item -> DropdownMenuItem(text = { Text(item) },onClick = { open = false; select(item) }) }
        }
    }
}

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
@Composable
internal fun PriceHistory() {
    val dao = LocalShopping.current
    val receipts by remember(dao) { dao.receipts() }.collectAsState(emptyList())
    val stores = receipts.map { storeLabel(it.purchase) }.distinct().sorted()
    val all = "Todos los establecimientos"
    var selected by rememberSaveable { mutableStateOf(all) }
    var product by rememberSaveable { mutableStateOf("") }
    Page {
        Text("Precios de mis compras",style = MaterialTheme.typography.headlineMedium)
        if (receipts.isEmpty()) Text("Registra una compra con productos para consultar sus precios.")
        else {
            SelectValue("Establecimiento",selected,listOf(all) + stores) { selected = it }
            OutlinedTextField(product,{ product = it },singleLine = true,label = { Text("Producto, marca o presentación") })
            val observations = receipts.filter { selected == all || storeLabel(it.purchase) == selected }
                .flatMap { receipt -> receipt.lines.sortedBy { it.position }.filter { it.product.contains(product.trim(),true) }.map { receipt.purchase to it } }
            if (observations.isEmpty()) Text("Sin precios registrados para esta selección.")
            val today = today()
            val comparisons = observations.filter { it.first.date <= today.toString() }
                .distinctBy { (p,line) -> Triple(p.store,p.branch,line.product.trim().lowercase()) }
                .mapNotNull { (p,line) -> unitQuote(line.product,line.unitCents)?.let { Triple(p,line,it) } }
                .groupBy { (_,_,quote) -> quote.product to quote.unit }
            comparisons.forEach { (group,offers) ->
                Text("Comparar ${group.first} por ${group.second}",style = MaterialTheme.typography.titleMedium)
                offers.sortedBy { it.third.cents }.forEach { (p,line,quote) ->
                    val normalized = quote.cents.movePointLeft(2).setScale(2,RoundingMode.HALF_UP)
                    Text("${line.product} · $$normalized/${quote.unit}")
                    Text(observationLabel(p,today))
                }
            }
            if (observations.isNotEmpty()) Text("Historial de precios",style = MaterialTheme.typography.titleLarge)
            observations.forEach { (purchase,line) ->
                Text(line.product + " · " + money(line.unitCents) + " por unidad",style = MaterialTheme.typography.titleMedium)
                Text(observationLabel(purchase,today))
            }
        }
    }
}

internal fun spendingGroups(purchases: List<Receipt>,entries: List<Movement>,byCategory: Boolean): Map<String,Long> {
    val totals = mutableMapOf<String,Long>()
    fun add(key: String,cents: Long) { totals[key] = totals.getOrDefault(key,0L) + cents }
    purchases.forEach { receipt ->
        when {
            !byCategory -> add(storeLabel(receipt.purchase),receipt.purchase.cents)
            receipt.lines.isEmpty() -> add(unclassified,receipt.purchase.cents)
            else -> receipt.lines.forEach { add(it.category,subtotal(it.quantity,it.unitCents)) }
        }
    }
    entries.filterNot { it.income }.forEach { add(if (byCategory) unclassified else "Sin establecimiento",it.cents) }
    return totals
}

@Composable
internal fun SpendingBreakdown(purchases: List<Receipt>,entries: List<Movement>) {
    var group by rememberSaveable { mutableStateOf("Categoría") }
    SelectValue("Desglose del gasto",group,listOf("Categoría","Establecimiento")) { group = it }
    val totals = spendingGroups(purchases,entries,group == "Categoría")
    if (totals.isEmpty()) Text("Sin gastos en este periodo.")
    totals.entries.sortedByDescending { it.value }.forEach { Text(it.key + " · " + money(it.value)) }
}



