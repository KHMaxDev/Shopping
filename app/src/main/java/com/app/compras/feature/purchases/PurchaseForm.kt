package com.app.compras.feature.purchases

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.app.compras.R
import com.app.compras.core.designsystem.*
import com.app.compras.data.local.*
import com.app.compras.domain.shopping.*
import com.app.compras.feature.lists.ListsViewModel
import java.math.BigDecimal
import java.time.LocalDate
import java.util.UUID

private const val closed = -2
private const val newProduct = -1
private const val noList = "-"

private fun plain(cents: Long) = BigDecimal.valueOf(cents, 2).toPlainString()

/** Records a purchase by hand from the list, reviews a scanned ticket or corrects [existing]. Nothing is saved until the user confirms. */
@Composable
internal fun PurchaseForm(purchases: PurchasesViewModel, lists: ListsViewModel, existing: Receipt? = null, scan: ScanDraft? = null, listId: String = "",
    back: () -> Unit, done: (String) -> Unit) {
    val res = LocalResources.current
    val receipts by purchases.receipts.collectAsStateWithLifecycle()
    val allLists by lists.lists.collectAsStateWithLifecycle()
    val allEntries by lists.entries.collectAsStateWithLifecycle()
    val today = today()

    val firstStore = existing?.purchase?.store ?: scan?.store.orEmpty()
    // A ticket without a readable date has to be asked, never assumed to be from today.
    val firstDate = existing?.purchase?.date ?: if (scan != null) scan.date.orEmpty() else today.toString()
    val firstTotal = if (existing != null) plain(existing.purchase.cents) else scan?.total.orEmpty()
    val firstLines = remember { (existing?.lines ?: scan?.lines.orEmpty()).sortedBy { it.position }.map { it.draft() } }
    var store by rememberSaveable { mutableStateOf(firstStore) }
    var branch by rememberSaveable { mutableStateOf(existing?.purchase?.branch.orEmpty()) }
    var storeType by rememberSaveable { mutableStateOf(existing?.purchase?.storeType ?: unclassified) }
    var date by rememberSaveable { mutableStateOf(firstDate) }
    var totalText by rememberSaveable { mutableStateOf(firstTotal) }
    var onlyTotal by rememberSaveable { mutableStateOf(existing != null && existing.lines.isEmpty()) }
    var lines by rememberSaveable(stateSaver = draftSaver) { mutableStateOf(firstLines) }
    var prices by rememberSaveable(stateSaver = priceSaver) { mutableStateOf(emptyMap<String, ListPrice>()) }
    var chosenList by rememberSaveable { mutableStateOf(listId) }
    var editing by rememberSaveable { mutableIntStateOf(closed) }
    var checked by rememberSaveable { mutableStateOf(false) }
    var more by rememberSaveable { mutableStateOf(false) }
    var leaving by rememberSaveable { mutableStateOf(false) }
    var duplicate by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val scroll = rememberScrollState()
    var busy by remember { mutableStateOf(false) }

    val list = if (existing != null || chosenList == noList) null else allLists.find { it.id == chosenList }
        ?: currentList(allLists, allEntries)?.list ?: allLists.firstOrNull { candidate -> allEntries.any { it.listId == candidate.id } }
    val entries = allEntries.filter { it.listId == list?.id }.sortedByDescending { it.bought }
    val priced = if (scan == null) entries.filter { !prices[it.id]?.price.isNullOrBlank() } else emptyList()
    val known = remember(receipts) { receipts.flatMap { it.lines } }
    val pricedLines = priced.map { entry ->
        val typed = prices.getValue(entry.id)
        val quantity = validQuantity(typed.quantity)
        val cents = amount(typed.price)
        if (quantity == null || cents == null) null else DraftLine(entry.product, quantity, cents,
            known.firstOrNull { productKey(it.product) == productKey(entry.product) }?.category ?: unclassified, entry.id)
    }
    val links = remember(lines, entries, priced) { linkToList(lines.map { TicketProduct(it.product, it.entryId, it.declined) }, entries - priced.toSet()) }
    val bought = pricedLines.filterNotNull() + lines
    val sum = bought.sumOf { it.total }
    val paid = amount(totalText)
    val total = if (onlyTotal || scan != null) paid else sum
    val day = runCatching { LocalDate.parse(date) }.getOrNull()
    val difference = if (scan != null && !onlyTotal && paid != null) paid - sum else 0L

    val storeError = if (store.isBlank()) stringResource(R.string.escribe_donde_compraste) else ""
    val dayError = if (day == null) stringResource(R.string.elige_el_dia) else if (day > today) stringResource(R.string.dia_futuro) else ""
    val totalError = if ((onlyTotal || scan != null) && paid == null) stringResource(R.string.escribe_cuanto_pagaste) else ""
    val productsError = if (!onlyTotal && scan == null && bought.isEmpty() && priced.isEmpty()) stringResource(R.string.pon_al_menos_un_precio) else ""
    val complete = storeError.isEmpty() && dayError.isEmpty() && totalError.isEmpty() && productsError.isEmpty() && (onlyTotal || null !in pricedLines) && difference == 0L

    fun save() {
        if (busy) return
        busy = true
        failed = false
        val id = existing?.purchase?.id ?: UUID.randomUUID().toString()
        val purchase = Purchase(id, store.trim(), date, requireNotNull(total), branch.trim(), storeType, existing?.purchase?.ticketHash ?: scan?.hash)
        val products = if (onlyTotal) emptyList() else bought.mapIndexed { i, it -> PurchaseLine(id, i, it.product, it.quantity, it.cents, it.category) }
        val marks = if (onlyTotal) emptyList() else priced.map { it.id } + links.filterNotNull().filter { it.confirmed }.map { it.entry.id }
        val result = { saved: Boolean -> if (saved) done(id) else { failed = true; busy = false } }
        if (existing == null) purchases.add(purchase, products, marks, result) else purchases.replace(purchase, products, result)
    }
    fun check() {
        checked = true
        if (!complete) return
        val sameTicket = scan != null && receipts.any { it.purchase.ticketHash == scan.hash }
        val sameData = receipts.any { it.purchase.id != existing?.purchase?.id && it.purchase.store.equals(store.trim(), true) &&
            it.purchase.branch.equals(branch.trim(), true) && it.purchase.date == date && it.purchase.cents == total }
        if (sameTicket || sameData) duplicate = true else save()
    }

    if (editing != closed) {
        ProductEditor(lines.getOrNull(editing), known, close = { editing = closed }) { edited ->
            lines = if (editing == newProduct) lines + edited else lines.mapIndexed { i, line -> if (i == editing) edited else line }
            editing = closed
        }
        return
    }

    val dirty = scan != null || onlyTotal != (existing != null && existing.lines.isEmpty()) || store != firstStore || date != firstDate || totalText != firstTotal || lines != firstLines || prices.values.any { it.price.isNotBlank() } ||
        branch != existing?.purchase?.branch.orEmpty() || storeType != (existing?.purchase?.storeType ?: unclassified)
    fun leave() { if (!busy) { if (dirty) leaving = true else back() } }
    BackHandler(onBack = ::leave)
    if (leaving) AlertDialog({ leaving = false }, title = { Text(stringResource(R.string.descartar_los_cambios)) }, text = { Text(stringResource(R.string.descartar_ayuda)) },
        confirmButton = { DialogButton(stringResource(R.string.descartar), back, danger = true) },
        dismissButton = { DialogButton(stringResource(R.string.keep_editing), { leaving = false }) })
    if (duplicate) AlertDialog({ duplicate = false }, title = { Text(stringResource(R.string.es_otra_compra)) }, text = { Text(stringResource(R.string.hay_una_compra_que_podria_corresponder)) },
        confirmButton = { DialogButton(stringResource(R.string.guardar_otra_compra), { duplicate = false; save() }) },
        dismissButton = { DialogButton(stringResource(R.string.revisar), { duplicate = false }) })

    FormPage(bottom = {
        if (total != null && (onlyTotal || scan != null || bought.isNotEmpty())) Text(stringResource(R.string.total, money(total)), style = MaterialTheme.typography.titleMedium)
        if (checked && !complete) ErrorText(stringResource(R.string.falta_completar))
        if (failed) ErrorText(stringResource(R.string.no_se_pudo_guardar_la_compra))
        PrimaryButton(stringResource(R.string.guardar_compra), ::check, enabled = !busy)
    }, scroll = scroll) {
        BackButton(::leave, enabled = !busy)
        PageHeading(stringResource(if (scan != null) R.string.revisar_ticket else if (existing == null) R.string.anotar_a_mano else R.string.editar_compra))
        if (scan != null) Text(stringResource(R.string.revisar_ayuda))

        Reviewed(scan != null, stringResource(R.string.tienda), store, stringResource(R.string.corregir_tienda)) {
            Field(stringResource(R.string.donde_compraste), store, error = if (checked) storeError else "") { store = it }
            Suggestions(receipts.map { it.purchase.store }, store) { selected ->
                store = selected
                branch = ""
                storeType = receipts.first { it.purchase.store == selected }.purchase.storeType
            }
        }
        Reviewed(scan != null, stringResource(R.string.dia_de_compra), day?.takeIf { it <= today }?.let { dayLabel(it) }.orEmpty(), stringResource(R.string.corregir_dia)) {
            DayPicker(stringResource(R.string.que_dia), day, if (checked || scan != null) dayError else "") { date = it.toString() }
        }
        if (scan != null || onlyTotal) Reviewed(scan != null, stringResource(R.string.total_pagado), paid?.let(::money).orEmpty(), stringResource(R.string.corregir_total)) {
            Field(stringResource(R.string.cuanto_pagaste), totalText, number = true, error = if (checked) totalError else "") { totalText = it }
        }

        if (!onlyTotal) {
            if (scan == null && entries.isNotEmpty()) {
                PageSection(stringResource(R.string.precios_de_lista, list?.name.orEmpty()))
                Text(stringResource(R.string.precios_de_lista_ayuda))
                entries.forEach { entry ->
                    val typed = prices[entry.id] ?: ListPrice(entry.quantity, "")
                    val wrong = checked && typed.price.isNotBlank()
                    val quantityOf = stringResource(R.string.cantidad_de, entry.product)
                    val priceOf = stringResource(R.string.precio_de, entry.product)
                    Panel {
                        Text(entry.product, style = MaterialTheme.typography.titleMedium)
                        SideBySide({ modifier ->
                            Field(stringResource(R.string.cantidad), typed.quantity, modifier.semantics { contentDescription = quantityOf }, number = true,
                                error = if (wrong && validQuantity(typed.quantity) == null) stringResource(R.string.escribe_una_cantidad) else "") { prices = prices + (entry.id to typed.copy(quantity = it)) }
                        }, { modifier ->
                            Field(stringResource(R.string.precio_cada_uno), typed.price, modifier.semantics { contentDescription = priceOf }, number = true,
                                error = if (wrong && amount(typed.price) == null) stringResource(R.string.escribe_un_precio) else "") { prices = prices + (entry.id to typed.copy(price = it)) }
                        })
                    }
                }
            }
            if (lines.isNotEmpty() || scan != null) PageSection(stringResource(R.string.productos))
            if (scan != null && lines.isEmpty()) Text(stringResource(R.string.sin_productos_leidos))
            lines.forEachIndexed { i, line ->
                Panel {
                    AmountRow(line.product, money(line.total))
                    if (line.quantity != "1") Text(stringResource(R.string.cantidad_por_precio, line.quantity, money(line.cents)))
                    val link = links[i]
                    if (link != null && link.confirmed) Text(stringResource(R.string.de_tu_lista))
                    else if (link != null) {
                        Text(stringResource(R.string.es_de_tu_lista, link.entry.product), style = MaterialTheme.typography.titleMedium)
                        SideBySide({ modifier -> SecondaryButton(stringResource(R.string.si), {
                            lines = lines.mapIndexed { j, it -> if (j == i) it.copy(product = link.entry.product, entryId = link.entry.id) else it }
                        }, modifier) }, { modifier -> SecondaryButton(stringResource(R.string.no), {
                            lines = lines.mapIndexed { j, it -> if (j == i) it.copy(declined = true) else it }
                        }, modifier) })
                    }
                    val correct = stringResource(R.string.corregir, line.product)
                    val remove = stringResource(R.string.quitar, line.product)
                    SideBySide({ modifier -> SecondaryButton(stringResource(R.string.corregir_corto), { editing = i }, modifier.semantics { contentDescription = correct }) },
                        { modifier -> DangerButton(stringResource(R.string.quitar_corto), { lines = lines.filterIndexed { j, _ -> j != i } }, modifier.semantics { contentDescription = remove }) })
                }
            }
            if (difference != 0L) Panel {
                Text(stringResource(if (difference > 0) R.string.falta_para_cuadrar else R.string.sobra_para_cuadrar, money(if (difference > 0) difference else -difference)),
                    style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.error)
                Text(stringResource(if (difference > 0) R.string.falta_ayuda else R.string.sobra_ayuda))
                if (difference > 0) SecondaryButton(stringResource(R.string.anadir_otros_productos, money(difference)), { lines = lines + DraftLine(otherProducts, "1", difference) })
                SecondaryButton(stringResource(R.string.guardar_solo_el_total), { onlyTotal = true })
            } else if (scan != null && paid != null) Text(stringResource(R.string.productos_cuadran, money(sum)))
            SecondaryButton(stringResource(R.string.anadir_otro_producto), { editing = newProduct }, icon = Icons.Outlined.Add)
            if (checked) ErrorText(productsError)
            if (scan == null) SecondaryButton(stringResource(R.string.solo_se_el_total), { onlyTotal = true; if (existing == null) totalText = "" })
        } else {
            Text(stringResource(R.string.solo_total_ayuda))
            SecondaryButton(stringResource(R.string.anotar_productos), { onlyTotal = false })
        }

        SecondaryButton(stringResource(if (more) R.string.ocultar_mas_datos else R.string.mas_datos), { more = !more })
        if (more) {
            Field(stringResource(R.string.sucursal_opcional), branch) { branch = it }
            Suggestions(receipts.map { it.purchase }.filter { it.store.equals(store.trim(), true) }.map { it.branch }.filter { it.isNotBlank() }, branch) { branch = it }
            SelectValue(stringResource(R.string.tipo_de_comercio), storeType, storeTypes) { storeType = it }
            if (existing == null && allLists.isNotEmpty()) {
                val none = stringResource(R.string.sin_lista)
                // Repeated names get a number so that each list can be chosen.
                val names = allLists.mapIndexed { i, it ->
                    val repeated = allLists.take(i).count { other -> other.name == it.name }
                    it.id to if (repeated == 0) it.name else "${it.name} (${repeated + 1})"
                }
                SelectValue(stringResource(R.string.lista_usada), names.find { it.first == list?.id }?.second ?: none, listOf(none) + names.map { it.second }) { name ->
                    chosenList = names.find { it.second == name }?.first ?: noList
                }
            }
            if (scan != null) {
                Text(stringResource(R.string.texto_leido), style = MaterialTheme.typography.titleMedium)
                Text(scan.raw)
            }
        }
    }
}

/** A value read from the ticket with its own correction, or the [editor] when it is missing or being corrected. */
@Composable
private fun Reviewed(review: Boolean, label: String, value: String, correct: String, editor: @Composable () -> Unit) {
    var open by rememberSaveable { mutableStateOf(!review || value.isBlank()) }
    if (open) { editor(); return }
    Panel {
        WithAction({ modifier ->
            Column(modifier) {
                Text(label, style = MaterialTheme.typography.bodyMedium)
                Text(value, style = MaterialTheme.typography.titleLarge)
            }
        }) { modifier -> SecondaryButton(stringResource(R.string.corregir_corto), { open = true }, modifier.semantics { contentDescription = correct }) }
    }
}
