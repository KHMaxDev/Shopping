package com.app.compras

import android.app.Application
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.app.compras.data.local.ComprasDatabase
import com.app.compras.data.local.ListEntry
import com.app.compras.data.local.ShoppingList
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** Builds each published version from its exported schema, fills it and opens it with the current code. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class MigrationTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val schemas = File("schemas/com.app.compras.data.local.ComprasDatabase")

    @Test fun profileFromVersion1Survives() = upgradeFrom(1)
    @Test fun purchasesAndBudgetFromVersion2Survive() = upgradeFrom(2)
    @Test fun movementsFromVersion3Survive() = upgradeFrom(3)
    @Test fun classificationFromVersion4Survives() = upgradeFrom(4)
    @Test fun ticketHashFromVersion5Survives() = upgradeFrom(5)

    @Test fun everyPublishedVersionHasASchemaAndAMigrationTest() {
        val versions = schemas.listFiles().orEmpty().map { it.nameWithoutExtension.toInt() }.sorted()
        assertEquals((1..6).toList(),versions)
    }

    private fun upgradeFrom(version: Int) = runBlocking {
        val name = "migration-$version.db"
        context.deleteDatabase(name)
        createOldDatabase(name,version)
        val db = Room.databaseBuilder(context,ComprasDatabase::class.java,name).build()
        try {
            assertEquals("Ana",db.profileDao().observeProfile().first()?.displayName)
            val dao = db.shoppingDao()
            if (version >= 2) {
                val receipt = dao.receipts().first().single()
                assertEquals("Mercado",receipt.purchase.store)
                assertEquals(2500L,receipt.purchase.cents)
                assertEquals("Arroz",receipt.lines.single().product)
                assertEquals(if (version >= 4) "Centro" else "",receipt.purchase.branch)
                assertEquals(if (version >= 4) "Mercado" else "Sin clasificar",receipt.purchase.storeType)
                assertEquals(if (version >= 4) "Alimentos" else "Sin clasificar",receipt.lines.single().category)
                assertEquals(if (version >= 5) "huella" else null,receipt.purchase.ticketHash)
                assertEquals(150000L,dao.budgets().first().single().cents)
            }
            if (version >= 3) assertEquals(700L,dao.movements().first().single().cents)
            dao.createList(ShoppingList("l","Casa"))
            dao.addEntries(listOf(ListEntry("e","l","Pan","2")))
            assertEquals("Pan",dao.listEntries("l").first().single().product)
        } finally { db.close(); context.deleteDatabase(name) }
    }

    private fun createOldDatabase(name: String, version: Int) {
        val schema = JSONObject(File(schemas,"$version.json").readText()).getJSONObject("database")
        val db: SQLiteDatabase = context.openOrCreateDatabase(name,Context.MODE_PRIVATE,null)
        val entities = schema.getJSONArray("entities")
        for (i in 0 until entities.length()) {
            val entity = entities.getJSONObject(i)
            val table = entity.getString("tableName")
            db.execSQL(entity.getString("createSql").replace("\${TABLE_NAME}",table))
            val indices = entity.optJSONArray("indices") ?: continue
            for (j in 0 until indices.length())
                db.execSQL(indices.getJSONObject(j).getString("createSql").replace("\${TABLE_NAME}",table))
        }
        val setup = schema.getJSONArray("setupQueries")
        for (i in 0 until setup.length()) db.execSQL(setup.getString(i))
        db.execSQL("INSERT INTO user_profiles (id, displayName) VALUES (1, 'Ana')")
        if (version >= 2) {
            db.execSQL("INSERT INTO Purchase (id, store, date, cents) VALUES ('p', 'Mercado', '2026-11-28', 2500)")
            db.execSQL("INSERT INTO PurchaseLine (purchaseId, position, product, quantity, unitCents) VALUES ('p', 0, 'Arroz', '1', 2500)")
            db.execSQL("INSERT INTO Budget (period, cents) VALUES ('Mensual', 150000)")
        }
        if (version >= 3) db.execSQL("INSERT INTO Movement (id, date, income, cents, note) VALUES ('m', '2026-11-28', 0, 700, 'Bus')")
        if (version >= 4) {
            db.execSQL("UPDATE Purchase SET branch = 'Centro', storeType = 'Mercado'")
            db.execSQL("UPDATE PurchaseLine SET category = 'Alimentos'")
        }
        if (version >= 5) db.execSQL("UPDATE Purchase SET ticketHash = 'huella'")
        db.version = version
        db.close()
    }
}
