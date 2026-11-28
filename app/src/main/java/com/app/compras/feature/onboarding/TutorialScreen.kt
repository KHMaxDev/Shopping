package com.app.compras.feature.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import com.app.compras.R
import com.app.compras.core.designsystem.*
import com.app.compras.feature.settings.SaveStatus

@Composable
fun TutorialScreen(replay: Boolean, status: SaveStatus, onDone: () -> Unit) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    BackHandler(step > 0) { step-- }
    val titles = listOf(R.string.welcome, R.string.tutorial_title_2, R.string.tutorial_title_3)
    val bodies = listOf(R.string.welcome_body, R.string.tutorial_body_2, R.string.tutorial_body_3)
    Page {
        Text(stringResource(R.string.app_name), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.tutorial_step, step + 1), style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        PageTitle(stringResource(titles[step]), stringResource(bodies[step]))
        InfoCard(stringResource(R.string.local_label), stringResource(R.string.foundation_body))
        if (status == SaveStatus.ERROR) Text(stringResource(R.string.save_error), color = MaterialTheme.colorScheme.error)
        Button(onClick = { if (step < 2) step++ else onDone() }, enabled = status != SaveStatus.SAVING,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text(stringResource(if (step < 2) R.string.next else if (replay) R.string.close_tutorial else R.string.start))
        }
        if (step > 0) OutlinedButton(onClick = { step-- }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.previous)) }
        TextButton(onClick = onDone, enabled = status != SaveStatus.SAVING, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(if (replay) R.string.close_tutorial else R.string.skip))
        }
    }
}
