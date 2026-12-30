package com.app.compras.feature.expenses

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import com.app.compras.core.designsystem.*
import com.app.compras.core.speech.SpeechInputButton
import com.app.compras.data.local.Movement
import com.app.compras.data.local.Receipt
import com.app.compras.domain.shopping.*
import java.text.Normalizer
import java.time.LocalDate

@Composable
internal fun ExpenseQuestions(history: List<Receipt>, movements: List<Movement>) {
    var open by rememberSaveable { mutableStateOf(false) }
    var question by rememberSaveable { mutableStateOf("") }
    var submitted by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf("") }
    TextButton(onClick = { open = !open }) {
        Text(if (open) "Cerrar consulta" else "Preguntar por mis gastos")
    }
    if (!open) return
    OutlinedTextField(question,{ question = it; submitted = ""; error = "" },
        label = { Text("Pregunta sobre tus gastos") },
        supportingText = { Text("Ejemplo: ¿cuánto gasté esta semana?") }, singleLine = true)
    SpeechInputButton("Dictar pregunta", "¿Cuánto gasté este mes?", { text ->
        question = text
        submitted = text
        error = ""
    }, { error = it })
    Button(enabled = question.isNotBlank(),onClick = { submitted = question; error = "" }) { Text("Consultar") }
    if (error.isNotBlank()) Text(error)
    if (submitted.isBlank()) return
    val range = expenseQueryRange(submitted,today())
    if (range == null) {
        Text("Pregunta por el gasto de hoy, ayer, esta semana, quincena, mes o año. También puedes pedir el periodo anterior.")
        return
    }
    val (start,end) = range
    val spent = remember(history,movements,start,end) {
        dailyTotals(start,end,history,movements).sumOf { it.spent }
    }
    val last = end.minusDays(1)
    val dates = if (start == last) "el $start" else "del $start al $last"
    Text("Gasto registrado $dates: " + money(spent),style = MaterialTheme.typography.titleMedium)
}
