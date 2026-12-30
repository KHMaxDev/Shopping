package com.app.compras.feature.expenses

import com.app.compras.feature.purchases.PurchasesViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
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
        MovementControls(expenses, entries, minOf(today(), LocalDate.parse(anchor)))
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
                else expenses.saveBudgets(budgetChanges(budgets,period,start,cents)) { saved ->
                    if (saved) { editing = false; error = "" } else error = "No se pudo guardar el presupuesto."
                }
            }) { Text("Guardar presupuesto") }
            if (error.isNotEmpty()) Text(error)
        } else OutlinedButton(onClick = { limit = budget?.let { BigDecimal.valueOf(it.cents,2).toPlainString() }.orEmpty(); editing = true }) { Text("Configurar presupuesto") }
        Text("Historial de compras",style = MaterialTheme.typography.titleLarge)
        Button(onClick = add) { Text("Registrar compra") }
        if (removalFailed) Text("No se pudo eliminar la compra.",color = MaterialTheme.colorScheme.error)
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
                removal = null
                purchasesModel.remove(id) { removed -> removalFailed = !removed }
            }) { Text("Eliminar") } },
            dismissButton = { TextButton(onClick = { removal = null }) { Text("Cancelar") } })
    }
}
