package com.app.compras

import com.app.compras.data.local.Budget
import com.app.compras.domain.shopping.budgetChanges
import com.app.compras.domain.shopping.budgetFor
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class BudgetPeriodTest {
    private val today = LocalDate.parse("2026-12-30")
    private val october = LocalDate.parse("2026-10-01")
    private val november = LocalDate.parse("2026-11-01")
    private val december = LocalDate.parse("2026-12-01")
    private fun List<Budget>.apply(changes: List<Budget>) = (this + changes).associateBy { it.period }.values.toList()

    @Test fun changingTheCurrentBudgetKeepsEarlierPeriods() {
        val saved = listOf(Budget("Mensual",100000))
        val after = saved.apply(budgetChanges(saved,"Mensual",december,150000,today))
        assertEquals(100000L,budgetFor(after,"Mensual",november)?.cents)
        assertEquals(150000L,budgetFor(after,"Mensual",december)?.cents)
    }

    @Test fun aBudgetContinuesUntilItIsChanged() {
        val saved = listOf(Budget("Mensual/2026-10-01",80000))
        assertEquals(80000L,budgetFor(saved,"Mensual",december)?.cents)
        assertNull(budgetFor(saved,"Mensual",october.minusMonths(1)))
    }

    @Test fun correctingAPastPeriodDoesNotChangeLaterOnes() {
        val saved = listOf(Budget("Mensual",100000))
        val after = saved.apply(budgetChanges(saved,"Mensual",october,70000,today))
        assertEquals(70000L,budgetFor(after,"Mensual",october)?.cents)
        assertEquals(100000L,budgetFor(after,"Mensual",november)?.cents)
        assertEquals(100000L,budgetFor(after,"Mensual",october.minusMonths(1))?.cents)
    }

    @Test fun aLaterOwnBudgetIsNotReplacedWhenCorrectingThePast() {
        val saved = listOf(Budget("Mensual",100000),Budget("Mensual/2026-11-01",120000))
        val after = saved.apply(budgetChanges(saved,"Mensual",october,70000,today))
        assertEquals(120000L,budgetFor(after,"Mensual",november)?.cents)
    }

    @Test fun dailyBudgetsApplyOnlyToTheirDate() {
        val day = LocalDate.parse("2026-12-30")
        val saved = budgetChanges(emptyList(),"Diario",day,5000,today)
        assertEquals(listOf(Budget("Diario/2026-12-30",5000)),saved)
        assertNull(budgetFor(saved,"Diario",day.plusDays(1)))
        assertNull(budgetFor(saved,"Semanal",day))
    }
}
