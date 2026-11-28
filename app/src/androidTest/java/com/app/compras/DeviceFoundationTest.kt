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

    @Test fun keyboardRotationAndRecreationKeepProfile() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            compose.onNodeWithText("Personalizar mi perfil").performClick()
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
