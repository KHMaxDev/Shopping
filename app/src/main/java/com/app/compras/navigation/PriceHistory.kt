package com.app.compras.navigation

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
            OutlinedTextField(product,{ product = it },singleLine = true,label = { Text("Buscar producto") })
            val observations = receipts.filter { selected == all || storeLabel(it.purchase) == selected }
                .flatMap { receipt -> receipt.lines.sortedBy { it.position }.filter { it.product.contains(product.trim(),true) }.map { receipt.purchase to it } }
            if (observations.isEmpty()) Text("Sin precios registrados para esta selección.")
            observations.forEach { (purchase,line) ->
                Text(line.product + " · " + money(line.unitCents) + " por unidad",style = MaterialTheme.typography.titleMedium)
                Text(listOf(purchase.date,storeLabel(purchase),purchase.storeType,line.category).joinToString(" · "))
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
