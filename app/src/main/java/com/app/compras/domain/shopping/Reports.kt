package com.app.compras.domain.shopping

import com.app.compras.data.local.*
import java.time.LocalDate

internal fun periodDates(day: LocalDate, period: String): Pair<LocalDate,LocalDate> {
    val start = when (period) {
        "Anual" -> day.withDayOfYear(1)
        "Diario" -> day
        "Semanal" -> day.minusDays(day.dayOfWeek.value - 1L)
        "Quincenal" -> day.withDayOfMonth(if (day.dayOfMonth <= 15) 1 else 16)
        else -> day.withDayOfMonth(1)
    }
    val end = when {
        period == "Anual" -> start.plusYears(1)
        period == "Diario" -> start.plusDays(1)
        period == "Semanal" -> start.plusWeeks(1)
        period == "Quincenal" && start.dayOfMonth == 1 -> start.withDayOfMonth(16)
        else -> start.withDayOfMonth(1).plusMonths(1)
    }
    return start to end
}

private fun budgetKey(period: String,start: LocalDate) = "$period/$start"

/**
 * Budget in force for the period that begins on [start]. Daily limits apply to one date. The others continue until
 * a later period changes them. Keys without a date come from earlier versions and cover every period before the first dated one.
 */
internal fun budgetFor(budgets: List<Budget>,period: String,start: LocalDate): Budget? {
    val key = budgetKey(period,start)
    if (period == "Diario") return budgets.firstOrNull { it.period == key }
    return budgets.filter { it.period.startsWith("$period/") && it.period <= key }.maxByOrNull { it.period }
        ?: budgets.firstOrNull { it.period == period }
}

/** Rows to save so that a new limit for one period leaves earlier periods, and later ones when correcting the past, as they were. */
internal fun budgetChanges(budgets: List<Budget>,period: String,start: LocalDate,cents: Long,today: LocalDate = today()): List<Budget> {
    val changed = Budget(budgetKey(period,start),cents)
    val next = periodDates(start,period).second
    if (period == "Diario" || next > today) return listOf(changed)
    val following = budgetFor(budgets,period,next) ?: return listOf(changed)
    return listOf(changed,Budget(budgetKey(period,next),following.cents))
}

internal data class DayTotal(val date: LocalDate,val income: Long,val spent: Long)

internal fun dailyTotals(start: LocalDate,end: LocalDate,purchases: List<Receipt>,entries: List<Movement>): List<DayTotal> {
    val receipts = purchases.groupBy { it.purchase.date }
    val movements = entries.groupBy { it.date }
    return generateSequence(start) { it.plusDays(1) }.takeWhile { it < end }.map { day ->
        val items = movements[day.toString()].orEmpty()
        DayTotal(day,items.filter { it.income }.sumOf { it.cents },
            items.filterNot { it.income }.sumOf { it.cents } + receipts[day.toString()].orEmpty().sumOf { it.purchase.cents })
    }.toList()
}

internal fun spendingGroups(purchases: List<Receipt>,entries: List<Movement>,byCategory: Boolean): Map<String,Long> {
    val totals = mutableMapOf<String,Long>()
    fun add(key: String,cents: Long) { totals[key] = totals.getOrDefault(key,0L) + cents }
    purchases.forEach { receipt ->
        when {
            !byCategory -> add(storeLabel(receipt.purchase),receipt.purchase.cents)
            receipt.lines.isEmpty() -> add(unclassified,receipt.purchase.cents)
            else -> receipt.lines.forEach { add(it.category,subtotal(it.quantity,it.unitCents)) }
        }
    }
    entries.filterNot { it.income }.forEach { add(if (byCategory) unclassified else "Sin establecimiento",it.cents) }
    return totals
}
