package com.app.compras.core.designsystem

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import com.app.compras.domain.model.*

private val Colors = lightColorScheme(
    primary = Color(0xFF205642), onPrimary = Color.White,
    primaryContainer = Color(0xFFE0EADD), onPrimaryContainer = Color(0xFF183E2E),
    secondary = Color(0xFF4C6258), onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0EADD), onSecondaryContainer = Color(0xFF183E2E),
    background = Color(0xFFF5F7F3), onBackground = Color(0xFF182D25),
    surface = Color(0xFFF5F7F3), onSurface = Color(0xFF182D25),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color.White,
    surfaceContainer = Color.White, surfaceContainerHigh = Color.White, surfaceContainerHighest = Color(0xFFE8EEE8),
    surfaceVariant = Color(0xFFE8EEE8), onSurfaceVariant = Color(0xFF4C6258),
    error = Color(0xFFA52A27), outline = Color(0xFF71877A), outlineVariant = Color(0xFFC9D5CB),
)

@Composable
fun ComprasTheme(settings: UserSettings = UserSettings(), content: @Composable () -> Unit) {
    val family = when (settings.fontChoice) {
        FontChoice.SYSTEM -> FontFamily.Default
        FontChoice.SANS -> FontFamily.SansSerif
        FontChoice.SERIF -> FontFamily.Serif
    }
    val base = Typography()
    fun TextStyle.sized(size: Int, line: Int, weight: FontWeight? = null) =
        copy(fontFamily = family, fontSize = size.sp, lineHeight = line.sp, letterSpacing = 0.sp, fontWeight = weight ?: fontWeight)
    fun TextStyle.font() = copy(fontFamily = family)
    // Reading sizes for older adults: 18 sp for content and never less than 16 sp, except the section bar.
    val typography = Typography(
        displayLarge = base.displayLarge.font(), displayMedium = base.displayMedium.font(), displaySmall = base.displaySmall.sized(32, 40, FontWeight.SemiBold),
        headlineLarge = base.headlineLarge.font(), headlineMedium = base.headlineMedium.sized(28, 36, FontWeight.SemiBold), headlineSmall = base.headlineSmall.font(),
        titleLarge = base.titleLarge.sized(22, 30, FontWeight.SemiBold), titleMedium = base.titleMedium.sized(18, 26, FontWeight.SemiBold), titleSmall = base.titleSmall.sized(16, 24, FontWeight.SemiBold),
        bodyLarge = base.bodyLarge.sized(18, 27), bodyMedium = base.bodyMedium.sized(16, 24), bodySmall = base.bodySmall.sized(16, 24),
        labelLarge = base.labelLarge.sized(18, 24, FontWeight.SemiBold), labelMedium = base.labelMedium.sized(13, 18), labelSmall = base.labelSmall.sized(13, 18),
    )
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale * settings.fontScale)) {
        MaterialTheme(colorScheme = Colors, typography = typography) {
            ProvideTextStyle(typography.bodyLarge, content)
        }
    }
}
