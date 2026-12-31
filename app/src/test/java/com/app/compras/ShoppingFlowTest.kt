package com.app.compras

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.app.compras.core.designsystem.ComprasTheme
import com.app.compras.data.local.*
import com.app.compras.data.repository.LocalShoppingRepository
import com.app.compras.domain.model.*
import com.app.compras.domain.shopping.*
import com.app.compras.feature.purchases.PurchaseForm
import com.app.compras.feature.settings.*
import com.app.compras.navigation.ComprasApp
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "w360dp-h800dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ShoppingFlowTest {
    @get:Rule val compose = createComposeRule()
    private lateinit var captureView: View
    private val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), ComprasDatabase::class.java).build()
    private val dao = db.shoppingDao()
    private val models = TestModels(LocalShoppingRepository(dao))
    private val today = today()

    @After fun close() = db.close()

    private fun saved() = runBlocking { dao.receipts().first() }
    private fun entries() = runBlocking { dao.allEntries().first() }

    private fun list(vararg products: String) = runBlocking {
        dao.createList(ShoppingList("l", "Despensa"))
        dao.addEntries(products.mapIndexed { i, name -> ListEntry("$i", "l", name, if (i == 0) "2" else "1") })
    }

    private fun earlier(store: String, daysAgo: Long, product: String, cents: Long) = runBlocking {
        dao.save(Purchase(store, store, today.minusDays(daysAgo).toString(), cents), listOf(PurchaseLine(store, 0, product, "1", cents)))
    }

    private fun openApp(systemScale: Float = 1f, scale: Float = 1f) = compose.setContent {
        captureView = LocalView.current
        CompositionLocalProvider(LocalDensity provides Density(1f, systemScale)) {
            val settings = UserSettings(true, scale)
            ComprasTheme(settings) {
                ComprasApp(models.purchases, models.expenses, models.lists, AppState.Ready(settings, UserProfile()), SaveStatus.IDLE, {}, {}, {}, { _, _ -> }, {})
            }
        }
    }

    private fun review(ticket: String) = compose.setContent {
        captureView = LocalView.current
        ComprasTheme { PurchaseForm(models.purchases, models.lists, scan = parseTicket(ticket, "sample-hash"), back = {}, done = {}) }
    }

    private fun waitFor(text: String) = compose.waitUntil(10_000) {
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        compose.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()
    }

    private fun waitSaved() = compose.waitUntil(10_000) {
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        saved().any { it.purchase.id !in setOf("Mercado Centro") }
    }

    private fun tap(text: String) = compose.onNodeWithText(text).performScrollTo().performClick()

    @Test fun listBecomesAnExplainedPurchase() {
        list("Arroz 1 kg", "Leche 1 L", "Pan")
        earlier("Mercado Centro", 5, "arroz 1kg", 2400)
        runBlocking { dao.budget(Budget("Mensual/" + today.withDayOfMonth(1), 300000)) }
        openApp()
        waitFor("Faltan 3 productos")
        capture("flujo-1-inicio")
        tap("Ver mi lista")
        waitFor("2 × Arroz 1 kg")
        tap("2 × Arroz 1 kg")
        compose.waitUntil(10_000) { entries().first().bought }
        assertEquals(1, saved().size)
        capture("flujo-2-lista")
        tap("Ya compré, anotar precios")
        capture("flujo-3-anotar")
        tap("Escribir a mano")
        waitFor("Precios de «Despensa»")
        compose.onNodeWithText("Guardar compra").performClick()
        compose.onNodeWithText("Escribe el nombre de la tienda.").performScrollTo().assertIsDisplayed()
        assertEquals(1, saved().size)
        compose.onNodeWithText("¿Dónde compraste?").performScrollTo().performTextInput("Súper Sol")
        compose.onNodeWithContentDescription("Precio de cada Arroz 1 kg").performScrollTo().performTextInput("30")
        compose.onNodeWithContentDescription("Precio de cada Leche 1 L").performScrollTo().performTextInput("28.50")
        capture("flujo-4-a-mano")
        compose.onNodeWithText("Total: ${money(8850)}").assertIsDisplayed()
        compose.onNodeWithText("Guardar compra").performClick()
        waitFor("Compra guardada")
        capture("flujo-5-resumen")
        compose.onNodeWithText("En Mercado Centro costó ${money(2400)} el", substring = true).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Pudiste pagar ${money(1200)} menos").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Te quedan para gastar este mes").performScrollTo().assertIsDisplayed()
        capture("flujo-6-resumen-abajo")
        assertEquals(listOf(true, true, false), entries().map { it.bought })
        assertEquals(8850L, saved().first { it.purchase.store == "Súper Sol" }.purchase.cents)
        compose.onNodeWithText("Listo").performClick()
        waitFor("Falta 1 producto")
        compose.onNodeWithText("Gastos", useUnmergedTree = true).performClick()
        waitFor("Añadir ingreso")
        capture("flujo-7-gastos")
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Súper Sol"))
        compose.onNodeWithText("Súper Sol").performClick()
        waitFor("Tu compra")
        tap("Eliminar compra")
        compose.onNodeWithText("Eliminar").performClick()
        compose.waitUntil(10_000) { org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle(); saved().size == 1 }
        assertEquals(listOf(true, true, false), entries().map { it.bought })
    }

    @Test fun ticketThatDoesNotAddUpIsNotSavedUntilTheUserDecides() {
        review("Mercado\n2026-01-02\nArroz 12.50\nTOTAL 15.50")
        compose.onNodeWithText("Guardar compra").performClick()
        compose.onNodeWithText("Faltan ${money(300)} para llegar al total").performScrollTo().assertIsDisplayed()
        capture("ticket-no-cuadra")
        assertTrue(saved().isEmpty())
        tap("Añadir «Otros productos» por ${money(300)}")
        compose.onNodeWithText("Guardar compra").performClick()
        waitSaved()
        val receipt = saved().single()
        assertEquals("sample-hash", receipt.purchase.ticketHash)
        assertEquals(1550L, receipt.purchase.cents)
        assertEquals(listOf("Arroz", otherProducts), receipt.lines.sortedBy { it.position }.map { it.product })
    }

    @Test fun ticketThatExceedsTheTotalCanBeSavedWithoutProducts() {
        review("Mercado\n2026-01-02\nArroz 20.00\nTOTAL 15.50")
        compose.onNodeWithText("Los productos suman ${money(450)} de más").performScrollTo().assertIsDisplayed()
        compose.onAllNodesWithText("Añadir «Otros productos»", substring = true).assertCountEquals(0)
        tap("Guardar solo el total")
        compose.onNodeWithText("Guardar compra").performClick()
        waitSaved()
        assertEquals(1550L, saved().single().purchase.cents)
        assertTrue(saved().single().lines.isEmpty())
    }

    @Test fun onlyAnAcceptedTicketProductTakesTheListNameAndMarksIt() {
        list("Leche 1 L", "Arroz 1 kg")
        review("Mercado\n2026-01-02\nLECH LALA 1L 28.00\nARZ MORELOS 1KG 30.00\nTOTAL 58.00")
        waitFor("¿Es «Leche 1 L» de tu lista?")
        compose.onNodeWithText("¿Es «Leche 1 L» de tu lista?").performScrollTo()
        capture("ticket-lista")
        compose.onAllNodesWithText("Sí")[0].performScrollTo().performClick()
        compose.onAllNodesWithText("No")[0].performScrollTo().performClick()
        compose.onNodeWithText("Guardar compra").performClick()
        waitSaved()
        assertEquals(listOf("Leche 1 L", "ARZ MORELOS 1KG"), saved().single().lines.sortedBy { it.position }.map { it.product })
        assertEquals(listOf(true, false), entries().map { it.bought })
    }

    @Test fun ticketWithoutDateAsksForTheDay() {
        review("Mercado\nArroz 12.50\nTOTAL 12.50")
        compose.onNodeWithText("Guardar compra").performClick()
        compose.onNodeWithText("Elige qué día compraste.").performScrollTo().assertIsDisplayed()
        assertTrue(saved().isEmpty())
        tap("Ayer")
        compose.onNodeWithText("Guardar compra").performClick()
        waitSaved()
        assertEquals(today.minusDays(1).toString(), saved().single().purchase.date)
    }

    @Test fun unsavedPurchaseIsOnlyLostAfterConfirming() {
        openApp()
        tap("Anotar mi compra")
        tap("Escribir a mano")
        compose.onNodeWithText("¿Dónde compraste?").performTextInput("Mercado")
        compose.onNodeWithText("Guardar compra").performClick()
        compose.onNodeWithText("Pon el precio de al menos un producto", substring = true).performScrollTo().assertIsDisplayed()
        tap("Volver")
        compose.onNodeWithText("Seguir editando").performClick()
        compose.onNodeWithText("Mercado").performScrollTo().assertIsDisplayed()
        tap("Volver")
        compose.onNodeWithText("Descartar").performClick()
        compose.onNodeWithText("¿Cómo quieres hacerlo?").assertIsDisplayed()
        assertTrue(saved().isEmpty())
    }

    @Test fun incomeAndPeriodsStillWorkInExpenses() {
        openApp()
        compose.onNodeWithText("Gastos", useUnmergedTree = true).performClick()
        val page = compose.onNode(hasScrollToNodeAction())
        page.performScrollToNode(hasText("Añadir ingreso"))
        compose.onNodeWithText("Añadir ingreso").performClick()
        compose.onNodeWithText("Importe (MXN)").performTextInput("50")
        compose.onNodeWithText("Guardar").performClick()
        waitFor("Recibiste ${money(5000)}")
        page.performScrollToIndex(0)
        compose.onNodeWithText("Periodo · Día", substring = true).performClick()
        compose.onNodeWithText("Semana").performClick()
        page.performScrollToNode(hasText("Resumen por día"))
        compose.onNodeWithText("Resumen por día").assertIsDisplayed()
    }

    @Test fun veryLargeTextKeepsTheWholeFlowUsable() {
        list("Arroz 1 kg", "Leche 1 L")
        openApp(systemScale = 1.6f, scale = 1.5f)
        waitFor("Faltan 2 productos")
        tap("Ver mi lista")
        waitFor("2 × Arroz 1 kg")
        capture("grande-lista")
        tap("Ya compré, anotar precios")
        tap("Escribir a mano")
        waitFor("Precios de")
        capture("grande-a-mano")
        compose.onNodeWithText("¿Dónde compraste?").performScrollTo().performTextInput("Mercado")
        compose.onNodeWithContentDescription("Precio de cada Arroz 1 kg").performScrollTo().performTextInput("30")
        compose.onNodeWithText("Guardar compra").assertIsDisplayed().performClick()
        waitFor("Compra guardada")
        capture("grande-resumen")
    }

    // Robolectric has no real window for PixelCopy, so the actual view is drawn on a bitmap.
    private fun capture(name: String) {
        val output = File("build/reports/screenshots/$name.png")
        requireNotNull(output.parentFile).mkdirs()
        val bitmap = compose.runOnIdle {
            Bitmap.createBitmap(captureView.width, captureView.height, Bitmap.Config.ARGB_8888).also { captureView.draw(Canvas(it)) }
        }
        output.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
    }
}
