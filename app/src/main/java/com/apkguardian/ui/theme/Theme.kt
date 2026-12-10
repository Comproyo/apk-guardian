@file:OptIn(ExperimentalTextApi::class)

package com.apkguardian.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.apkguardian.R
import com.apkguardian.core.preferences.ThemeMode

// Paleta: naranja quemado + blanco, con neutros cálidos mínimos para texto y bordes.
private val Orange700 = Color(0xFFC2410C)
private val Orange400 = Color(0xFFFB923C)

private val LightColors = lightColorScheme(
    primary = Orange700,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFEDD5),
    onPrimaryContainer = Color(0xFF7C2D12),
    secondary = Color(0xFF44403C),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFEDD5),
    onSecondaryContainer = Color(0xFF7C2D12),
    tertiary = Orange700,
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFFFFFFF),
    onBackground = Color(0xFF1C1917),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1C1917),
    surfaceVariant = Color(0xFFFFF7ED),
    onSurfaceVariant = Color(0xFF57534E),
    outline = Color(0xFFA8A29E),
    outlineVariant = Color(0xFFE7E5E4),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFF5EDE6),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFFBF7),
    surfaceContainer = Color(0xFFFFF7ED),
    surfaceContainerHigh = Color(0xFFFFF1E6),
    surfaceContainerHighest = Color(0xFFFDEBDD),
)

private val DarkColors = darkColorScheme(
    primary = Orange400,
    onPrimary = Color(0xFF431407),
    primaryContainer = Color(0xFF7C2D12),
    onPrimaryContainer = Color(0xFFFFEDD5),
    secondary = Color(0xFFD6D3D1),
    onSecondary = Color(0xFF1C1917),
    secondaryContainer = Color(0xFF7C2D12),
    onSecondaryContainer = Color(0xFFFFEDD5),
    tertiary = Orange400,
    onTertiary = Color(0xFF431407),
    background = Color(0xFF1C1917),
    onBackground = Color(0xFFF5F5F4),
    surface = Color(0xFF1C1917),
    onSurface = Color(0xFFF5F5F4),
    surfaceVariant = Color(0xFF292524),
    onSurfaceVariant = Color(0xFFD6D3D1),
    outline = Color(0xFF78716C),
    outlineVariant = Color(0xFF44403C),
    surfaceBright = Color(0xFF3A3532),
    surfaceDim = Color(0xFF141210),
    surfaceContainerLowest = Color(0xFF141210),
    surfaceContainerLow = Color(0xFF1F1B19),
    surfaceContainer = Color(0xFF262220),
    surfaceContainerHigh = Color(0xFF2E2927),
    surfaceContainerHighest = Color(0xFF38322F),
)

private val Sora = FontFamily(
    Font(R.font.sora, FontWeight.Medium, variationSettings = FontVariation.Settings(FontVariation.weight(500))),
    Font(R.font.sora, FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
    Font(R.font.sora, FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
)

private val Manrope = FontFamily(
    Font(R.font.manrope, FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
    Font(R.font.manrope, FontWeight.Medium, variationSettings = FontVariation.Settings(FontVariation.weight(500))),
    Font(R.font.manrope, FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
    Font(R.font.manrope, FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
)

// Títulos en Sora (geométrica, con carácter); texto en Manrope (legible y moderna).
private val GuardianTypography = Typography().let { base ->
    fun TextStyle.body() = copy(fontFamily = Manrope)
    fun TextStyle.head(weight: FontWeight) = copy(fontFamily = Sora, fontWeight = weight)
    base.copy(
        displayLarge = base.displayLarge.head(FontWeight.Bold),
        displayMedium = base.displayMedium.head(FontWeight.Bold),
        displaySmall = base.displaySmall.head(FontWeight.Bold),
        headlineLarge = base.headlineLarge.head(FontWeight.Bold),
        headlineMedium = TextStyle(fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 33.sp, letterSpacing = (-0.4).sp),
        headlineSmall = TextStyle(fontFamily = Sora, fontWeight = FontWeight.SemiBold, fontSize = 21.sp, lineHeight = 28.sp, letterSpacing = (-0.2).sp),
        titleLarge = base.titleLarge.head(FontWeight.SemiBold),
        titleMedium = base.titleMedium.head(FontWeight.SemiBold),
        titleSmall = base.titleSmall.head(FontWeight.SemiBold),
        bodyLarge = base.bodyLarge.body(),
        bodyMedium = base.bodyMedium.body(),
        bodySmall = base.bodySmall.body(),
        labelLarge = base.labelLarge.body().copy(fontWeight = FontWeight.SemiBold),
        labelMedium = base.labelMedium.body().copy(fontWeight = FontWeight.SemiBold),
        labelSmall = base.labelSmall.body().copy(fontWeight = FontWeight.Bold),
    )
}

private val GuardianShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
)

@Composable
fun GuardianTheme(mode: ThemeMode, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !dark
                controller.isAppearanceLightNavigationBars = !dark
            }
        }
    }
    MaterialTheme(
        colorScheme = if (dark) DarkColors else LightColors,
        typography = GuardianTypography,
        shapes = GuardianShapes,
        content = content,
    )
}
