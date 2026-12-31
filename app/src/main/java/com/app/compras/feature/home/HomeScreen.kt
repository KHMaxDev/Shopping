package com.app.compras.feature.home

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.app.compras.R
import com.app.compras.core.designsystem.*
import com.app.compras.domain.shopping.*
import com.app.compras.feature.expenses.BudgetPanel
import com.app.compras.feature.expenses.ExpensesViewModel
import com.app.compras.feature.lists.ListsViewModel
import com.app.compras.feature.purchases.PurchasesViewModel

@Composable
internal fun HomeScreen(name: String, purchases: PurchasesViewModel, expenses: ExpensesViewModel, lists: ListsViewModel,
    openList: (String) -> Unit, record: () -> Unit, openBudget: () -> Unit) {
    val receipts by purchases.receipts.collectAsStateWithLifecycle()
    val allLists by lists.lists.collectAsStateWithLifecycle()
    val entries by lists.entries.collectAsStateWithLifecycle()
    val current = remember(allLists, entries) { currentList(allLists, entries) }
    Page {
        Text(if (name.isBlank()) stringResource(R.string.home_title) else stringResource(R.string.home_greeting, name),
            style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { heading() })
        if (current == null) {
            Text(stringResource(R.string.inicio_sin_lista))
            PrimaryButton(stringResource(R.string.hacer_mi_lista), { openList("") }, icon = Icons.AutoMirrored.Outlined.List)
        } else {
            val today = today()
            val known = remember(current, receipts, today) { estimateEntries(current.pending, receipts, today) }
            Panel {
                Text(current.list.name, style = MaterialTheme.typography.titleLarge)
                Text(pluralStringResource(R.plurals.productos_por_comprar, current.pending.size, current.pending.size))
                if (known.size == current.pending.size) Text(stringResource(R.string.costo_estimado, money(known.sum())))
                else if (known.isNotEmpty()) Text(stringResource(R.string.costo_conocido, money(known.sum()), known.size, current.pending.size))
            }
            PrimaryButton(stringResource(R.string.ver_mi_lista), { openList(current.list.id) }, icon = Icons.AutoMirrored.Outlined.List)
        }
        SecondaryButton(stringResource(R.string.anotar_mi_compra), record, icon = Icons.Outlined.Edit)
        BudgetPanel(receipts, expenses, openBudget)
    }
}
