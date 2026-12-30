package com.app.compras.navigation

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import com.app.compras.core.designsystem.Page
import com.app.compras.data.local.*
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale
import kotlinx.coroutines.launch

val LocalShopping = staticCompositionLocalOf<ShoppingDao> { error("Falta la base de compras") }
internal fun money(cents: Long) = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-MX")).format(BigDecimal.valueOf(cents, 2))
internal fun today() = LocalDate.now(ZoneId.of("America/Cancun"))

@Composable
private fun Field(label: String, value: String, change: (String) -> Unit) {
    OutlinedTextField(value, change, label = { Text(label) }, singleLine = true, modifier = Modifier.fillMaxWidth())
}

@Composable
private fun Suggestions(names: List<String>, query: String, select: (String) -> Unit) {
    if (query.isBlank()) return
    names.distinct().filter { it.contains(query, true) && it != query }.take(5).forEach {
        TextButton(onClick = { select(it) }) { Text(it) }
    }
}

@Composable
fun PurchaseForm(existing: Receipt? = null, scan: ScanDraft? = null, home: () -> Unit, back: () -> Unit, done: () -> Unit) {
    val dao = LocalShopping.current
    val receipts by remember(dao) { dao.receipts() }.collectAsState(emptyList())
    val scope = rememberCoroutineScope()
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
        scope.launch {
            try { if (existing == null) dao.save(purchase,lines) else dao.replace(purchase,lines)
            } catch (e: kotlinx.coroutines.CancellationException) { throw e }
            catch (e: Exception) { error = "No se pudo guardar la compra."; busy = false; return@launch }
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main.immediate) { done() }
        }
    }
    var leave by rememberSaveable { mutableStateOf("") }
    val originalRows = existing?.lines.orEmpty().sortedBy { it.position }.flatMap { listOf(it.product,it.quantity,it.unitCents.toString(),it.category) }
    val originalManual = existing?.takeIf { it.lines.isEmpty() }?.let { BigDecimal.valueOf(it.purchase.cents,2).toPlainString() }.orEmpty()
    val dirty = scan != null || store != existing?.purchase?.store.orEmpty() || date != (existing?.purchase?.date ?: today().toString()) ||
        branch != existing?.purchase?.branch.orEmpty() || storeType != (existing?.purchase?.storeType ?: unclassified) || draft != originalRows || product.isNotEmpty() || price.isNotEmpty() || qty != "1" || manual != originalManual
    androidx.activity.compose.BackHandler(enabled = dirty || busy) { if (!busy) leave = "back" }
    if (leave.isNotEmpty()) AlertDialog(onDismissRequest = { leave = "" }, title = { Text("¿Descartar los cambios?") },
        confirmButton = { TextButton(onClick = { if (leave == "home") home() else back() }) { Text("Descartar") } },
        dismissButton = { TextButton(onClick = { leave = "" }) { Text("Seguir editando") } })
    Page {
        TextButton(enabled = !busy, onClick = { if (dirty) leave = "home" else home() }) { Text("Inicio") }
        Text(if (scan != null) "Revisar ticket" else if (existing == null) "Registrar compra" else "Editar compra", style = MaterialTheme.typography.headlineMedium)
        if (scan != null) {
            var showText by rememberSaveable { mutableStateOf(false) }
            TextButton(onClick = { showText = !showText }) { Text(if (showText) "Ocultar texto leído" else "Ver texto leído") }
            if (showText) Text(scan.raw)
            Field("Total impreso (MXN)",printed) { printed = it }
        }
        Field("Comercio o sucursal",store) { store = it }
        Suggestions(receipts.map { it.purchase.store },store) { selected ->
            store = selected
            branch = ""
            storeType = receipts.first { it.purchase.store == selected }.purchase.storeType
        }
        Field("Sucursal (opcional)",branch) { branch = it }
        val matchingStores = receipts.map { it.purchase }.filter { it.store.equals(store.trim(), true) }
        Suggestions(matchingStores.map { it.branch }.filter { it.isNotBlank() },branch) { selected ->
            branch = selected
            storeType = matchingStores.first { it.branch == selected }.storeType
        }
        SelectValue("Tipo de comercio",storeType,storeTypes) { storeType = it }
        Field("Fecha (AAAA-MM-DD)",date) { date = it }
        Text("Productos", style = MaterialTheme.typography.titleLarge)
        rows.forEachIndexed { i,r ->
            Text(r[0] + " · " + r[1] + " × " + money(r[2].toLong()) + " = " + money(subtotal(r[1],r[2].toLong())))
            if (scan != null) TextButton(onClick = {
                product = r[0]; qty = r[1]; price = BigDecimal.valueOf(r[2].toLong(),2).toPlainString(); category = r[3]
                draft = ArrayList(rows.filterIndexed { j,_ -> j != i }.flatten())
            }, enabled = product.isBlank() && price.isBlank()) { Text("Corregir " + r[0]) }
            SelectValue("Categoría de " + r[0],r[3],categories) { selected ->
                draft = ArrayList(draft).apply { set(i * 4 + 3, selected) }
            }
            TextButton(onClick = { draft = ArrayList(rows.filterIndexed { j,_ -> j != i }.flatten()) }) { Text("Quitar " + r[0]) }
        }
        Field("Producto",product) { product = it }
        Suggestions(receipts.flatMap { receipt -> receipt.lines.map { it.product } },product) { selected ->
            product = selected
            category = receipts.flatMap { it.lines }.first { it.product == selected }.category
        }
        SelectValue("Categoría del producto",category,categories) { category = it }
        Field("Cantidad",qty) { qty = it }
        Field("Precio unitario (MXN)",price) { price = it }
        OutlinedButton(onClick = {
            val cents = amount(price)
            val quantity = qty.trim().replace(',', '.')
            if (product.isBlank() || cents == null || runCatching { subtotal(quantity,cents) }.isFailure) {
                error = "Escribe un producto, una cantidad positiva y un precio válido."
            } else {
                draft = ArrayList(draft + listOf(product.trim(),quantity,cents.toString(),category))
                category = unclassified; product = ""; price = ""; qty = "1"; manual = ""; error = ""
            }
        }) { Text("Añadir producto") }
        if (rows.isEmpty() && scan == null) Field("Total sin desglose (MXN)",manual) { manual = it }
        Text("Total: " + (total?.let(::money) ?: "—"),style = MaterialTheme.typography.titleLarge)
        if (error.isNotEmpty()) Text(error,color = MaterialTheme.colorScheme.error)
        Button(enabled = !busy, onClick = {
            when {
                product.isNotBlank() || price.isNotBlank() -> error = "Añade el producto pendiente antes de guardar."
                store.isBlank() || runCatching { LocalDate.parse(date) <= today() }.getOrDefault(false) == false || total == null -> error = "Revisa el comercio, la fecha y el total."
                scan != null && (amount(printed) == null || amount(printed) != total) -> error = "Comprueba el total impreso y las partidas. Deben coincidir."
                scan != null && receipts.any { it.purchase.ticketHash == scan.hash } -> duplicate = true
                receipts.any { it.purchase.id != existing?.purchase?.id && it.purchase.store.equals(store.trim(),true) && it.purchase.branch.equals(branch.trim(),true) && it.purchase.date == date && it.purchase.cents == total } -> duplicate = true
                else -> save()
            }
        }) { Text("Guardar compra") }
    }
    if (duplicate) AlertDialog(onDismissRequest = { duplicate = false },title = { Text("¿Es otra compra?") },
        text = { Text("Hay una compra que podría corresponder al mismo ticket.") },
        confirmButton = { TextButton(onClick = { duplicate = false; save() }) { Text("Guardar otra compra") } },
        dismissButton = { TextButton(onClick = { duplicate = false }) { Text("Revisar") } })
}

@Composable
fun Expenses(alertsEnabled: Boolean, onBudgetAlerts: (Boolean) -> Unit, status: com.app.compras.feature.settings.SaveStatus, edit: (String) -> Unit, add: () -> Unit) {
    val dao = LocalShopping.current
    val history by remember(dao) { dao.receipts() }.collectAsState(emptyList())
    val budgets by remember(dao) { dao.budgets() }.collectAsState(emptyList())
    var period by rememberSaveable { mutableStateOf("Diario") }
    var expanded by rememberSaveable { mutableStateOf("") }
    var editing by rememberSaveable(period) { mutableStateOf(false) }
    var limit by rememberSaveable(period) { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    var removal by rememberSaveable { mutableStateOf<String?>(null) }
    val movements by remember(dao) { dao.movements() }.collectAsState(emptyList())
    var anchor by rememberSaveable { mutableStateOf(today().toString()) }
    val (start,end) = periodDates(LocalDate.parse(anchor),period)
    fun included(date: String) = date >= start.toString() && date < end.toString()
    val purchases = history.filter { included(it.purchase.date) }
    val entries = movements.filter { included(it.date) }
    val report = dailyTotals(start,end,purchases,entries)
    val spent = report.sumOf { it.spent }
    val income = report.sumOf { it.income }
    val budget = budgetFor(budgets,period,start)
    Page {
        Text("Gastos",style = MaterialTheme.typography.headlineMedium)
        ExpenseQuestions(history, movements)
        PeriodSelect(period) { period = it; error = ""; editing = false }
        Row {
            TextButton(onClick = { anchor = start.minusDays(1).toString(); editing = false }) { Text("Anterior") }
            TextButton(onClick = { anchor = today().toString(); editing = false }) { Text("Hoy") }
            TextButton(enabled = end <= today(), onClick = { anchor = end.toString(); editing = false }) { Text("Siguiente") }
        }
        Text("$start al " + end.minusDays(1))
        Text("Recibiste " + money(income) + " y gastaste " + money(spent) + ". Saldo del periodo: " + money(income - spent))
        if (budget != null) {
            BudgetAlertControls(budget.cents, spent, alertsEnabled, onBudgetAlerts, status)
        }
        SpendingBreakdown(purchases,entries)
        MovementControls(dao, entries, minOf(today(), LocalDate.parse(anchor)))
        if (period != "Diario") ReportChart(report,period == "Mensual",period == "Anual")
        if (period != "Diario") {
            val dailyLimits = budgets.filter { it.period.startsWith("Diario/") && included(it.period.substringAfter("/")) }
            if (dailyLimits.isNotEmpty()) Text("Presupuesto acumulado de " + dailyLimits.size + " días: " + money(dailyLimits.sumOf { it.cents }))
        }
        if (budget != null) Text("Presupuesto: " + money(budget.cents) + " · Disponible: " + money(budget.cents - spent))
        if (editing) {
            Field("Presupuesto (MXN)",limit) { limit = it }
            if (period != "Diario") Text("Se aplicará desde este periodo. Los anteriores conservan su presupuesto.")
            Button(onClick = {
                val cents = amount(limit)
                if (cents == null) error = "Escribe un importe válido."
                else scope.launch {
                    try { dao.saveBudgets(budgetChanges(budgets,period,start,cents)); editing = false; error = "" }
                    catch (e: Exception) { error = "No se pudo guardar el presupuesto." }
                }
            }) { Text("Guardar presupuesto") }
            if (error.isNotEmpty()) Text(error)
        } else OutlinedButton(onClick = { limit = budget?.let { BigDecimal.valueOf(it.cents,2).toPlainString() }.orEmpty(); editing = true }) { Text("Configurar presupuesto") }
        Text("Historial de compras",style = MaterialTheme.typography.titleLarge)
        Button(onClick = add) { Text("Registrar compra") }
        if (purchases.isEmpty()) Text("Aún no tienes compras registradas.")
        purchases.forEach { (p,lines) ->
            OutlinedButton(onClick = { expanded = if (expanded == p.id) "" else p.id }) { Text(p.date + " · " + storeLabel(p) + " · " + money(p.cents)) }
            if (expanded == p.id) {
                TextButton(onClick = { edit(p.id) }) { Text("Editar compra") }
                TextButton(onClick = { removal = p.id }) { Text("Eliminar compra") }
                if(lines.isEmpty()) Text("Compra sin desglose")
                lines.sortedBy { it.position }.forEach { Text(it.product + " · " + it.quantity + " × " + money(it.unitCents) + " = " + money(subtotal(it.quantity,it.unitCents))) }
            }
        }
    }
    removal?.let { id ->
        AlertDialog(onDismissRequest = { removal = null }, title = { Text("¿Eliminar esta compra?") },
            text = { Text("También se descontará del gasto del periodo.") },
            confirmButton = { TextButton(onClick = {
                scope.launch { try { dao.delete(id); removal = null } catch (e: Exception) { error = "No se pudo eliminar la compra."; removal = null } }
            }) { Text("Eliminar") } },
            dismissButton = { TextButton(onClick = { removal = null }) { Text("Cancelar") } })
    }
}







