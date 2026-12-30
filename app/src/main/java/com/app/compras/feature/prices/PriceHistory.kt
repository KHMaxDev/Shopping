package com.app.compras.feature.prices

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.app.compras.R
import com.app.compras.core.designsystem.*
import com.app.compras.data.local.*
import com.app.compras.domain.shopping.*
import com.app.compras.feature.purchases.PurchasesViewModel
import java.math.RoundingMode
import java.time.LocalDate

private const val allStores = ""

private class PriceRow(val purchase: Purchase,val line: PurchaseLine,val quote: UnitQuote? = null) {
    val key = purchase.id + "/" + line.position
}

@Composable
internal fun observationText(p: Purchase,today: LocalDate): String {
    val age = when (priceAge(p,today)) {
        PriceAge.FUTURE -> stringResource(R.string.fecha_futura)
        PriceAge.TODAY -> stringResource(R.string.reciente)
        PriceAge.RECENT -> stringResource(R.string.referencia_reciente)
        PriceAge.VERIFY -> stringResource(R.string.por_verificar)
        PriceAge.OLD -> stringResource(R.string.antiguo)
    }
    val source = if (p.ticketHash == null) stringResource(R.string.compra_manual) else stringResource(R.string.ticket_escaneado)
    return listOf(p.date,storeLabel(p),source,age).joinToString(" · ")
}

@Composable
internal fun PriceHistory(purchases: PurchasesViewModel) {
    val receipts by purchases.receipts.collectAsStateWithLifecycle()
    val stores = remember(receipts) { receipts.map { storeLabel(it.purchase) }.distinct().sorted() }
    var selected by rememberSaveable { mutableStateOf(allStores) }
    var product by rememberSaveable { mutableStateOf("") }
    val today = today()
    val query = product.trim()
    val observations = remember(receipts,selected,query) {
        receipts.filter { selected == allStores || storeLabel(it.purchase) == selected }
            .flatMap { receipt -> receipt.lines.sortedBy { it.position }.filter { it.product.contains(query,true) }.map { PriceRow(receipt.purchase,it) } }
    }
    val comparisons = remember(observations,today) {
        observations.filter { it.purchase.date <= today.toString() }
            .distinctBy { Triple(it.purchase.store,it.purchase.branch,it.line.product.trim().lowercase()) }
            .mapNotNull { row -> unitQuote(row.line.product,row.line.unitCents)?.let { PriceRow(row.purchase,row.line,it) } }
            .groupBy { it.quote!!.product to it.quote.unit }
            .map { (group,offers) -> group to offers.sortedBy { it.quote!!.cents } }
    }
    LazyPage {
        item(key = "title") { Text(stringResource(R.string.precios_de_mis_compras),style = MaterialTheme.typography.headlineMedium) }
        if (receipts.isEmpty()) {
            item(key = "empty") { Text(stringResource(R.string.registra_una_compra_con_productos_para)) }
            return@LazyPage
        }
        item(key = "filters") {
            Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                val all = stringResource(R.string.todos_los_establecimientos)
                SelectValue(stringResource(R.string.establecimiento),selected.ifEmpty { all },listOf(all) + stores) { selected = if (it == all) allStores else it }
                OutlinedTextField(product,{ product = it },singleLine = true,label = { Text(stringResource(R.string.producto_marca_o_presentacion)) })
                if (observations.isEmpty()) Text(stringResource(R.string.sin_precios_registrados_para_esta_seleccion))
            }
        }
        comparisons.forEach { (group,offers) ->
            item(key = "group/${group.first}/${group.second}",contentType = "group") {
                Text(stringResource(R.string.comparar_por,group.first,group.second),style = MaterialTheme.typography.titleMedium)
            }
            items(offers,key = { "offer/" + it.key },contentType = { "row" }) { row ->
                val quote = row.quote!!
                val normalized = quote.cents.movePointLeft(2).setScale(2,RoundingMode.HALF_UP)
                Column {
                    Text("${row.line.product} · $$normalized/${quote.unit}")
                    Text(observationText(row.purchase,today))
                }
            }
        }
        if (observations.isNotEmpty()) item(key = "history") { Text(stringResource(R.string.historial_de_precios),style = MaterialTheme.typography.titleLarge) }
        items(observations,key = { it.key },contentType = { "row" }) { row ->
            Column {
                Text(stringResource(R.string.por_unidad,row.line.product,money(row.line.unitCents)),style = MaterialTheme.typography.titleMedium)
                Text(observationText(row.purchase,today))
            }
        }
    }
}
