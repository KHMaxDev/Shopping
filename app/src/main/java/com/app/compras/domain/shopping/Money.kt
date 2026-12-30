package com.app.compras.domain.shopping

import java.math.BigDecimal
import java.text.NumberFormat
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

internal fun money(cents: Long) = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-MX")).format(BigDecimal.valueOf(cents, 2))
internal fun today() = LocalDate.now(ZoneId.of("America/Cancun"))
