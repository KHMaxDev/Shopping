package com.app.compras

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

    @Test fun skipTutorialNavigateAndReplayWithoutResettingSettings() {
        compose.setContent {
            captureView = LocalView.current
            var settings by remember { mutableStateOf(UserSettings()) }
            ComprasTheme(settings) {
                ComprasApp(AppState.Ready(settings, UserProfile()), SaveStatus.IDLE, {},
                    { settings = settings.copy(tutorialCompleted = true) }, {}, { _, _ -> }, {})
            }
        }
        compose.onNodeWithText("Omitir tutorial").performScrollTo().performClick()
        compose.onNodeWithText("Un lugar para tus compras").assertIsDisplayed()
        capture("inicio")
        compose.onNodeWithText("Precios", useUnmergedTree = true).performClick()
        compose.onNodeWithText("Cada precio tendrá una historia").assertIsDisplayed()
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
                ComprasApp(AppState.Ready(UserSettings(true), UserProfile()), SaveStatus.IDLE, {}, {}, {}, { _, _ -> }, {})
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
                ComprasApp(AppState.Ready(UserSettings(true), UserProfile()), SaveStatus.IDLE, {}, {}, {}, { _, _ -> }, {})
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
                    ComprasApp(AppState.Ready(UserSettings(true, 1.5f), UserProfile()), SaveStatus.IDLE, {}, {}, {}, { _, _ -> }, {})
                }
            }
        }
        compose.onNodeWithText("Cambiar sección").performClick()
        compose.onNodeWithText("Perfil").performClick()
        compose.onNodeWithText("Guardar nombre").performScrollTo().assertIsDisplayed()
        capture("perfil-texto-grande")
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
