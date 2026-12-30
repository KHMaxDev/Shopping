package com.app.compras.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.app.compras.data.local.*
import java.math.BigDecimal
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.launch

internal fun periodDates(day: LocalDate, period: String): Pair<LocalDate,LocalDate> {
    val start = when (period) {
        "Anual" -> day.withDayOfYear(1)
        "Diario" -> day
        "Semanal" -> day.minusDays(day.dayOfWeek.value - 1L)
        "Quincenal" -> day.withDayOfMonth(if (day.dayOfMonth <= 15) 1 else 16)
        else -> day.withDayOfMonth(1)
    }
    val end = when {
        period == "Anual" -> start.plusYears(1)
        period == "Diario" -> start.plusDays(1)
        period == "Semanal" -> start.plusWeeks(1)
        period == "Quincenal" && start.dayOfMonth == 1 -> start.withDayOfMonth(16)
        else -> start.withDayOfMonth(1).plusMonths(1)
    }
    return start to end
}

private fun budgetKey(period: String,start: LocalDate) = "$period/$start"

/**
 * Budget in force for the period that begins on [start]. Daily limits apply to one date. The others continue until
 * a later period changes them. Keys without a date come from earlier versions and cover every period before the first dated one.
 */
internal fun budgetFor(budgets: List<Budget>,period: String,start: LocalDate): Budget? {
    val key = budgetKey(period,start)
    if (period == "Diario") return budgets.firstOrNull { it.period == key }
    return budgets.filter { it.period.startsWith("$period/") && it.period <= key }.maxByOrNull { it.period }
        ?: budgets.firstOrNull { it.period == period }
}

/** Rows to save so that a new limit for one period leaves earlier periods, and later ones when correcting the past, as they were. */
internal fun budgetChanges(budgets: List<Budget>,period: String,start: LocalDate,cents: Long,today: LocalDate = today()): List<Budget> {
    val changed = Budget(budgetKey(period,start),cents)
    val next = periodDates(start,period).second
    if (period == "Diario" || next > today) return listOf(changed)
    val following = budgetFor(budgets,period,next) ?: return listOf(changed)
    return listOf(changed,Budget(budgetKey(period,next),following.cents))
}

internal data class DayTotal(val date: LocalDate,val income: Long,val spent: Long)

internal fun dailyTotals(start: LocalDate,end: LocalDate,purchases: List<Receipt>,entries: List<Movement>): List<DayTotal> {
    val receipts = purchases.groupBy { it.purchase.date }
    val movements = entries.groupBy { it.date }
    return generateSequence(start) { it.plusDays(1) }.takeWhile { it < end }.map { day ->
        val items = movements[day.toString()].orEmpty()
        DayTotal(day,items.filter { it.income }.sumOf { it.cents },
            items.filterNot { it.income }.sumOf { it.cents } + receipts[day.toString()].orEmpty().sumOf { it.purchase.cents })
    }.toList()
}

@Composable
internal fun PeriodSelect(period: String,select: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val options = mapOf("Diario" to "Día","Semanal" to "Semana","Quincenal" to "Quincena","Mensual" to "Mes","Anual" to "Año")
    Box {
        OutlinedButton(onClick = { open = true }) { Text("Periodo · " + options[period] + " ▾") }
        DropdownMenu(open,{ open = false }) {
            options.forEach { (key,label) -> DropdownMenuItem(text = { Text(label) },onClick = { open = false; select(key) }) }
        }
    }
}

@Composable
internal fun ReportChart(days: List<DayTotal>,weekly: Boolean, yearly: Boolean = false) {
    val groups = days.groupBy { if (yearly) it.date.withDayOfMonth(1) else if (weekly) it.date.minusDays(it.date.dayOfWeek.value - 1L) else it.date }.values
    val peak = groups.maxOf { maxOf(it.sumOf(DayTotal::income),it.sumOf(DayTotal::spent),1L) }
    Text(if (yearly) "Resumen por mes" else if (weekly) "Resumen por semana" else "Resumen por día",style = MaterialTheme.typography.titleLarge)
    groups.forEach { group ->
        Column {
            Text(if (yearly) java.time.YearMonth.from(group.first().date).toString() else if (weekly) "${group.first().date} al ${group.last().date}" else group.first().date.toString())
            listOf("Ingresos" to group.sumOf(DayTotal::income),"Gastos" to group.sumOf(DayTotal::spent)).forEach { (label,value) ->
                Text("$label · " + money(value),style = MaterialTheme.typography.bodySmall)
                Box(Modifier.fillMaxWidth().height(6.dp).background(MaterialTheme.colorScheme.surfaceVariant)) {
                    Box(Modifier.fillMaxWidth(value.toFloat() / peak.toFloat()).fillMaxHeight()
                        .background(if (label == "Ingresos") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error))
                }
            }
        }
    }
}

@Composable
internal fun MovementControls(dao: ShoppingDao,entries: List<Movement>,defaultDate: LocalDate) {
    val scope = rememberCoroutineScope()
    var id by rememberSaveable { mutableStateOf("") }
    var income by rememberSaveable { mutableStateOf(false) }
    var date by rememberSaveable { mutableStateOf("") }
    var price by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var remove by rememberSaveable { mutableStateOf("") }
    var discard by rememberSaveable { mutableStateOf(false) }
    var edited by rememberSaveable { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    fun open(isIncome: Boolean,item: Movement? = null) {
        id = item?.id ?: UUID.randomUUID().toString()
        income = isIncome
        date = item?.date ?: defaultDate.toString()
        price = item?.let { BigDecimal.valueOf(it.cents,2).toPlainString() }.orEmpty()
        note = item?.note.orEmpty()
        edited = false
        error = ""
    }
    fun close() { if (!busy) { if (edited) discard = true else id = "" } }
    if (id.isEmpty()) Column {
    Row {
        TextButton(onClick = { open(true) }) { Text("Añadir ingreso") }
        TextButton(onClick = { open(false) }) { Text("Añadir gasto") }
    }
    entries.forEach { item ->
        Column {
            Text(item.date + " · " + (if (item.income) "Ingreso" else "Gasto") + " · " + money(item.cents))
            if (item.note.isNotBlank()) Text(item.note)
            Row {
                TextButton(onClick = { open(item.income,item) }) { Text("Editar") }
                TextButton(onClick = { remove = item.id }) { Text("Eliminar") }
            }
        }
    }
    }
    if (id.isNotEmpty()) Column {
            androidx.activity.compose.BackHandler { close() }
            Text(if (income) "Ingreso diario" else "Gasto diario", style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(date,{ date = it; edited = true },label = { Text("Fecha (AAAA-MM-DD)") }, singleLine = true)
            OutlinedTextField(price,{ price = it; edited = true },label = { Text("Importe (MXN)") }, singleLine = true)
            OutlinedTextField(note,{ note = it; edited = true },label = { Text("Concepto (opcional)") },singleLine = true)
            if (error.isNotEmpty()) Text(error)
            TextButton(enabled = !busy,onClick = {
            val cents = amount(price)
            val validDate = runCatching { LocalDate.parse(date) <= today() }.getOrDefault(false)
            if (cents == null || cents <= 0 || !validDate) error = "Indica un importe positivo y una fecha válida hasta hoy."
            else {
                busy = true
                val item = Movement(id,date,income,cents,note.trim())
                scope.launch {
                    try { dao.putMovement(item); id = ""; error = "" }
                    catch (e: Exception) { error = "No se pudo guardar." }
                    finally { busy = false }
                }
            }
        }) { Text("Guardar") }
        TextButton(onClick = ::close) { Text("Cancelar") }
    }
    if (discard) AlertDialog(onDismissRequest = { discard = false },title = { Text("¿Descartar los cambios?") },
        confirmButton = { TextButton(onClick = { id = ""; discard = false }) { Text("Descartar") } },
        dismissButton = { TextButton(onClick = { discard = false }) { Text("Seguir editando") } })
    if (remove.isNotEmpty()) AlertDialog(onDismissRequest = { remove = "" },title = { Text("¿Eliminar el movimiento?") },
        confirmButton = { TextButton(onClick = {
            val selected = remove
            scope.launch { try { dao.removeMovement(selected); remove = "" } catch (e: Exception) { error = "No se pudo eliminar."; remove = "" } }
        }) { Text("Eliminar") } },dismissButton = { TextButton(onClick = { remove = "" }) { Text("Cancelar") } })
    if (id.isEmpty() && error.isNotEmpty()) Text(error)
}


