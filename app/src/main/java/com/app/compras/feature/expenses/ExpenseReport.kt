package com.app.compras.feature.expenses

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.app.compras.R
import com.app.compras.core.designsystem.*
import com.app.compras.data.local.*
import com.app.compras.domain.shopping.*
import java.math.BigDecimal
import java.time.LocalDate

@Composable
internal fun PeriodSelect(period: String,select: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val options = mapOf("Diario" to stringResource(R.string.dia),"Semanal" to stringResource(R.string.semana),"Quincenal" to stringResource(R.string.quincena),"Mensual" to stringResource(R.string.mes),"Anual" to stringResource(R.string.ano))
    Box {
        OutlinedButton(onClick = { open = true }) { Text(stringResource(R.string.periodo,options.getValue(period))) }
        DropdownMenu(open,{ open = false }) {
            options.forEach { (key,label) -> DropdownMenuItem(text = { Text(label) },onClick = { open = false; select(key) }) }
        }
    }
}

@Composable
internal fun ReportChart(days: List<DayTotal>,weekly: Boolean, yearly: Boolean = false) {
    val groups = days.groupBy { if (yearly) it.date.withDayOfMonth(1) else if (weekly) it.date.minusDays(it.date.dayOfWeek.value - 1L) else it.date }.values
    val peak = groups.maxOf { maxOf(it.sumOf(DayTotal::income),it.sumOf(DayTotal::spent),1L) }
    Text(if (yearly) stringResource(R.string.resumen_por_mes) else if (weekly) stringResource(R.string.resumen_por_semana) else stringResource(R.string.resumen_por_dia),style = MaterialTheme.typography.titleLarge)
    groups.forEach { group ->
        Column {
            Text(if (yearly) java.time.YearMonth.from(group.first().date).toString() else if (weekly) stringResource(R.string.al,group.first().date,group.last().date) else group.first().date.toString())
            listOf(true to group.sumOf(DayTotal::income),false to group.sumOf(DayTotal::spent)).forEach { (income,value) ->
                Text((if (income) stringResource(R.string.ingresos,money(value)) else stringResource(R.string.gastos,money(value))),style = MaterialTheme.typography.bodySmall)
                Box(Modifier.fillMaxWidth().height(6.dp).background(MaterialTheme.colorScheme.surfaceVariant)) {
                    Box(Modifier.fillMaxWidth(value.toFloat() / peak.toFloat()).fillMaxHeight()
                        .background(if (income) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error))
                }
            }
        }
    }
}

/** Full-screen form for a new movement, or for [existing] when correcting one. */
@Composable
internal fun MovementEditor(expenses: ExpensesViewModel,id: String,income: Boolean,existing: Movement?,defaultDate: LocalDate,close: () -> Unit) {
    var date by rememberSaveable(id) { mutableStateOf(existing?.date ?: defaultDate.toString()) }
    var price by rememberSaveable(id) { mutableStateOf(existing?.let { BigDecimal.valueOf(it.cents,2).toPlainString() }.orEmpty()) }
    var note by rememberSaveable(id) { mutableStateOf(existing?.note.orEmpty()) }
    var edited by rememberSaveable(id) { mutableStateOf(false) }
    var discard by rememberSaveable { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    val res = LocalResources.current
    fun leave() { if (!busy) { if (edited) discard = true else close() } }
    androidx.activity.compose.BackHandler { leave() }
    Page {
        Text(if (income) stringResource(R.string.ingreso_diario) else stringResource(R.string.gasto_diario), style = MaterialTheme.typography.titleLarge)
        OutlinedTextField(date,{ date = it; edited = true },label = { Text(stringResource(R.string.fecha_aaaa_mm_dd)) }, singleLine = true)
        OutlinedTextField(price,{ price = it; edited = true },label = { Text(stringResource(R.string.importe_mxn)) }, singleLine = true)
        OutlinedTextField(note,{ note = it; edited = true },label = { Text(stringResource(R.string.concepto_opcional)) },singleLine = true)
        if (error.isNotEmpty()) Text(error,color = MaterialTheme.colorScheme.error)
        TextButton(enabled = !busy,onClick = {
            val cents = amount(price)
            val validDate = runCatching { LocalDate.parse(date) <= today() }.getOrDefault(false)
            if (cents == null || cents <= 0 || !validDate) error = res.getString(R.string.indica_un_importe_positivo_y_una)
            else {
                busy = true
                expenses.saveMovement(Movement(id,date,income,cents,note.trim())) { saved ->
                    busy = false
                    if (saved) close() else error = res.getString(R.string.no_se_pudo_guardar)
                }
            }
        }) { Text(stringResource(R.string.guardar)) }
        TextButton(onClick = ::leave) { Text(stringResource(R.string.cancelar)) }
    }
    if (discard) AlertDialog(onDismissRequest = { discard = false },title = { Text(stringResource(R.string.descartar_los_cambios)) },
        confirmButton = { TextButton(onClick = close) { Text(stringResource(R.string.descartar)) } },
        dismissButton = { TextButton(onClick = { discard = false }) { Text(stringResource(R.string.keep_editing)) } })
}

@Composable
internal fun MovementRow(item: Movement,edit: () -> Unit,remove: () -> Unit) {
    Column {
        Text(item.date + " · " + (if (item.income) stringResource(R.string.ingreso) else stringResource(R.string.gasto)) + " · " + money(item.cents))
        if (item.note.isNotBlank()) Text(item.note)
        Row {
            TextButton(onClick = edit) { Text(stringResource(R.string.editar)) }
            TextButton(onClick = remove) { Text(stringResource(R.string.eliminar)) }
        }
    }
}

@Composable
internal fun SpendingBreakdown(purchases: List<Receipt>,entries: List<Movement>) {
    var byCategory by rememberSaveable { mutableStateOf(true) }
    val category = stringResource(R.string.categoria)
    val store = stringResource(R.string.establecimiento)
    SelectValue(stringResource(R.string.desglose_del_gasto),if (byCategory) category else store,listOf(category,store)) { byCategory = it == category }
    val totals = remember(purchases,entries,byCategory) { spendingGroups(purchases,entries,byCategory) }
    if (totals.isEmpty()) Text(stringResource(R.string.sin_gastos_en_este_periodo))
    totals.entries.sortedByDescending { it.value }.forEach { Text(it.key + " · " + money(it.value)) }
}
