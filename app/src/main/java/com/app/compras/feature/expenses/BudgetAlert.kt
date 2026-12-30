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
import androidx.compose.ui.semantics.Role
import com.app.compras.core.designsystem.*
import com.app.compras.domain.shopping.*
import com.app.compras.feature.settings.SaveStatus

internal fun budgetAlert(limit: Long, spent: Long): String? {
    val remaining = limit - spent
    return when {
        spent == 0L -> null
        remaining < 0 -> "Superaste el presupuesto por " + money(-remaining) + "."
        remaining == 0L -> "Alcanzaste el límite del presupuesto."
        remaining <= limit / 5 -> "Has usado al menos el 80 % del presupuesto. Te quedan " + money(remaining) + "."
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
        Text("Alertas de presupuesto", Modifier.weight(1f))
        Switch(checked = enabled, onCheckedChange = null)
    }
    if (enabled) budgetAlert(limit,spent)?.let {
        Text(it, style = MaterialTheme.typography.titleMedium)
    }
    if (requested && status == SaveStatus.ERROR) Text("No se pudo guardar la preferencia de alertas.")
}
