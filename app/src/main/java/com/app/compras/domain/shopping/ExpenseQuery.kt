package com.app.compras.domain.shopping

import java.text.Normalizer
import java.time.LocalDate

private val expenseQuestion = Regex(
    """(?:cuanto (?:gaste|he gastado|llevo gastado)|(?:mis )?gastos)(?: de| en)? (.+)"""
)

internal fun expenseQueryRange(question: String, date: LocalDate): Pair<LocalDate,LocalDate>? {
    val normalized = Normalizer.normalize(question.lowercase(), Normalizer.Form.NFD)
        .replace(Regex("""\p{M}+"""), "").trim(' ', '¿', '?', '.', '¡', '!').trim().replace(Regex("""\s+"""), " ")
    val whenAsked = expenseQuestion.matchEntire(normalized)?.groupValues?.get(1) ?: return null
    val period = when (whenAsked) {
        "hoy", "ayer" -> "Diario"
        "esta semana", "la semana pasada" -> "Semanal"
        "esta quincena", "la quincena pasada" -> "Quincenal"
        "este mes", "el mes pasado" -> "Mensual"
        "este ano", "el ano pasado" -> "Anual"
        else -> return null
    }
    val current = periodDates(date,period)
    val previous = whenAsked == "ayer" || whenAsked.endsWith("pasado") || whenAsked.endsWith("pasada")
    return if (previous) periodDates(current.first.minusDays(1),period) else current
}
