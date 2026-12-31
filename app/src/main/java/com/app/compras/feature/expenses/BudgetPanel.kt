package com.app.compras.feature.expenses

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.app.compras.R
import com.app.compras.core.designsystem.*
import com.app.compras.data.local.Receipt
import com.app.compras.domain.shopping.*

/** What is left to spend today, or a way to set a budget when there is none. */
@Composable
internal fun BudgetPanel(receipts: List<Receipt>, expenses: ExpensesViewModel, openBudget: () -> Unit) {
    val budgets by expenses.budgets.collectAsStateWithLifecycle()
    val movements by expenses.movements.collectAsStateWithLifecycle()
    val today = today()
    val status = remember(budgets, receipts, movements, today) { budgetStatus(budgets, receipts, movements, today) }
    if (status == null) {
        Text(stringResource(R.string.sin_presupuesto))
        SecondaryButton(stringResource(R.string.poner_presupuesto), openBudget)
        return
    }
    val period = stringResource(when (status.period) {
        "Diario" -> R.string.para_hoy
        "Semanal" -> R.string.esta_semana
        "Quincenal" -> R.string.esta_quincena
        "Anual" -> R.string.este_ano
        else -> R.string.este_mes
    })
    Panel {
        val over = status.remaining < 0
        Text(stringResource(if (over) R.string.te_pasaste else R.string.te_quedan, period))
        Text(money(if (over) -status.remaining else status.remaining), style = MaterialTheme.typography.displaySmall,
            color = if (over) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
        val share = if (status.limit == 0L) 1f else (status.spent.toFloat() / status.limit).coerceIn(0f, 1f)
        LinearProgressIndicator({ share }, Modifier.fillMaxWidth().height(10.dp).clearAndSetSemantics { }, trackColor = MaterialTheme.colorScheme.primaryContainer,
            color = if (over) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary, drawStopIndicator = { })
        Text(stringResource(R.string.gastaste_de, money(status.spent), money(status.limit)))
    }
}
