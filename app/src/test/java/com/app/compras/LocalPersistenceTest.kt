package com.app.compras

import android.app.Application
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.app.compras.data.local.*
import com.app.compras.data.repository.*
import com.app.compras.domain.model.FontChoice
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class LocalPersistenceTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()

    @Test fun profileSurvivesReopeningAndOnlyOneProfileIsStored() = runBlocking {
        val name = "test-${UUID.randomUUID()}.db"
        var database = Room.databaseBuilder(context, ComprasDatabase::class.java, name).build()
        try {
            val repository = LocalProfileRepository(database.profileDao())
            assertEquals("", repository.profile.first().displayName)
            repository.updateName("  Ana  ")
            repository.updateName("María")
            database.close()
            database = Room.databaseBuilder(context, ComprasDatabase::class.java, name).build()
            assertEquals("María", LocalProfileRepository(database.profileDao()).profile.first().displayName)
            database.openHelper.readableDatabase.query("SELECT COUNT(*) FROM user_profiles").use {
                assertTrue(it.moveToFirst()); assertEquals(1, it.getInt(0))
            }
        } finally { database.close(); context.deleteDatabase(name) }
    }

    @Test fun receiptAndBudgetSurviveReopening() = runBlocking {
        val name = "shopping-" + UUID.randomUUID() + ".db"
        fun open() = Room.databaseBuilder(context, ComprasDatabase::class.java, name).build()
        var db = open()
        try {
            val lines = listOf(PurchaseLine("a",0,"Arroz","0.5",999),PurchaseLine("a",1,"Leche","2",1200))
            val receipt = Purchase("a","Mercado","2026-11-28",2900)
            db.shoppingDao().save(receipt,lines)
            db.shoppingDao().budget(Budget("Mensual",10000))
            db.shoppingDao().putMovement(Movement("income","2026-11-30",true,5000,"Pago"))
            db.shoppingDao().putMovement(Movement("bus","2026-12-01",false,300,"Bus"))
            db.shoppingDao().putMovement(Movement("bus","2026-12-01",false,400,"Bus"))
            db.close()
            db = open()
            val saved = db.shoppingDao().receipts().first().single()
            val movements = db.shoppingDao().movements().first()
            val anchor = java.time.LocalDate.parse("2026-11-30")
            fun totals(period: String): Pair<Long, Long> {
                val (start,end) = com.app.compras.domain.shopping.periodDates(anchor,period)
                val days = com.app.compras.domain.shopping.dailyTotals(start,end,listOf(saved),movements)
                return days.sumOf { it.income } to days.sumOf { it.spent }
            }
            assertEquals(5000L to 3300L, totals("Anual"))
            val mixed = listOf(saved.copy(lines = saved.lines.map { it.copy(category = "Alimentos") }),
                Receipt(receipt.copy(id = "manual",branch = "Centro",cents = 200),emptyList()))
            val categories = com.app.compras.domain.shopping.spendingGroups(mixed,movements,true)
            assertEquals(mapOf("Alimentos" to 2900L,"Sin clasificar" to 600L),categories)
            val stores = com.app.compras.domain.shopping.spendingGroups(mixed,movements,false)
            assertEquals(mapOf("Mercado" to 2900L,"Mercado · Centro" to 200L,"Sin establecimiento" to 400L),stores)
            assertEquals(5000L to 400L, totals("Semanal"))
            assertEquals(5000L to 2900L, totals("Mensual"))
            assertEquals(5000L to 0L, totals("Diario"))
            assertEquals(receipt,saved.purchase)
            assertEquals(lines,saved.lines.sortedBy { it.position })
            assertEquals(7100L,db.shoppingDao().budgets().first().single().cents - saved.purchase.cents)
        } finally { db.close(); context.deleteDatabase(name) }
    }

    @Test fun purchaseAndListMarksAreSavedTogetherOrNotAtAll() = runBlocking {
        val database = Room.inMemoryDatabaseBuilder(context, ComprasDatabase::class.java).build()
        try {
            val dao = database.shoppingDao()
            dao.createList(ShoppingList("l","Casa"))
            dao.addEntries(listOf(ListEntry("1","l","Arroz","1"),ListEntry("2","l","Pan","1")))
            val purchase = Purchase("a","Mercado","2026-12-30",1000)
            try { dao.saveAndMark(purchase,listOf(PurchaseLine("a",0,"Arroz","1",999)),listOf("1")); fail("Expected validation") }
            catch (_: IllegalArgumentException) { }
            assertTrue(dao.receipts().first().isEmpty())
            assertTrue(dao.allEntries().first().none { it.bought })
            dao.saveAndMark(purchase,listOf(PurchaseLine("a",0,"Arroz","1",1000)),listOf("1"))
            assertEquals(1,dao.receipts().first().size)
            assertEquals(listOf("1"),dao.allEntries().first().filter { it.bought }.map { it.id })
        } finally { database.close() }
    }

    @Test fun invalidNameDoesNotOverwriteExistingProfile() = runBlocking {
        val database = Room.inMemoryDatabaseBuilder(context, ComprasDatabase::class.java).build()
        try {
            val repository = LocalProfileRepository(database.profileDao())
            repository.updateName("Ana")
            try { repository.updateName("x".repeat(81)); fail("Expected validation") }
            catch (_: IllegalArgumentException) { }
            assertEquals("Ana", repository.profile.first().displayName)
        } finally { database.close() }
    }

    @Test fun tutorialAndTypographySurviveNewDataStoreInstance() = runBlocking {
        val file = File(context.filesDir, "${UUID.randomUUID()}.preferences_pb")
        val firstScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val secondScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            val first = LocalSettingsRepository(PreferenceDataStoreFactory.create(scope = firstScope) { file })
            assertFalse(first.settings.first().tutorialCompleted)
            first.completeTutorial()
            first.setTypography(1.5f, FontChoice.SERIF)
            firstScope.coroutineContext.job.cancelAndJoin()
            val reopened = LocalSettingsRepository(PreferenceDataStoreFactory.create(scope = secondScope) { file })
            val actual = reopened.settings.first()
            assertTrue(actual.tutorialCompleted)
            assertEquals(1.5f, actual.fontScale)
            assertEquals(FontChoice.SERIF, actual.fontChoice)
            try { reopened.setTypography(Float.NaN, FontChoice.SANS); fail("Expected validation") }
            catch (_: IllegalArgumentException) { }
            assertEquals(actual, reopened.settings.first())
        } finally {
            firstScope.coroutineContext.job.cancelAndJoin()
            secondScope.coroutineContext.job.cancelAndJoin()
            file.delete()
        }
    }
}



