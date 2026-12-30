package com.app.compras.feature.prices

import com.app.compras.feature.purchases.PurchasesViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import com.app.compras.core.designsystem.*
import com.app.compras.data.local.*
import com.app.compras.domain.shopping.*
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@Composable
internal fun PriceHistory(purchases: PurchasesViewModel) {
    val receipts by purchases.receipts.collectAsStateWithLifecycle()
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
