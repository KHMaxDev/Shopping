package com.app.compras.feature.lists

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.res.stringResource
import com.app.compras.R
import com.app.compras.core.designsystem.*
import com.app.compras.data.local.*
import com.app.compras.domain.shopping.*
import com.app.compras.feature.prices.observationText
import java.time.LocalDate

@Composable
internal fun StoreSuggestions(entries: List<ListEntry>, receipts: List<Receipt>, date: LocalDate) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    TextButton(onClick = { expanded = !expanded }) {
        Text(if (expanded) stringResource(R.string.ocultar_sugerencias_por_tienda) else stringResource(R.string.donde_comprar_los_pendientes))
    }
    if (!expanded) return
    val choices = remember(entries,receipts,date) { storeChoices(entries,receipts,date) }
    Text(stringResource(R.string.ultimo_precio_por_sucursal_registrado_entre,date.minusDays(7),date))
    val groups = choices.groupBy { choice ->
        choice.lowest.singleOrNull()?.purchase?.let { it.store.trim().lowercase() to it.branch.trim().lowercase() }
    }
    for ((store,items) in groups) {
        val heading = if (store == null) stringResource(R.string.pendientes_sin_una_unica_sucursal) else storeLabel(items.first().lowest.single().purchase)
        Text(heading, style = MaterialTheme.typography.titleMedium)
        for ((entry,lowest,count) in items) {
            Text("${entry.quantity} × ${entry.product}", style = MaterialTheme.typography.titleSmall)
            Text(when {
                count == 0 -> stringResource(R.string.sin_precio_reciente_para_esta_presentacion)
                count == 1 -> stringResource(R.string.una_sucursal_con_precio_registrado)
                lowest.size > 1 -> stringResource(R.string.empate_en_el_menor_precio_entre,count)
                else -> stringResource(R.string.menor_precio_registrado_entre_sucursales,count)
            })
            for (offer in lowest) {
                Text(stringResource(R.string.por_unidad_por_la_cantidad_indicada,money(offer.unitCents),money(subtotal(entry.quantity,offer.unitCents))))
                Text(observationText(offer.purchase,date))
            }
        }
    }
}



@Composable
internal fun CompareBasket(entries: List<ListEntry>, receipts: List<Receipt>, date: LocalDate) {
    var open by rememberSaveable { mutableStateOf(false) }
    TextButton(onClick = { open = !open }) {
        Text(if (open) stringResource(R.string.ocultar_comparacion_de_la_lista) else stringResource(R.string.comparar_lista_completa_por_sucursal))
    }
    if (!open) return
    val baskets = remember(entries,receipts,date) { basketPrices(entries,receipts,date) }
    Text(stringResource(R.string.incluye_los_articulos_marcados_como_comprados,date.minusDays(7),date))
    if (baskets.isEmpty()) {
        Text(stringResource(R.string.aun_no_hay_precios_recientes_para))
        return
    }
    val complete = baskets.filter { it.missing.isEmpty() }
    val lowest = complete.firstOrNull()?.knownCents
    val tied = complete.count { it.knownCents == lowest } > 1
    if (complete.isEmpty()) Text(stringResource(R.string.ninguna_sucursal_tiene_precios_registrados_para))
    for (basket in baskets) {
        Text(basket.label,style = MaterialTheme.typography.titleMedium)
        if (basket.missing.isEmpty()) {
            Text(stringResource(R.string.total_estimado,money(basket.knownCents)))
            if (complete.size > 1 && basket.knownCents == lowest)
                Text(if (tied) stringResource(R.string.empate_en_el_menor_total) else stringResource(R.string.menor_total_estimado))
        } else {
            Text(stringResource(R.string.subtotal_conocido_de_articulos,money(basket.knownCents),entries.size - basket.missing.size,entries.size))
            Text(stringResource(R.string.falta_precio_de,basket.missing.joinToString { it.product }))
        }
    }
}
