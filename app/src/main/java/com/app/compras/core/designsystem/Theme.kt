package com.app.compras.core.designsystem

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Density
import com.app.compras.domain.model.*

private val Colors = lightColorScheme(
    primary = Color(0xFF205642), onPrimary = Color.White,
    primaryContainer = Color(0xFFE0EADD), onPrimaryContainer = Color(0xFF183E2E),
    secondary = Color(0xFF4C6258), onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0EADD), onSecondaryContainer = Color(0xFF183E2E),
    background = Color(0xFFF5F7F3), onBackground = Color(0xFF182D25),
    surface = Color(0xFFF5F7F3), onSurface = Color(0xFF182D25),
    surfaceVariant = Color(0xFFE8EEE8), onSurfaceVariant = Color(0xFF4C6258),
    error = Color(0xFFA52A27), outline = Color(0xFF71877A),
)

@Composable
fun ComprasTheme(settings: UserSettings = UserSettings(), content: @Composable () -> Unit) {
    val family = when (settings.fontChoice) {
        FontChoice.SYSTEM -> FontFamily.Default
        FontChoice.SANS -> FontFamily.SansSerif
        FontChoice.SERIF -> FontFamily.Serif
    }
    val base = Typography()
    fun TextStyle.font() = copy(fontFamily = family)
    val typography = Typography(
        displayLarge = base.displayLarge.font(), displayMedium = base.displayMedium.font(), displaySmall = base.displaySmall.font(),
        headlineLarge = base.headlineLarge.font(), headlineMedium = base.headlineMedium.font(), headlineSmall = base.headlineSmall.font(),
        titleLarge = base.titleLarge.font(), titleMedium = base.titleMedium.font(), titleSmall = base.titleSmall.font(),
        bodyLarge = base.bodyLarge.font(), bodyMedium = base.bodyMedium.font(), bodySmall = base.bodySmall.font(),
        labelLarge = base.labelLarge.font(), labelMedium = base.labelMedium.font(), labelSmall = base.labelSmall.font(),
    )
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale * settings.fontScale)) {
        MaterialTheme(colorScheme = Colors, typography = typography, content = content)
    }
}
