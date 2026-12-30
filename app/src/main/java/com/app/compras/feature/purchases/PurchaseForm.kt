package com.app.compras.feature.purchases

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.app.compras.R
import com.app.compras.core.designsystem.*
import com.app.compras.data.local.*
import com.app.compras.domain.shopping.*
import java.math.BigDecimal
import java.text.NumberFormat
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.launch

@Composable
private fun Suggestions(names: List<String>, query: String, select: (String) -> Unit) {
    if (query.isBlank()) return
    names.distinct().filter { it.contains(query, true) && it != query }.take(5).forEach {
        TextButton(onClick = { select(it) }) { Text(it) }
    }
}

@Composable
fun PurchaseForm(purchases: PurchasesViewModel, existing: Receipt? = null, scan: ScanDraft? = null, home: () -> Unit, back: () -> Unit, done: () -> Unit) {
    val res = LocalResources.current
    val receipts by purchases.receipts.collectAsStateWithLifecycle()
    val knownStores = remember(receipts) { receipts.map { it.purchase.store }.distinct() }
    val knownProducts = remember(receipts) { receipts.flatMap { receipt -> receipt.lines.map { it.product } }.distinct() }
    var store by rememberSaveable { mutableStateOf(existing?.purchase?.store ?: scan?.store.orEmpty()) }
    var branch by rememberSaveable { mutableStateOf(existing?.purchase?.branch.orEmpty()) }
    var storeType by rememberSaveable { mutableStateOf(existing?.purchase?.storeType ?: unclassified) }
    var category by rememberSaveable { mutableStateOf(unclassified) }
    var date by rememberSaveable { mutableStateOf(existing?.purchase?.date ?: scan?.date ?: today().toString()) }
    var product by rememberSaveable { mutableStateOf("") }
    var qty by rememberSaveable { mutableStateOf("1") }
    var price by rememberSaveable { mutableStateOf("") }
    var printed by rememberSaveable { mutableStateOf(scan?.total.orEmpty()) }
    var manual by rememberSaveable { mutableStateOf(existing?.takeIf { it.lines.isEmpty() }?.let { BigDecimal.valueOf(it.purchase.cents,2).toPlainString() }.orEmpty()) }
    // Triples of name, quantity and cents keep the draft in Android saved state.
    var draft by rememberSaveable { mutableStateOf(ArrayList((existing?.lines ?: scan?.lines.orEmpty()).sortedBy { it.position }.flatMap { listOf(it.product,it.quantity,it.unitCents.toString(),it.category) })) }
    val rows = draft.chunked(4)
    val total = if (rows.isEmpty()) amount(if (scan == null) manual else printed) else rows.sumOf { subtotal(it[1], it[2].toLong()) }
    var error by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var duplicate by remember { mutableStateOf(false) }
    fun save() {
        if (busy) return
        busy = true
        val id = existing?.purchase?.id ?: UUID.randomUUID().toString()
        val purchase = Purchase(id, store.trim(), date, requireNotNull(total), branch.trim(), storeType, existing?.purchase?.ticketHash ?: scan?.hash)
        val lines = rows.mapIndexed { index, r -> PurchaseLine(id,index,r[0],r[1],r[2].toLong(),r[3]) }
        val result = { saved: Boolean ->
            if (saved) done() else { error = res.getString(R.string.no_se_pudo_guardar_la_compra); busy = false }
        }
        if (existing == null) purchases.add(purchase,lines,result) else purchases.replace(purchase,lines,result)
    }
    var leave by rememberSaveable { mutableStateOf("") }
    val originalRows = existing?.lines.orEmpty().sortedBy { it.position }.flatMap { listOf(it.product,it.quantity,it.unitCents.toString(),it.category) }
    val originalManual = existing?.takeIf { it.lines.isEmpty() }?.let { BigDecimal.valueOf(it.purchase.cents,2).toPlainString() }.orEmpty()
    val dirty = scan != null || store != existing?.purchase?.store.orEmpty() || date != (existing?.purchase?.date ?: today().toString()) ||
        branch != existing?.purchase?.branch.orEmpty() || storeType != (existing?.purchase?.storeType ?: unclassified) || draft != originalRows || product.isNotEmpty() || price.isNotEmpty() || qty != "1" || manual != originalManual
    androidx.activity.compose.BackHandler(enabled = dirty || busy) { if (!busy) leave = "back" }
    if (leave.isNotEmpty()) AlertDialog(onDismissRequest = { leave = "" }, title = { Text(stringResource(R.string.descartar_los_cambios)) },
        confirmButton = { TextButton(onClick = { if (leave == "home") home() else back() }) { Text(stringResource(R.string.descartar)) } },
        dismissButton = { TextButton(onClick = { leave = "" }) { Text(stringResource(R.string.keep_editing)) } })
    Page {
        TextButton(enabled = !busy, onClick = { if (dirty) leave = "home" else home() }) { Text(stringResource(R.string.home)) }
        Text(if (scan != null) stringResource(R.string.revisar_ticket) else if (existing == null) stringResource(R.string.registrar_compra) else stringResource(R.string.editar_compra), style = MaterialTheme.typography.headlineMedium)
        if (scan != null) {
            var showText by rememberSaveable { mutableStateOf(false) }
            TextButton(onClick = { showText = !showText }) { Text(if (showText) stringResource(R.string.ocultar_texto_leido) else stringResource(R.string.ver_texto_leido)) }
            if (showText) Text(scan.raw)
            Field(stringResource(R.string.total_impreso_mxn),printed) { printed = it }
        }
        Field(stringResource(R.string.comercio_o_sucursal),store) { store = it }
        Suggestions(knownStores,store) { selected ->
            store = selected
            branch = ""
            storeType = receipts.first { it.purchase.store == selected }.purchase.storeType
        }
        Field(stringResource(R.string.sucursal_opcional),branch) { branch = it }
        val matchingStores = receipts.map { it.purchase }.filter { it.store.equals(store.trim(), true) }
        Suggestions(matchingStores.map { it.branch }.filter { it.isNotBlank() },branch) { selected ->
            branch = selected
            storeType = matchingStores.first { it.branch == selected }.storeType
        }
        SelectValue(stringResource(R.string.tipo_de_comercio),storeType,storeTypes) { storeType = it }
        Field(stringResource(R.string.fecha_aaaa_mm_dd),date) { date = it }
        Text(stringResource(R.string.productos), style = MaterialTheme.typography.titleLarge)
        rows.forEachIndexed { i,r ->
            Text(r[0] + " · " + r[1] + " × " + money(r[2].toLong()) + " = " + money(subtotal(r[1],r[2].toLong())))
            if (scan != null) TextButton(onClick = {
                product = r[0]; qty = r[1]; price = BigDecimal.valueOf(r[2].toLong(),2).toPlainString(); category = r[3]
                draft = ArrayList(rows.filterIndexed { j,_ -> j != i }.flatten())
            }, enabled = product.isBlank() && price.isBlank()) { Text(stringResource(R.string.corregir,r[0])) }
            SelectValue(stringResource(R.string.categoria_de,r[0]),r[3],categories) { selected ->
                draft = ArrayList(draft).apply { set(i * 4 + 3, selected) }
            }
            TextButton(onClick = { draft = ArrayList(rows.filterIndexed { j,_ -> j != i }.flatten()) }) { Text(stringResource(R.string.quitar,r[0])) }
        }
        Field(stringResource(R.string.producto),product) { product = it }
        Suggestions(knownProducts,product) { selected ->
            product = selected
            category = receipts.flatMap { it.lines }.first { it.product == selected }.category
        }
        SelectValue(stringResource(R.string.categoria_del_producto),category,categories) { category = it }
        Field(stringResource(R.string.cantidad),qty) { qty = it }
        Field(stringResource(R.string.precio_unitario_mxn),price) { price = it }
        OutlinedButton(onClick = {
            val cents = amount(price)
            val quantity = qty.trim().replace(',', '.')
            if (product.isBlank() || cents == null || runCatching { subtotal(quantity,cents) }.isFailure) {
                error = res.getString(R.string.escribe_un_producto_una_cantidad_positiva)
            } else {
                draft = ArrayList(draft + listOf(product.trim(),quantity,cents.toString(),category))
                category = unclassified; product = ""; price = ""; qty = "1"; manual = ""; error = ""
            }
        }) { Text(stringResource(R.string.anadir_producto)) }
        if (rows.isEmpty() && scan == null) Field(stringResource(R.string.total_sin_desglose_mxn),manual) { manual = it }
        Text(stringResource(R.string.total,total?.let(::money) ?: "—"),style = MaterialTheme.typography.titleLarge)
        if (error.isNotEmpty()) Text(error,color = MaterialTheme.colorScheme.error)
        Button(enabled = !busy, onClick = {
            when {
                product.isNotBlank() || price.isNotBlank() -> error = res.getString(R.string.anade_el_producto_pendiente_antes_de)
                store.isBlank() || runCatching { LocalDate.parse(date) <= today() }.getOrDefault(false) == false || total == null -> error = res.getString(R.string.revisa_el_comercio_la_fecha_y)
                scan != null && (amount(printed) == null || amount(printed) != total) -> error = res.getString(R.string.comprueba_el_total_impreso_y_las)
                scan != null && receipts.any { it.purchase.ticketHash == scan.hash } -> duplicate = true
                receipts.any { it.purchase.id != existing?.purchase?.id && it.purchase.store.equals(store.trim(),true) && it.purchase.branch.equals(branch.trim(),true) && it.purchase.date == date && it.purchase.cents == total } -> duplicate = true
                else -> save()
            }
        }) { Text(stringResource(R.string.guardar_compra)) }
    }
    if (duplicate) AlertDialog(onDismissRequest = { duplicate = false },title = { Text(stringResource(R.string.es_otra_compra)) },
        text = { Text(stringResource(R.string.hay_una_compra_que_podria_corresponder)) },
        confirmButton = { TextButton(onClick = { duplicate = false; save() }) { Text(stringResource(R.string.guardar_otra_compra)) } },
        dismissButton = { TextButton(onClick = { duplicate = false }) { Text(stringResource(R.string.revisar)) } })
}
