package com.app.compras.feature.expenses

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import com.app.compras.R
import com.app.compras.core.designsystem.*
import com.app.compras.domain.shopping.*
import com.app.compras.feature.settings.SaveStatus

internal enum class BudgetLevel { NEAR, REACHED, EXCEEDED }

internal fun budgetLevel(limit: Long, spent: Long): BudgetLevel? {
    val remaining = limit - spent
    return when {
        spent == 0L -> null
        remaining < 0 -> BudgetLevel.EXCEEDED
        remaining == 0L -> BudgetLevel.REACHED
        remaining <= limit / 5 -> BudgetLevel.NEAR
        else -> null
    }
}

@Composable
internal fun BudgetAlertControls(limit: Long, spent: Long, enabled: Boolean,
    onChange: (Boolean) -> Unit, status: SaveStatus) {
    var requested by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().toggleable(enabled, enabled = status != SaveStatus.SAVING,
        role = Role.Switch, onValueChange = { requested = true; onChange(it) }),
        verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.alertas_de_presupuesto), Modifier.weight(1f))
        Switch(checked = enabled, onCheckedChange = null)
    }
    if (enabled) budgetLevel(limit,spent)?.let { level ->
        Text(when (level) {
            BudgetLevel.EXCEEDED -> stringResource(R.string.superaste_el_presupuesto_por,money(spent - limit))
            BudgetLevel.REACHED -> stringResource(R.string.alcanzaste_el_limite_del_presupuesto)
            BudgetLevel.NEAR -> stringResource(R.string.has_usado_al_menos_el_80,money(limit - spent))
        }, style = MaterialTheme.typography.titleMedium)
    }
    if (requested && status == SaveStatus.ERROR) Text(stringResource(R.string.no_se_pudo_guardar_la_preferencia))
}
