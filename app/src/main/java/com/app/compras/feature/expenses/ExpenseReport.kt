package com.app.compras.feature.expenses

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDropDown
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
        SecondaryButton(stringResource(R.string.periodo,options.getValue(period)),{ open = true },icon = Icons.Outlined.ArrowDropDown)
        DropdownMenu(open,{ open = false }) {
            options.forEach { (key,label) -> DropdownMenuItem(text = { Text(label,style = MaterialTheme.typography.bodyLarge) },onClick = { open = false; select(key) },modifier = Modifier.heightIn(min = touchHeight)) }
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
                Box(Modifier.fillMaxWidth().height(10.dp).background(MaterialTheme.colorScheme.surfaceVariant)) {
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
    var checked by rememberSaveable(id) { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    val res = LocalResources.current
    fun leave() { if (!busy) { if (edited) discard = true else close() } }
    androidx.activity.compose.BackHandler { leave() }
    fun save() {
        checked = true
        val cents = amount(price)
        if (cents == null || cents <= 0 || LocalDate.parse(date) > today()) return
        busy = true
        expenses.saveMovement(Movement(id,date,income,cents,note.trim())) { saved ->
            busy = false
            if (saved) close() else error = res.getString(R.string.no_se_pudo_guardar)
        }
    }
    FormPage(bottom = {
        ErrorText(error)
        PrimaryButton(stringResource(R.string.guardar),::save,enabled = !busy)
        SecondaryButton(stringResource(R.string.cancelar),::leave)
    }) {
        PageHeading(stringResource(if (income) R.string.ingreso_diario else R.string.gasto_diario))
        Field(stringResource(R.string.importe_mxn),price,number = true,
            error = if (checked && (amount(price) ?: 0L) <= 0L) stringResource(R.string.escribe_un_precio) else "") { price = it; edited = true }
        DayPicker(stringResource(R.string.que_dia),LocalDate.parse(date)) { date = it.toString(); edited = true }
        Field(stringResource(R.string.concepto_opcional),note) { note = it; edited = true }
    }
    if (discard) AlertDialog(onDismissRequest = { discard = false },title = { Text(stringResource(R.string.descartar_los_cambios)) },
        confirmButton = { DialogButton(stringResource(R.string.descartar),close,danger = true) },
        dismissButton = { DialogButton(stringResource(R.string.keep_editing),{ discard = false }) })
}

@Composable
internal fun MovementRow(item: Movement,edit: () -> Unit,remove: () -> Unit) {
    Panel {
        AmountRow(stringResource(if (item.income) R.string.ingreso else R.string.gasto),money(item.cents))
        Text(dayLabel(LocalDate.parse(item.date)))
        if (item.note.isNotBlank()) Text(item.note)
        SideBySide({ modifier -> SecondaryButton(stringResource(R.string.editar),edit,modifier) },
            { modifier -> DangerButton(stringResource(R.string.eliminar),remove,modifier) })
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
    totals.entries.sortedByDescending { it.value }.forEach { AmountRow(it.key,money(it.value)) }
}
