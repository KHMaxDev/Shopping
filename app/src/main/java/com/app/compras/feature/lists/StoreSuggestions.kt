package com.app.compras.feature.lists

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import com.app.compras.core.designsystem.*
import com.app.compras.data.local.*
import com.app.compras.domain.shopping.*
import java.time.LocalDate

@Composable
internal fun StoreSuggestions(entries: List<ListEntry>, receipts: List<Receipt>, date: LocalDate) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    TextButton(onClick = { expanded = !expanded }) {
        Text(if (expanded) "Ocultar sugerencias por tienda" else "Dónde comprar los pendientes")
    }
    if (!expanded) return
    val choices = remember(entries,receipts,date) { storeChoices(entries,receipts,date) }
    Text("Último precio por sucursal registrado entre ${date.minusDays(7)} y $date.")
    val groups = choices.groupBy { choice ->
        choice.lowest.singleOrNull()?.purchase?.let { it.store.trim().lowercase() to it.branch.trim().lowercase() }
    }
    for ((store,items) in groups) {
        val heading = if (store == null) "Pendientes sin una única sucursal" else storeLabel(items.first().lowest.single().purchase)
        Text(heading, style = MaterialTheme.typography.titleMedium)
        for ((entry,lowest,count) in items) {
            Text("${entry.quantity} × ${entry.product}", style = MaterialTheme.typography.titleSmall)
            Text(when {
                count == 0 -> "Sin precio reciente para esta presentación"
                count == 1 -> "Una sucursal con precio registrado"
                lowest.size > 1 -> "Empate en el menor precio entre $count sucursales consultadas"
                else -> "Menor precio registrado entre $count sucursales"
            })
            for (offer in lowest) {
                Text(money(offer.unitCents) + " por unidad · " + money(subtotal(entry.quantity,offer.unitCents)) + " por la cantidad indicada")
                Text(observationLabel(offer.purchase,date))
            }
        }
    }
}



@Composable
internal fun CompareBasket(entries: List<ListEntry>, receipts: List<Receipt>, date: LocalDate) {
    var open by rememberSaveable { mutableStateOf(false) }
    TextButton(onClick = { open = !open }) {
        Text(if (open) "Ocultar comparación de la lista" else "Comparar lista completa por sucursal")
    }
    if (!open) return
    val baskets = remember(entries,receipts,date) { basketPrices(entries,receipts,date) }
    Text("Incluye los artículos marcados como comprados. Precios registrados del ${date.minusDays(7)} al $date.")
    if (baskets.isEmpty()) {
        Text("Aún no hay precios recientes para estas presentaciones.")
        return
    }
    val complete = baskets.filter { it.missing.isEmpty() }
    val lowest = complete.firstOrNull()?.knownCents
    val tied = complete.count { it.knownCents == lowest } > 1
    if (complete.isEmpty()) Text("Ninguna sucursal tiene precios registrados para toda la lista.")
    for (basket in baskets) {
        Text(basket.label,style = MaterialTheme.typography.titleMedium)
        if (basket.missing.isEmpty()) {
            Text("Total estimado · " + money(basket.knownCents))
            if (complete.size > 1 && basket.knownCents == lowest)
                Text(if (tied) "Empate en el menor total" else "Menor total estimado")
        } else {
            Text("Subtotal conocido · " + money(basket.knownCents) + " · ${entries.size - basket.missing.size} de ${entries.size} artículos")
            Text("Falta precio de " + basket.missing.joinToString { it.product })
        }
    }
}
