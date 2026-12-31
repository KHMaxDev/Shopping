package com.app.compras.feature.expenses

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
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
fun Expenses(purchasesModel: PurchasesViewModel, expenses: ExpensesViewModel, alertsEnabled: Boolean, onBudgetAlerts: (Boolean) -> Unit, status: com.app.compras.feature.settings.SaveStatus, open: (String) -> Unit, add: () -> Unit) {
    val history by purchasesModel.receipts.collectAsStateWithLifecycle()
    val budgets by expenses.budgets.collectAsStateWithLifecycle()
    var period by rememberSaveable { mutableStateOf("Diario") }
    var editing by rememberSaveable(period) { mutableStateOf(false) }
    var limit by rememberSaveable(period) { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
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
    fun openMovement(income: Boolean,id: String = UUID.randomUUID().toString()) { openIncome = income; openMovement = id }
    if (openMovement.isNotEmpty()) {
        MovementEditor(expenses,openMovement,openIncome,movements.find { it.id == openMovement },minOf(today(),LocalDate.parse(anchor))) { openMovement = "" }
        return
    }
    LazyPage(scroll) {
        item(key = "summary") { Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Text(stringResource(R.string.expenses),style = MaterialTheme.typography.headlineMedium)
        ExpenseQuestions(history, movements)
        PeriodSelect(period) { period = it; error = ""; editing = false }
        val last = end.minusDays(1)
        Text(if (start == last) dayLabel(start) else stringResource(R.string.al,dayText(start,today()),dayText(last,today())),style = MaterialTheme.typography.titleMedium)
        SideBySide({ modifier -> SecondaryButton(stringResource(R.string.previous),{ anchor = start.minusDays(1).toString(); editing = false },modifier) },
            { modifier -> SecondaryButton(stringResource(R.string.siguiente),{ anchor = end.toString(); editing = false },modifier,enabled = end <= today()) })
        if (today().toString() !in start.toString()..last.toString()) SecondaryButton(stringResource(R.string.volver_a_hoy),{ anchor = today().toString(); editing = false })
        Text(stringResource(R.string.recibiste_y_gastaste_saldo_del_periodo,money(income),money(spent),money(income - spent)))
        if (budget != null) {
            BudgetAlertControls(budget.cents, spent, alertsEnabled, onBudgetAlerts, status)
        }
        SpendingBreakdown(purchases,entries)
        SecondaryButton(stringResource(R.string.anadir_ingreso),{ openMovement(true) })
        SecondaryButton(stringResource(R.string.anadir_gasto),{ openMovement(false) })
        if (movementFailed) Text(stringResource(R.string.no_se_pudo_eliminar),color = MaterialTheme.colorScheme.error)
        } }
        items(entries,key = { "movement/" + it.id },contentType = { "movement" }) { item ->
            MovementRow(item,edit = { openMovement(item.income,item.id) }) { movementRemoval = item.id }
        }
        item(key = "budget") { Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        if (period != "Diario") ReportChart(report,period == "Mensual",period == "Anual")
        if (period != "Diario") {
            val dailyLimits = budgets.filter { it.period.startsWith(stringResource(R.string.diario)) && included(it.period.substringAfter("/")) }
            if (dailyLimits.isNotEmpty()) Text(stringResource(R.string.presupuesto_acumulado_de_dias,dailyLimits.size,money(dailyLimits.sumOf { it.cents })))
        }
        if (budget != null) Text(stringResource(R.string.presupuesto_disponible,money(budget.cents),money(budget.cents - spent)))
        if (editing) {
            Field(stringResource(R.string.presupuesto_mxn),limit,number = true,error = error) { limit = it; error = "" }
            if (period != "Diario") Text(stringResource(R.string.se_aplicara_desde_este_periodo_los))
            SecondaryButton(stringResource(R.string.guardar_presupuesto),onClick = {
                val cents = amount(limit)
                if (cents == null) error = res.getString(R.string.escribe_un_importe_valido)
                else expenses.saveBudgets(budgetChanges(budgets,period,start,cents)) { saved ->
                    if (saved) { editing = false; error = "" } else error = res.getString(R.string.no_se_pudo_guardar_el_presupuesto)
                }
            })
        } else SecondaryButton(stringResource(R.string.configurar_presupuesto),onClick = { limit = budget?.let { BigDecimal.valueOf(it.cents,2).toPlainString() }.orEmpty(); editing = true })
        Text(stringResource(R.string.historial_de_compras),style = MaterialTheme.typography.titleLarge)
        PrimaryButton(stringResource(R.string.anotar_mi_compra),add)
        if (purchases.isEmpty()) Text(stringResource(R.string.aun_no_tienes_compras_registradas))
        } }
        items(purchases,key = { "purchase/" + it.purchase.id },contentType = { "purchase" }) { (p,_) ->
            Panel(Modifier.clickable(role = Role.Button) { open(p.id) }) {
                AmountRow(storeLabel(p),money(p.cents))
                Text(dayLabel(LocalDate.parse(p.date)))
                Text(stringResource(R.string.ver_detalle),color = MaterialTheme.colorScheme.primary,style = MaterialTheme.typography.titleSmall)
            }
        }
    }
    if (movementRemoval.isNotEmpty()) AlertDialog(onDismissRequest = { movementRemoval = "" },title = { Text(stringResource(R.string.eliminar_el_movimiento)) },
        confirmButton = { DialogButton(stringResource(R.string.eliminar),{
            expenses.removeMovement(movementRemoval) { removed -> movementFailed = !removed }
            movementRemoval = ""
        },danger = true) },dismissButton = { DialogButton(stringResource(R.string.cancelar),{ movementRemoval = "" }) })
}
