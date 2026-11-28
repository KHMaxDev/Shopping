package com.app.compras.feature.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import com.app.compras.R
import com.app.compras.core.designsystem.*
import com.app.compras.domain.model.*

@Composable
fun ProfileScreen(settings: UserSettings, name: String, status: SaveStatus, onName: (String) -> Unit,
    onSave: () -> Unit, onTypography: (Float, FontChoice) -> Unit, onTutorial: () -> Unit) {
    val saving = status == SaveStatus.SAVING
    Page {
        PageTitle(stringResource(R.string.profile_title), stringResource(R.string.profile_body))
        OutlinedTextField(value = name, onValueChange = onName, modifier = Modifier.fillMaxWidth(),
            enabled = !saving, singleLine = true, isError = name.trim().length > 80,
            label = { Text(stringResource(R.string.name_label)) },
            supportingText = { Text(stringResource(if (name.trim().length > 80) R.string.name_error else R.string.name_hint)) })
        Button(onClick = onSave, enabled = !saving && name.trim().length <= 80, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(if (saving) R.string.saving else R.string.save_profile))
        }
        if (status == SaveStatus.SAVED || status == SaveStatus.ERROR) {
            Text(stringResource(if (status == SaveStatus.SAVED) R.string.saved else R.string.save_error),
                color = if (status == SaveStatus.ERROR) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        }
        Text(stringResource(R.string.text_size), style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
        Text(stringResource(R.string.text_size_hint), style = MaterialTheme.typography.bodyMedium)
        Column(Modifier.selectableGroup()) {
            listOf(1f to R.string.size_normal, 1.25f to R.string.size_large, 1.5f to R.string.size_largest).forEach { (scale, label) ->
                Choice(stringResource(label), settings.fontScale == scale, !saving) { onTypography(scale, settings.fontChoice) }
            }
        }
        Text(stringResource(R.string.font_family), style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
        Column(Modifier.selectableGroup()) {
            listOf(FontChoice.SYSTEM to R.string.font_system, FontChoice.SANS to R.string.font_sans, FontChoice.SERIF to R.string.font_serif).forEach { (font, label) ->
                Choice(stringResource(label), settings.fontChoice == font, !saving) { onTypography(settings.fontScale, font) }
            }
        }
        InfoCard(stringResource(R.string.preview_title), stringResource(R.string.preview_body))
        OutlinedButton(onClick = onTutorial, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.repeat_tutorial)) }
        InfoCard(stringResource(R.string.privacy_title), stringResource(R.string.privacy_body))
    }
}

@Composable
private fun Choice(label: String, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
        .padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        RadioButton(selected = selected, onClick = null, enabled = enabled)
        Spacer(Modifier.width(16.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge)
    }
}
