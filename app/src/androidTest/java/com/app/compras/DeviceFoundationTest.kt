package com.app.compras

import android.content.pm.ActivityInfo
import android.content.res.Configuration
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.junit4.accessibility.enableAccessibilityChecks
import androidx.compose.ui.test.junit4.accessibility.disableAccessibilityChecks
import androidx.room.Room
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import com.app.compras.data.local.ComprasDatabase
import com.app.compras.data.repository.LocalProfileRepository
import com.app.compras.domain.model.FontChoice
import com.app.compras.domain.repository.ProfileRepository
import com.app.compras.domain.repository.SettingsRepository
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import javax.inject.Inject

/** Runs only on the dedicated validation emulator. Uses real Room and DataStore. */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class DeviceFoundationTest {
    @get:Rule(order = 0) val hilt = HiltAndroidRule(this)
    @get:Rule(order = 1) val compose = createEmptyComposeRule()
    @Inject lateinit var profiles: ProfileRepository
    @Inject lateinit var settings: SettingsRepository

    @Before fun prepare() = runBlocking {
        hilt.inject()
        profiles.updateName("")
        settings.completeTutorial()
        settings.setTypography(1f, FontChoice.SYSTEM)
    }

    @Test fun scanSurvivesBackgroundAndCameraConfirmation() {
        val instrumentation = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation()
        val monitor = object : android.app.Instrumentation.ActivityMonitor() {
            override fun onStartActivity(intent: android.content.Intent): android.app.Instrumentation.ActivityResult? {
                if (intent.action != android.provider.MediaStore.ACTION_IMAGE_CAPTURE) return null
                @Suppress("DEPRECATION")
                val uri = requireNotNull(intent.getParcelableExtra<android.net.Uri>(android.provider.MediaStore.EXTRA_OUTPUT))
                val bitmap = android.graphics.Bitmap.createBitmap(960,600,android.graphics.Bitmap.Config.ARGB_8888)
                val canvas = android.graphics.Canvas(bitmap)
                canvas.drawColor(android.graphics.Color.WHITE)
                val paint = android.graphics.Paint(1).apply { textSize = 46f }
                listOf("Mercado Centro","28/11/2026","Arroz 25.00","TOTAL 25.00").forEachIndexed { i,line ->
                    canvas.drawText(line,40f,80f + i * 90f,paint)
                }
                requireNotNull(instrumentation.targetContext.contentResolver.openOutputStream(uri)).use {
                    check(bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG,95,it))
                }
                bitmap.recycle()
                return android.app.Instrumentation.ActivityResult(android.app.Activity.RESULT_OK,null)
            }
        }
        instrumentation.addMonitor(monitor)
        try {
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                compose.onNodeWithText("Anotar mi compra").performScrollTo().performClick()
                compose.onNodeWithText("Escanear ticket").performClick()
                scenario.moveToState(androidx.lifecycle.Lifecycle.State.CREATED)
                android.os.SystemClock.sleep(5500)
                scenario.moveToState(androidx.lifecycle.Lifecycle.State.RESUMED)
                scenario.recreate()
                compose.onNodeWithText("Tomar foto").performClick()
                compose.waitUntil(60_000) { compose.onAllNodesWithText("Revisar ticket").fetchSemanticsNodes().isNotEmpty() }
                compose.onNodeWithText("Revisar ticket").assertIsDisplayed()
            }
        } finally { instrumentation.removeMonitor(monitor) }
    }

    @Test fun importListPhotoReviewAndReopen() {
        val instrumentation = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val photo = java.io.File.createTempFile("list-", ".png", context.cacheDir)
        val bitmap = android.graphics.Bitmap.createBitmap(900,380,android.graphics.Bitmap.Config.ARGB_8888)
        android.graphics.Canvas(bitmap).apply {
            drawColor(android.graphics.Color.WHITE)
            val ink = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { textSize = 56f }
            drawText("2 Arroz",50f,100f,ink)
            drawText("1 Leche",50f,220f,ink)
        }
        photo.outputStream().use { check(bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)) }
        bitmap.recycle()
        val monitor = object : android.app.Instrumentation.ActivityMonitor() {
            override fun onStartActivity(intent: android.content.Intent): android.app.Instrumentation.ActivityResult? {
                if (intent.action != android.content.Intent.ACTION_GET_CONTENT) return null
                val result = android.content.Intent().setData(android.net.Uri.fromFile(photo))
                return android.app.Instrumentation.ActivityResult(android.app.Activity.RESULT_OK,result)
            }
        }
        val listName = "Prueba de lista " + System.nanoTime()
        instrumentation.addMonitor(monitor)
        try {
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                compose.onNodeWithText("Listas",useUnmergedTree = true).performClick()
                compose.onNodeWithText("Nombre de la lista").performTextInput(listName)
                compose.onNodeWithText("Crear lista").performScrollTo().performClick()
                compose.onNodeWithText("Otras formas de añadir").performScrollTo().performClick()
                compose.onNodeWithText("Importar foto de lista").performScrollTo().performClick()
                val field = compose.onNode(hasSetTextAction())
                compose.waitUntil(60_000) {
                    field.fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.EditableText].text
                        .let { it.contains("2 Arroz") && it.contains("1 Leche") }
                }
                field.performTextReplacement("3 Arroz\n1 Leche")
                compose.onNodeWithText("Agregar artículos").performScrollTo().performClick()
                val arroz = compose.onNodeWithText("3 × Arroz")
                arroz.performScrollTo().performClick()
                compose.onNodeWithText("Ver todas las listas").performScrollTo().performClick()
                compose.onNodeWithText(listName).performScrollTo().performClick()
                arroz.performScrollTo().assertIsOn()
                scenario.recreate()
                compose.waitUntil(10_000) { compose.onAllNodesWithText("3 × Arroz").fetchSemanticsNodes().isNotEmpty() }
                arroz.performScrollTo().assertIsOn()
                compose.onNodeWithText("1 × Leche").assertExists()
            }
        } finally {
            instrumentation.removeMonitor(monitor)
            photo.delete()
        }
    }

    @Test fun keyboardRotationAndRecreationKeepProfile() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            compose.onNodeWithText("Perfil", useUnmergedTree = true).performClick()
            val input = compose.onNodeWithText("¿Cómo te llamas? (opcional)")
            input.performClick().performTextInput("Prueba dispositivo")
            compose.waitUntil(10_000) {
                var visible = false
                scenario.onActivity {
                    visible = ViewCompat.getRootWindowInsets(it.window.decorView)
                        ?.isVisible(WindowInsetsCompat.Type.ime()) == true
                }
                visible
            }
            compose.onNodeWithText("Guardar nombre").performScrollTo().assertIsDisplayed()
            scenario.onActivity { it.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE }
            compose.waitUntil(10_000) {
                ApplicationProvider.getApplicationContext<android.content.Context>().resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
            }
            compose.onNodeWithText("Prueba dispositivo").assertExists()
            compose.onNodeWithText("Guardar nombre").performScrollTo().performClick()
            compose.waitUntil(10_000) { runBlocking { profiles.profile.first().displayName == "Prueba dispositivo" } }
            scenario.recreate()
            compose.onNodeWithText("Prueba dispositivo").assertExists()
            scenario.onActivity { it.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT }
        }
        assertEquals("Prueba dispositivo", runBlocking { profiles.profile.first().displayName })
    }

    @Test fun typographyAndTutorialWorkWithRealRepositories() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            compose.onNodeWithText("Perfil", useUnmergedTree = true).performClick()
            compose.onNodeWithText("Muy grande").performScrollTo().performClick()
            compose.waitUntil(10_000) { runBlocking { settings.settings.first().fontScale == 1.5f } }
            compose.onNodeWithText("Serif", substring = false).performScrollTo().performClick()
            compose.waitUntil(10_000) { runBlocking { settings.settings.first().fontChoice == FontChoice.SERIF } }
            scenario.recreate()
            compose.onNodeWithText("Repetir tutorial").performScrollTo().performClick()
            compose.onNodeWithText("Paso 1 de 3").assertIsDisplayed()
            compose.onNodeWithText("Continuar").performScrollTo().performClick()
            compose.onNodeWithText("Paso 2 de 3").assertIsDisplayed()
            compose.onNodeWithText("Volver al perfil").performScrollTo().performClick()
            compose.onNodeWithText("Guardar nombre").performScrollTo().assertIsDisplayed()
        }
        assertTrue(runBlocking { settings.settings.first().tutorialCompleted })
    }

    @Test fun roomUsesDeviceSqliteWithoutDuplicateProfiles() = runBlocking {
        val database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), ComprasDatabase::class.java).build()
        try {
            val repository = LocalProfileRepository(database.profileDao())
            repository.updateName("Primero")
            repository.updateName("Segundo")
            assertEquals("Segundo", repository.profile.first().displayName)
            database.openHelper.readableDatabase.query("SELECT COUNT(*) FROM user_profiles").use {
                assertTrue(it.moveToFirst())
                assertEquals(1, it.getInt(0))
            }
        } finally { database.close() }
    }

    @Test
    @SdkSuppress(minSdkVersion = 34)
    fun accessibilityChecksCoverHomeProfileAndTutorial() {
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.enableAccessibilityChecks()
            try {
                compose.onRoot().tryPerformAccessibilityChecks()
                compose.onNodeWithText("Perfil", useUnmergedTree = true).performClick()
                compose.onNodeWithText("Guardar nombre").performScrollTo().assertIsDisplayed()
                compose.onNodeWithText("Repetir tutorial").performScrollTo().performClick()
                compose.onRoot().tryPerformAccessibilityChecks()
            } finally { compose.disableAccessibilityChecks() }
        }
    }
}


