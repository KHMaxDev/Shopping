package com.app.compras.core.designsystem

import android.content.res.Configuration
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.app.compras.R
import com.app.compras.domain.shopping.dayText
import com.app.compras.domain.shopping.today
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Locale

/** [number] opens the numeric keyboard. A non-empty [error] is shown under the field. */
@Composable
internal fun Field(label: String, value: String, modifier: Modifier = Modifier, number: Boolean = false, error: String = "", hint: String = "", change: (String) -> Unit) {
    OutlinedTextField(value, change, modifier.fillMaxWidth(), label = { Text(label) }, singleLine = true, isError = error.isNotEmpty(),
        supportingText = if (error.isEmpty() && hint.isEmpty()) null else ({ Text(error.ifEmpty { hint }) }),
        keyboardOptions = if (number) KeyboardOptions(keyboardType = KeyboardType.Decimal) else KeyboardOptions(capitalization = KeyboardCapitalization.Sentences))
}

@Composable
internal fun ErrorText(text: String) {
    if (text.isNotEmpty()) Text(text, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyLarge,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
}

@Composable
internal fun SelectValue(label: String, value: String, options: List<String>, select: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        SecondaryButton("$label: $value", { open = true }, icon = Icons.Outlined.ArrowDropDown)
        DropdownMenu(open, { open = false }) {
            options.forEach { item -> DropdownMenuItem(text = { Text(item, style = MaterialTheme.typography.bodyLarge) },
                onClick = { open = false; select(item) }, modifier = Modifier.heightIn(min = touchHeight)) }
        }
    }
}

/** A choice that says it is selected with a check mark, not only with color. */
@Composable
internal fun ChoiceButton(text: String, chosen: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val state = Modifier.semantics { selected = chosen }
    if (chosen) PrimaryButton(text, onClick, modifier.then(state), icon = Icons.Outlined.Check) else SecondaryButton(text, onClick, modifier.then(state))
}

@Composable
internal fun dayLabel(date: LocalDate): String = when (date) {
    today() -> stringResource(R.string.hoy)
    today().minusDays(1) -> stringResource(R.string.ayer)
    else -> dayText(date, today())
}

private fun LocalDate.millis() = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
private fun Long.day() = Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()

/** Today, yesterday or a day from the calendar. [date] is null until the user chooses. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DayPicker(label: String, date: LocalDate?, error: String = "", select: (LocalDate) -> Unit) {
    var calendar by remember { mutableStateOf(false) }
    val today = today()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, style = MaterialTheme.typography.titleMedium)
        ChoiceButton(stringResource(R.string.hoy), date == today) { select(today) }
        ChoiceButton(stringResource(R.string.ayer), date == today.minusDays(1)) { select(today.minusDays(1)) }
        val other = date?.takeIf { it != today && it != today.minusDays(1) }
        ChoiceButton(other?.let { stringResource(R.string.otro_dia_elegido, dayText(it, today)) } ?: stringResource(R.string.otro_dia), other != null) { calendar = true }
        ErrorText(error)
    }
    if (!calendar) return
    // The app is only in Spanish, so the calendar does not follow the language of the phone.
    val spanish = Locale.forLanguageTag("es-MX")
    val state = remember {
        DatePickerState(spanish, initialSelectedDateMillis = (date ?: today).millis(), selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis.day() <= today
            override fun isSelectableYear(year: Int) = year <= today.year
        })
    }
    DatePickerDialog({ calendar = false },
        confirmButton = { DialogButton(stringResource(R.string.elegir_dia), { state.selectedDateMillis?.let { select(it.day()) }; calendar = false }) },
        dismissButton = { DialogButton(stringResource(R.string.cancelar), { calendar = false }) }) {
        // The month and weekday names come from the configuration, not from the state.
        val configuration = Configuration(LocalConfiguration.current).apply { setLocale(spanish) }
        CompositionLocalProvider(LocalConfiguration provides configuration) {
            DatePicker(state, title = null, showModeToggle = false, headline = {
                Text(state.selectedDateMillis?.let { dayText(it.day(), today) }.orEmpty(), Modifier.padding(start = 24.dp, top = 16.dp, bottom = 12.dp), style = MaterialTheme.typography.titleLarge)
            })
        }
    }
}
