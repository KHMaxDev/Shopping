package com.app.compras.feature.expenses

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.app.compras.R
import com.app.compras.core.designsystem.*
import com.app.compras.data.local.*
import com.app.compras.domain.shopping.*
import com.app.compras.feature.purchases.PurchasesViewModel
import java.math.BigDecimal
import java.text.NumberFormat
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.launch

@Composable
fun Expenses(purchasesModel: PurchasesViewModel, expenses: ExpensesViewModel, alertsEnabled: Boolean, onBudgetAlerts: (Boolean) -> Unit, status: com.app.compras.feature.settings.SaveStatus, edit: (String) -> Unit, add: () -> Unit) {
    val history by purchasesModel.receipts.collectAsStateWithLifecycle()
    val budgets by expenses.budgets.collectAsStateWithLifecycle()
    var period by rememberSaveable { mutableStateOf("Diario") }
    var expanded by rememberSaveable { mutableStateOf("") }
    var editing by rememberSaveable(period) { mutableStateOf(false) }
    var limit by rememberSaveable(period) { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var removalFailed by remember { mutableStateOf(false) }
    var removal by rememberSaveable { mutableStateOf<String?>(null) }
    val movements by expenses.movements.collectAsStateWithLifecycle()
    var anchor by rememberSaveable { mutableStateOf(today().toString()) }
    val (start,end) = periodDates(LocalDate.parse(anchor),period)
    fun included(date: String) = date >= start.toString() && date < end.toString()
    val purchases = remember(history,start,end) { history.filter { included(it.purchase.date) } }
    val entries = remember(movements,start,end) { movements.filter { included(it.date) } }
    val report = remember(purchases,entries,start,end) { dailyTotals(start,end,purchases,entries) }
    val spent = report.sumOf { it.spent }
    val income = report.sumOf { it.income }
    val budget = budgetFor(budgets,period,start)
    var openMovement by rememberSaveable { mutableStateOf("") }
    var openIncome by rememberSaveable { mutableStateOf(false) }
    var movementRemoval by rememberSaveable { mutableStateOf("") }
    var movementFailed by remember { mutableStateOf(false) }
    val res = LocalResources.current
    val scroll = rememberLazyListState()
    fun open(income: Boolean,id: String = UUID.randomUUID().toString()) { openIncome = income; openMovement = id }
    if (openMovement.isNotEmpty()) {
        MovementEditor(expenses,openMovement,openIncome,movements.find { it.id == openMovement },minOf(today(),LocalDate.parse(anchor))) { openMovement = "" }
        return
    }
    LazyPage(scroll) {
        item(key = "summary") { Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Text(stringResource(R.string.expenses),style = MaterialTheme.typography.headlineMedium)
        ExpenseQuestions(history, movements)
        PeriodSelect(period) { period = it; error = ""; editing = false }
        Row {
            TextButton(onClick = { anchor = start.minusDays(1).toString(); editing = false }) { Text(stringResource(R.string.previous)) }
            TextButton(onClick = { anchor = today().toString(); editing = false }) { Text(stringResource(R.string.hoy)) }
            TextButton(enabled = end <= today(), onClick = { anchor = end.toString(); editing = false }) { Text(stringResource(R.string.siguiente)) }
        }
        Text(stringResource(R.string.al,start,end.minusDays(1)))
        Text(stringResource(R.string.recibiste_y_gastaste_saldo_del_periodo,money(income),money(spent),money(income - spent)))
        if (budget != null) {
            BudgetAlertControls(budget.cents, spent, alertsEnabled, onBudgetAlerts, status)
        }
        SpendingBreakdown(purchases,entries)
        Row {
            TextButton(onClick = { open(true) }) { Text(stringResource(R.string.anadir_ingreso)) }
            TextButton(onClick = { open(false) }) { Text(stringResource(R.string.anadir_gasto)) }
        }
        if (movementFailed) Text(stringResource(R.string.no_se_pudo_eliminar),color = MaterialTheme.colorScheme.error)
        } }
        items(entries,key = { "movement/" + it.id },contentType = { "movement" }) { item ->
            MovementRow(item,edit = { open(item.income,item.id) }) { movementRemoval = item.id }
        }
        item(key = "budget") { Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        if (period != "Diario") ReportChart(report,period == "Mensual",period == "Anual")
        if (period != "Diario") {
            val dailyLimits = budgets.filter { it.period.startsWith(stringResource(R.string.diario)) && included(it.period.substringAfter("/")) }
            if (dailyLimits.isNotEmpty()) Text(stringResource(R.string.presupuesto_acumulado_de_dias,dailyLimits.size,money(dailyLimits.sumOf { it.cents })))
        }
        if (budget != null) Text(stringResource(R.string.presupuesto_disponible,money(budget.cents),money(budget.cents - spent)))
        if (editing) {
            Field(stringResource(R.string.presupuesto_mxn),limit) { limit = it }
            if (period != "Diario") Text(stringResource(R.string.se_aplicara_desde_este_periodo_los))
            Button(onClick = {
                val cents = amount(limit)
                if (cents == null) error = res.getString(R.string.escribe_un_importe_valido)
                else expenses.saveBudgets(budgetChanges(budgets,period,start,cents)) { saved ->
                    if (saved) { editing = false; error = "" } else error = res.getString(R.string.no_se_pudo_guardar_el_presupuesto)
                }
            }) { Text(stringResource(R.string.guardar_presupuesto)) }
            if (error.isNotEmpty()) Text(error)
        } else OutlinedButton(onClick = { limit = budget?.let { BigDecimal.valueOf(it.cents,2).toPlainString() }.orEmpty(); editing = true }) { Text(stringResource(R.string.configurar_presupuesto)) }
        Text(stringResource(R.string.historial_de_compras),style = MaterialTheme.typography.titleLarge)
        Button(onClick = add) { Text(stringResource(R.string.registrar_compra)) }
        if (removalFailed) Text(stringResource(R.string.no_se_pudo_eliminar_la_compra),color = MaterialTheme.colorScheme.error)
        if (purchases.isEmpty()) Text(stringResource(R.string.aun_no_tienes_compras_registradas))
        } }
        items(purchases,key = { "purchase/" + it.purchase.id },contentType = { "purchase" }) { (p,lines) -> Column {
            OutlinedButton(onClick = { expanded = if (expanded == p.id) "" else p.id }) { Text(p.date + " · " + storeLabel(p) + " · " + money(p.cents)) }
            if (expanded == p.id) {
                TextButton(onClick = { edit(p.id) }) { Text(stringResource(R.string.editar_compra)) }
                TextButton(onClick = { removal = p.id }) { Text(stringResource(R.string.eliminar_compra)) }
                if(lines.isEmpty()) Text(stringResource(R.string.compra_sin_desglose))
                lines.sortedBy { it.position }.forEach { Text(it.product + " · " + it.quantity + " × " + money(it.unitCents) + " = " + money(subtotal(it.quantity,it.unitCents))) }
            }
        } }
    }
    if (movementRemoval.isNotEmpty()) AlertDialog(onDismissRequest = { movementRemoval = "" },title = { Text(stringResource(R.string.eliminar_el_movimiento)) },
        confirmButton = { TextButton(onClick = {
            expenses.removeMovement(movementRemoval) { removed -> movementFailed = !removed }
            movementRemoval = ""
        }) { Text(stringResource(R.string.eliminar)) } },dismissButton = { TextButton(onClick = { movementRemoval = "" }) { Text(stringResource(R.string.cancelar)) } })
    removal?.let { id ->
        AlertDialog(onDismissRequest = { removal = null }, title = { Text(stringResource(R.string.eliminar_esta_compra)) },
            text = { Text(stringResource(R.string.tambien_se_descontara_del_gasto_del)) },
            confirmButton = { TextButton(onClick = {
                removal = null
                purchasesModel.remove(id) { removed -> removalFailed = !removed }
            }) { Text(stringResource(R.string.eliminar)) } },
            dismissButton = { TextButton(onClick = { removal = null }) { Text(stringResource(R.string.cancelar)) } })
    }
}
