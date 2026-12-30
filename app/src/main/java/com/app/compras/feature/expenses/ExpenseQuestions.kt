package com.app.compras.feature.expenses

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.res.stringResource
import com.app.compras.R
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
        Text(if (open) stringResource(R.string.cerrar_consulta) else stringResource(R.string.preguntar_por_mis_gastos))
    }
    if (!open) return
    OutlinedTextField(question,{ question = it; submitted = ""; error = "" },
        label = { Text(stringResource(R.string.pregunta_sobre_tus_gastos)) },
        supportingText = { Text(stringResource(R.string.ejemplo_cuanto_gaste_esta_semana)) }, singleLine = true)
    SpeechInputButton(stringResource(R.string.dictar_pregunta), stringResource(R.string.cuanto_gaste_este_mes), { text ->
        question = text
        submitted = text
        error = ""
    }, { error = it })
    Button(enabled = question.isNotBlank(),onClick = { submitted = question; error = "" }) { Text(stringResource(R.string.consultar)) }
    if (error.isNotBlank()) Text(error)
    if (submitted.isBlank()) return
    val range = expenseQueryRange(submitted,today())
    if (range == null) {
        Text(stringResource(R.string.pregunta_por_el_gasto_de_hoy))
        return
    }
    val (start,end) = range
    val spent = remember(history,movements,start,end) {
        dailyTotals(start,end,history,movements).sumOf { it.spent }
    }
    val last = end.minusDays(1)
    Text(if (start == last) stringResource(R.string.gasto_registrado_el,start,money(spent)) else stringResource(R.string.gasto_registrado_del_al,start,last,money(spent)),style = MaterialTheme.typography.titleMedium)
}
