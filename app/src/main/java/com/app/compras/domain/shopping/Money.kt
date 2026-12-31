package com.app.compras.domain.shopping

import java.math.BigDecimal
import java.text.NumberFormat
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

internal fun money(cents: Long) = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-MX")).format(BigDecimal.valueOf(cents, 2))
internal fun today() = LocalDate.now(ZoneId.of("America/Cancun"))

private fun spanish(pattern: String) = DateTimeFormatter.ofPattern(pattern, Locale.forLanguageTag("es-MX"))
private val dayOfYear = spanish("d 'de' MMMM")
private val fullDay = spanish("d 'de' MMMM 'de' yyyy")

/** A date as people say it. The year only appears when it is not the one of [today]. */
internal fun dayText(date: LocalDate, today: LocalDate): String = date.format(if (date.year == today.year) dayOfYear else fullDay)
