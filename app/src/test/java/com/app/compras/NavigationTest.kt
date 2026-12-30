package com.app.compras

import kotlinx.coroutines.flow.first
import android.app.Application
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import com.app.compras.core.designsystem.ComprasTheme
import com.app.compras.domain.model.*
import com.app.compras.feature.expenses.*
import com.app.compras.feature.settings.*
import com.app.compras.navigation.ComprasApp
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "w360dp-h800dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class NavigationTest {
    @get:Rule val compose = createComposeRule()
    private lateinit var captureView: View
    private val db by lazy { androidx.room.Room.inMemoryDatabaseBuilder(
        androidx.test.core.app.ApplicationProvider.getApplicationContext(),
        com.app.compras.data.local.ComprasDatabase::class.java).build() }
    private val models by lazy { TestModels(com.app.compras.data.repository.LocalShoppingRepository(db.shoppingDao())) }

    @Test fun dictationReturnsEditableRowsAndIgnoresCancellation() {
        org.robolectric.shadows.ShadowSpeechRecognizer.setIsOnDeviceRecognitionAvailable(false)
        var cancel = false
        val owner = object : androidx.activity.result.ActivityResultRegistryOwner {
            override val activityResultRegistry = object : androidx.activity.result.ActivityResultRegistry() {
                override fun <I, O> onLaunch(requestCode: Int, contract: androidx.activity.result.contract.ActivityResultContract<I,O>,
                    input: I, options: androidx.core.app.ActivityOptionsCompat?) {
                    val intent = input as android.content.Intent
                    org.junit.Assert.assertFalse(intent.hasExtra(android.speech.RecognizerIntent.EXTRA_PREFER_OFFLINE))
                    org.junit.Assert.assertFalse(intent.hasExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE))
                    val response = android.content.Intent().putStringArrayListExtra(
                        android.speech.RecognizerIntent.EXTRA_RESULTS, arrayListOf("dos panes", "dos planes"))
                    dispatchResult(requestCode, if (cancel) android.app.Activity.RESULT_CANCELED else android.app.Activity.RESULT_OK, response)
                }
            }
        }
        val additions = mutableListOf<String>()
        compose.setContent {
            CompositionLocalProvider(androidx.activity.compose.LocalActivityResultRegistryOwner provides owner) {
                com.app.compras.feature.lists.DictateListButton({ additions.add(it) }, { error(it) })
            }
        }
        compose.onNodeWithText("Dictar artículos").performClick()
        compose.runOnIdle { org.junit.Assert.assertEquals(listOf("2 x panes"), additions); cancel = true }
        compose.onNodeWithText("Dictar artículos").performClick()
        compose.runOnIdle { org.junit.Assert.assertEquals(listOf("2 x panes"), additions) }
    }

    @Test fun localDictationReportsMissingLanguageAndReleasesMicrophone() {
        org.robolectric.shadows.ShadowSpeechRecognizer.setIsOnDeviceRecognitionAvailable(true)
        val app = androidx.test.core.app.ApplicationProvider.getApplicationContext<Application>()
        org.robolectric.Shadows.shadowOf(app).grantPermissions(android.Manifest.permission.RECORD_AUDIO)
        var message = ""
        compose.setContent {
            com.app.compras.core.speech.SpeechInputButton("Dictar pregunta","Pregunta",{ error(it) },{ message = it })
        }
        compose.onNodeWithText("Dictar pregunta").performClick()
        compose.onNodeWithText("Escuchando… Cancelar").assertIsDisplayed()
        compose.runOnIdle {
            val recognizer = org.robolectric.shadows.ShadowSpeechRecognizer.getLatestSpeechRecognizer()
            val shadow = org.robolectric.shadow.api.Shadow.extract<org.robolectric.shadows.ShadowSpeechRecognizer>(recognizer)
            shadow.triggerOnError(android.speech.SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE)
            org.junit.Assert.assertTrue(shadow.isDestroyed)
            org.junit.Assert.assertTrue(message.contains("dictado local"))
        }
        compose.onNodeWithText("Usar servicio de voz del teléfono").assertIsDisplayed()
    }

    @Test fun budgetAlertsRespectCentBoundariesAndCanBeMuted() {
        val limit = 10001L
        org.junit.Assert.assertNull(budgetLevel(limit,8000))
        org.junit.Assert.assertEquals(BudgetLevel.NEAR,budgetLevel(limit,8001))
        org.junit.Assert.assertNull(budgetLevel(0,0))
        org.junit.Assert.assertEquals(BudgetLevel.EXCEEDED,budgetLevel(0,1))
        compose.setContent {
            var enabled by remember { mutableStateOf(true) }
            androidx.compose.foundation.layout.Column {
                com.app.compras.feature.expenses.BudgetAlertControls(limit,limit,enabled,{ enabled = it }, SaveStatus.IDLE)
            }
        }
        compose.onNodeWithText("Alcanzaste el límite del presupuesto.").assertIsDisplayed()
        compose.onNodeWithText("Alertas de presupuesto").performClick()
        compose.onNodeWithText("Alcanzaste el límite del presupuesto.").assertDoesNotExist()
    }

    @Test fun expenseQuestionsUseCalendarBoundariesAndRejectUnrecognizedFilters() {
        val date = java.time.LocalDate.parse("2026-01-01")
        fun range(text: String) = com.app.compras.domain.shopping.expenseQueryRange(text,date)
        org.junit.Assert.assertEquals(date.minusDays(1) to date,range("¿Cuánto gasté ayer?"))
        org.junit.Assert.assertEquals(date.minusDays(16) to date,range("Gastos de la quincena pasada"))
        org.junit.Assert.assertEquals(date.minusYears(1) to date,range("Cuánto gasté el año pasado"))
        org.junit.Assert.assertNull(range("Cuánto gasté en arroz este mes"))
    }

    @Test fun questionShowsPurchasesPlusExpensesAndExcludesIncome() {
        val date = com.app.compras.domain.shopping.today().toString()
        val history = listOf(com.app.compras.data.local.Receipt(
            com.app.compras.data.local.Purchase("p","Mercado",date,1100),emptyList()))
        val movements = listOf(com.app.compras.data.local.Movement("g",date,false,250,""),
            com.app.compras.data.local.Movement("i",date,true,6000,""))
        compose.setContent {
            androidx.compose.foundation.layout.Column {
                com.app.compras.feature.expenses.ExpenseQuestions(history,movements)
            }
        }
        compose.onNodeWithText("Preguntar por mis gastos").performClick()
        compose.onNodeWithText("Pregunta sobre tus gastos").performTextInput("¿Cuánto gasté hoy?")
        compose.onNodeWithText("Consultar").performClick()
        compose.onNodeWithText("Gasto registrado el $date: " + com.app.compras.domain.shopping.money(1350)).assertExists()
    }

    @Test fun openAndCollapseStoreSuggestions() {
        val entry = com.app.compras.data.local.ListEntry("1","lista","Arroz 1 kg","2")
        val purchase = com.app.compras.data.local.Purchase("p","Mercado","2026-12-07",2800,"Centro")
        val receipt = com.app.compras.data.local.Receipt(purchase,listOf(
            com.app.compras.data.local.PurchaseLine("p",0,entry.product,"1",2800)))
        compose.setContent {
            ComprasTheme {
                androidx.compose.foundation.layout.Column {
                    com.app.compras.feature.lists.StoreSuggestions(listOf(entry),listOf(receipt),java.time.LocalDate.parse("2026-12-07"))
                }
            }
        }
        compose.onNodeWithText("Dónde comprar los pendientes").performClick()
        compose.onNodeWithText("Mercado · Centro").assertIsDisplayed()
        compose.onNodeWithText("Una sucursal con precio registrado").assertIsDisplayed()
        compose.onNodeWithText("Ocultar sugerencias por tienda").performClick()
        compose.onNodeWithText("Mercado · Centro").assertDoesNotExist()
    }

    @Test fun skipTutorialNavigateAndReplayWithoutResettingSettings() {
        compose.setContent {
            captureView = LocalView.current
            var settings by remember { mutableStateOf(UserSettings()) }
            ComprasTheme(settings) {
                ComprasApp(models.purchases, models.expenses, models.lists, AppState.Ready(settings, UserProfile()), SaveStatus.IDLE, {},
                    { settings = settings.copy(tutorialCompleted = true) }, {}, { _, _ -> }, {})
            }
        }
        compose.onNodeWithText("Omitir tutorial").performScrollTo().performClick()
        compose.onNodeWithText("Un lugar para tus compras").assertIsDisplayed()
        capture("inicio")
        compose.onNodeWithText("Precios", useUnmergedTree = true).performClick()
        compose.onNodeWithText("Precios de mis compras").assertIsDisplayed()
        compose.onNodeWithText("Perfil", useUnmergedTree = true).performClick()
        compose.onNodeWithText("Repetir tutorial").performScrollTo().performClick()
        compose.onNodeWithText("Paso 1 de 3").assertIsDisplayed()
        compose.onNodeWithText("Volver al perfil").performScrollTo().performClick()
        compose.onNodeWithText("Hazlo a tu manera").performScrollTo().assertIsDisplayed()
        capture("perfil")
    }

    @Test fun leavingProfileWithUnsavedNameRequiresExplicitDiscard() {
        compose.setContent {
            captureView = LocalView.current
            ComprasTheme {
                ComprasApp(models.purchases, models.expenses, models.lists, AppState.Ready(UserSettings(true), UserProfile()), SaveStatus.IDLE, {}, {}, {}, { _, _ -> }, {})
            }
        }
        compose.onNodeWithText("Perfil", useUnmergedTree = true).performClick()
        compose.onNodeWithText("¿Cómo te llamas? (opcional)").performTextInput("Ana")
        compose.onNodeWithText("Inicio", useUnmergedTree = true).performClick()
        compose.onNodeWithText("¿Descartar el nombre sin guardar?").assertIsDisplayed()
        compose.onNodeWithText("Seguir editando").performClick()
        compose.onNodeWithText("Ana").assertIsDisplayed()
        compose.onNodeWithText("Inicio", useUnmergedTree = true).performClick()
        compose.onNodeWithText("Descartar cambio").performClick()
        compose.onNodeWithText("Un lugar para tus compras").assertIsDisplayed()
    }

    @Test fun unsavedNameAndDestinationSurviveStateRestoration() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            captureView = LocalView.current
            ComprasTheme {
                ComprasApp(models.purchases, models.expenses, models.lists, AppState.Ready(UserSettings(true), UserProfile()), SaveStatus.IDLE, {}, {}, {}, { _, _ -> }, {})
            }
        }
        compose.onNodeWithText("Perfil", useUnmergedTree = true).performClick()
        compose.onNodeWithText("¿Cómo te llamas? (opcional)").performTextInput("Ana")
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithText("Ana").assertIsDisplayed()
        compose.onNodeWithText("Hazlo a tu manera").assertIsDisplayed()
    }

    @Test fun largeSystemTextKeepsNavigationAndProfileActionsReachable() {
        compose.setContent {
            captureView = LocalView.current
            CompositionLocalProvider(LocalDensity provides Density(1f, 2f)) {
                ComprasTheme(UserSettings(true, 1.5f)) {
                    ComprasApp(models.purchases, models.expenses, models.lists, AppState.Ready(UserSettings(true, 1.5f), UserProfile()), SaveStatus.IDLE, {}, {}, {}, { _, _ -> }, {})
                }
            }
        }
        compose.onNodeWithText("Cambiar sección").performClick()
        compose.onNodeWithText("Perfil").performClick()
        compose.onNodeWithText("Guardar nombre").performScrollTo().assertIsDisplayed()
        capture("perfil-texto-grande")
    }

    @Test fun recordPurchaseFromHomeAndOpenItsDetail() {
        try {
            compose.setContent {
                    ComprasTheme { ComprasApp(models.purchases, models.expenses, models.lists, AppState.Ready(UserSettings(true), UserProfile()), SaveStatus.IDLE, {}, {}, {}, { _, _ -> }, {}) }
            }
            compose.onNodeWithText("Registrar compra").performClick()
            compose.onNodeWithText("Comercio o sucursal").performTextInput("Mercado")
            compose.onNodeWithText("Producto").performScrollTo().performTextInput("Arroz")
            compose.onNodeWithText("Precio unitario (MXN)").performScrollTo().performTextInput("12.50")
            compose.onNodeWithText("Añadir producto").performScrollTo().performClick()
            compose.onNodeWithText("Guardar compra").performScrollTo().performClick()
            val list = compose.onNode(hasScrollToNodeAction())
            val saved = compose.onNodeWithText(" · Mercado · ", substring = true)
            compose.waitUntil(10000) {
                org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
                compose.onAllNodes(hasScrollToNodeAction()).fetchSemanticsNodes().isNotEmpty() &&
                    runCatching { list.performScrollToNode(hasText(" · Mercado · ", substring = true)) }.isSuccess
            }
            try {
                compose.waitUntil(10000) {
                    org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
                    compose.onAllNodesWithText(" · Mercado · ", substring = true).fetchSemanticsNodes().isNotEmpty()
                }
            } catch (e: Throwable) { throw AssertionError(compose.onRoot().printToString(), e) }
            list.performScrollToIndex(0)
            compose.onNodeWithText("Añadir ingreso").performScrollTo().performClick()
            compose.onNodeWithText("Importe (MXN)").performScrollTo().performTextInput("50")
            compose.onNodeWithText("Guardar").performScrollTo().performClick()
            compose.waitUntil(10000) {
                org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
                compose.onAllNodesWithText("Recibiste " + '$' + "50.00", substring = true).fetchSemanticsNodes().isNotEmpty()
            }
            list.performScrollToIndex(0)
            compose.onNodeWithText("Periodo · Día", substring = true).performScrollTo().performClick()
            compose.onNodeWithText("Semana").performClick()
            list.performScrollToNode(hasText("Resumen por día"))
            compose.onNodeWithText("Resumen por día").performScrollTo().assertIsDisplayed()
            list.performScrollToNode(hasText(" · Mercado · ", substring = true))
            saved.performScrollTo().performClick()
            compose.onNodeWithText("Arroz · ", substring = true).performScrollTo().assertIsDisplayed()
            compose.onNodeWithText("Inicio",useUnmergedTree = true).performClick()
            compose.onNodeWithText("Un lugar para tus compras").assertIsDisplayed()
            compose.onNodeWithText("Registrar compra").performClick()
            compose.onNodeWithText("Comercio o sucursal").performTextInput("Cambio")
            compose.onNodeWithText("Inicio").performScrollTo().performClick()
            compose.onNodeWithText("Descartar").performClick()
            compose.onNodeWithText("Un lugar para tus compras").assertIsDisplayed()
        } finally { db.close() }
    }

    @Test fun scannedTicketRequiresReconciliationAndConfirmation() {
        val scan = com.app.compras.domain.shopping.parseTicket("Mercado\n2026-01-02\nArroz 12.50\nTOTAL 15.50","sample-hash")
        val dao = db.shoppingDao()
        fun saved() = kotlinx.coroutines.runBlocking { dao.receipts().first() }
        try {
            compose.setContent {
                    ComprasTheme { com.app.compras.feature.purchases.PurchaseForm(models.purchases,scan = scan,home = {},back = {},done = {}) }
            }
            compose.onNodeWithText("Guardar compra").performScrollTo().performClick()
            compose.onNodeWithText("Comprueba el total impreso",substring = true).performScrollTo().assertIsDisplayed()
            org.junit.Assert.assertTrue(saved().isEmpty())
            compose.onNodeWithText("Total impreso (MXN)").performScrollTo().performTextReplacement("12.50")
            compose.onNodeWithText("Guardar compra").performScrollTo().performClick()
            compose.waitUntil(10000) { saved().isNotEmpty() }
            val receipt = saved().single()
            org.junit.Assert.assertEquals("sample-hash",receipt.purchase.ticketHash)
            org.junit.Assert.assertEquals(1250L,receipt.purchase.cents)
        } finally { db.close() }
    }

    @Test fun longPriceHistoryOnlyComposesVisibleRows() {
        val date = com.app.compras.domain.shopping.today().toString()
        kotlinx.coroutines.runBlocking {
            repeat(60) { p -> db.shoppingDao().save(com.app.compras.data.local.Purchase("p$p","Tienda $p",date,5000),
                List(5) { com.app.compras.data.local.PurchaseLine("p$p",it,"Producto $it 500 g","1",1000) }) }
        }
        try {
            compose.setContent { ComprasTheme { com.app.compras.feature.prices.PriceHistory(models.purchases) } }
            compose.waitUntil(10000) {
                org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
                compose.onAllNodesWithText("Comparar ", substring = true).fetchSemanticsNodes().isNotEmpty()
            }
            org.junit.Assert.assertTrue(compose.onAllNodes(isRoot().not()).fetchSemanticsNodes().size < 60)
            compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Historial de precios"))
            compose.onNodeWithText("Historial de precios").assertIsDisplayed()
        } finally { db.close() }
    }

    private fun capture(name: String) {
        val output = File("build/reports/screenshots/$name.png")
        requireNotNull(output.parentFile).mkdirs()
        // Robolectric has no real window for PixelCopy. Draw the actual Compose view
        // using its native graphics Canvas after the semantic interactions settle.
        val bitmap = compose.runOnIdle {
            Bitmap.createBitmap(captureView.width, captureView.height, Bitmap.Config.ARGB_8888).also {
                captureView.draw(Canvas(it))
            }
        }
        output.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
    }
}












