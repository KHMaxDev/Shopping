package com.app.compras.feature.purchases

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.app.compras.R
import com.app.compras.core.designsystem.*
import com.app.compras.data.local.subtotal
import com.app.compras.domain.shopping.*
import com.app.compras.feature.expenses.BudgetPanel
import com.app.compras.feature.expenses.ExpensesViewModel
import java.time.LocalDate

/** Explains a purchase: what it included, where it could have cost less and what is left to spend. */
@Composable
internal fun PurchaseSummary(id: String, justSaved: Boolean, purchases: PurchasesViewModel, expenses: ExpensesViewModel,
    edit: () -> Unit, openBudget: () -> Unit, close: () -> Unit) {
    val receipts by purchases.receipts.collectAsStateWithLifecycle()
    var confirming by rememberSaveable { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val receipt = receipts.find { it.purchase.id == id }
    if (receipt == null) {
        Page { Text(stringResource(R.string.cargando_compra)); SecondaryButton(stringResource(R.string.volver), close) }
        return
    }
    val purchase = receipt.purchase
    val review = remember(receipt, receipts) { reviewPrices(receipt, receipts) }
    if (confirming) AlertDialog({ confirming = false }, title = { Text(stringResource(R.string.eliminar_esta_compra)) },
        text = { Text(stringResource(R.string.tambien_se_descontara_del_gasto_del)) },
        confirmButton = { DialogButton(stringResource(R.string.eliminar), {
            confirming = false
            purchases.remove(id) { removed -> if (removed) close() else failed = true }
        }, danger = true) },
        dismissButton = { DialogButton(stringResource(R.string.cancelar), { confirming = false }) })
    FormPage(bottom = { PrimaryButton(stringResource(R.string.listo), close) }) {
        PageHeading(stringResource(if (justSaved) R.string.compra_guardada else R.string.tu_compra))
        Panel {
            Text(storeLabel(purchase), style = MaterialTheme.typography.titleLarge)
            Text(dayLabel(LocalDate.parse(purchase.date)))
            Text(money(purchase.cents), style = MaterialTheme.typography.displaySmall)
        }
        if (review.isEmpty()) Text(stringResource(R.string.compra_sin_productos))
        review.forEach { item ->
            Panel {
                AmountRow(item.line.product, money(subtotal(item.line.quantity, item.line.unitCents)))
                if (item.line.quantity != "1") Text(stringResource(R.string.cantidad_por_precio, item.line.quantity, money(item.line.unitCents)))
                val cheaper = item.cheaper
                if (cheaper != null) {
                    val date = LocalDate.parse(cheaper.purchase.date)
                    val store = storeLabel(cheaper.purchase)
                    val price = money(cheaper.unitCents)
                    Text(when (date) {
                        today() -> stringResource(R.string.costo_menos_hoy, store, price)
                        today().minusDays(1) -> stringResource(R.string.costo_menos_ayer, store, price)
                        else -> stringResource(R.string.costo_menos_el, store, price, dayText(date, today()))
                    }, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleMedium)
                } else if (item.comparedStores > 0) Text(stringResource(R.string.mejor_precio_conocido))
            }
        }
        val saving = review.sumOf { it.savedCents }
        if (saving > 0) Text(stringResource(R.string.pudiste_pagar_menos, money(saving)), style = MaterialTheme.typography.titleLarge)
        else if (review.isNotEmpty() && review.all { it.comparedStores == 0 }) Text(stringResource(R.string.sin_precios_para_comparar))
        BudgetPanel(receipts, expenses, openBudget)
        SecondaryButton(stringResource(R.string.corregir_compra), edit, icon = Icons.Outlined.Edit)
        if (failed) ErrorText(stringResource(R.string.no_se_pudo_eliminar_la_compra))
        if (!justSaved) DangerButton(stringResource(R.string.eliminar_compra), { confirming = true }, icon = Icons.Outlined.Delete)
    }
}
