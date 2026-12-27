package app.lightsky.ui.theme

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.lerp
import app.kit.theme.KitTheme
import app.kit.theme.ThemeMode
import androidx.compose.runtime.remember
import androidx.compose.material3.ColorScheme
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import app.lightsky.R

internal val LightColors = lightColorScheme(
    primary = Color(0xFF315BB1),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDAE2FF),
    onPrimaryContainer = Color(0xFF0E4298),
    inversePrimary = Color(0xFFB1C5FF),
    secondary = Color(0xFF565E74),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDBE2FD),
    onSecondaryContainer = Color(0xFF3F465C),
    tertiary = Color(0xFF7F5600),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFDEAE),
    onTertiaryContainer = Color(0xFF604100),
    background = Color(0xFFFAF8FE),
    onBackground = Color(0xFF1A1B20),
    surface = Color(0xFFFAF8FE),
    onSurface = Color(0xFF1A1B20),
    surfaceVariant = Color(0xFFE1E2EE),
    onSurfaceVariant = Color(0xFF444650),
    surfaceTint = Color(0xFF315BB1),
    inverseSurface = Color(0xFF2F3035),
    inverseOnSurface = Color(0xFFF1F0F6),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF93000A),
    outline = Color(0xFF747781),
    outlineVariant = Color(0xFFC4C6D1),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFAF8FE),
    surfaceContainer = Color(0xFFEEEDF3),
    surfaceContainerHigh = Color(0xFFE9E7ED),
    surfaceContainerHighest = Color(0xFFE3E2E7),
    surfaceContainerLow = Color(0xFFF4F3F9),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFDAD9DF),
    primaryFixed = Color(0xFFDAE2FF),
    primaryFixedDim = Color(0xFFB1C5FF),
    onPrimaryFixed = Color(0xFF001946),
    onPrimaryFixedVariant = Color(0xFF0E4298),
    secondaryFixed = Color(0xFFDBE2FD),
    secondaryFixedDim = Color(0xFFBEC6E0),
    onSecondaryFixed = Color(0xFF131B2E),
    onSecondaryFixedVariant = Color(0xFF3F465C),
    tertiaryFixed = Color(0xFFFFDEAE),
    tertiaryFixedDim = Color(0xFFFABB50),
    onTertiaryFixed = Color(0xFF281900),
    onTertiaryFixedVariant = Color(0xFF604100),
)
internal val DarkColors = darkColorScheme(
    primary = Color(0xFFB1C5FF),
    onPrimary = Color(0xFF002C70),
    primaryContainer = Color(0xFF0E4298),
    onPrimaryContainer = Color(0xFFDAE2FF),
    inversePrimary = Color(0xFF315BB1),
    secondary = Color(0xFFBEC6E0),
    onSecondary = Color(0xFF283044),
    secondaryContainer = Color(0xFF3F465C),
    onSecondaryContainer = Color(0xFFDBE2FD),
    tertiary = Color(0xFFFABB50),
    onTertiary = Color(0xFF432C00),
    tertiaryContainer = Color(0xFF604100),
    onTertiaryContainer = Color(0xFFFFDEAE),
    background = Color(0xFF121317),
    onBackground = Color(0xFFE3E2E7),
    surface = Color(0xFF121317),
    onSurface = Color(0xFFE3E2E7),
    surfaceVariant = Color(0xFF444650),
    onSurfaceVariant = Color(0xFFC4C6D1),
    surfaceTint = Color(0xFFB1C5FF),
    inverseSurface = Color(0xFFE3E2E7),
    inverseOnSurface = Color(0xFF2F3035),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF8E909B),
    outlineVariant = Color(0xFF444650),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF38393D),
    surfaceContainer = Color(0xFF1E1F24),
    surfaceContainerHigh = Color(0xFF292A2E),
    surfaceContainerHighest = Color(0xFF343439),
    surfaceContainerLow = Color(0xFF1A1B20),
    surfaceContainerLowest = Color(0xFF0D0E12),
    surfaceDim = Color(0xFF121317),
    primaryFixed = Color(0xFFDAE2FF),
    primaryFixedDim = Color(0xFFB1C5FF),
    onPrimaryFixed = Color(0xFF001946),
    onPrimaryFixedVariant = Color(0xFF0E4298),
    secondaryFixed = Color(0xFFDBE2FD),
    secondaryFixedDim = Color(0xFFBEC6E0),
    onSecondaryFixed = Color(0xFF131B2E),
    onSecondaryFixedVariant = Color(0xFF3F465C),
    tertiaryFixed = Color(0xFFFFDEAE),
    tertiaryFixedDim = Color(0xFFFABB50),
    onTertiaryFixed = Color(0xFF281900),
    onTertiaryFixedVariant = Color(0xFF604100),
)

private fun AlloFont(weight: Int, opticalSize: Float, roundness: Float = 50f) = Font(
    R.font.allo_variable,
    weight = FontWeight(weight),
    variationSettings = FontVariation.Settings(
        FontVariation.weight(weight),
        FontVariation.Setting("opsz", opticalSize),
        FontVariation.Setting("ROND", roundness),
    ),
)

private val Weights = listOf(400, 500, 600, 700, 800)
private val AlloText = FontFamily(Weights.map { AlloFont(it, opticalSize = 14f) })
private val AlloDisplay = FontFamily(Weights.map { AlloFont(it, opticalSize = 32f) })
private val AlloHero = FontFamily(AlloFont(800, opticalSize = 32f, roundness = 100f))

private fun TextStyle.Display() = copy(fontFamily = AlloDisplay)
private fun TextStyle.DisplayEmphasized() = copy(fontFamily = AlloDisplay, fontWeight = FontWeight.Bold)
private fun TextStyle.Hero() = copy(fontFamily = AlloHero, fontWeight = FontWeight(800))

private val BaseTypography = Typography(fontFamily = AlloText)

private val LightSkyTypography = with(BaseTypography) {
    copy(
        displayLarge = displayLarge.Display(),
        displayMedium = displayMedium.Display(),
        displaySmall = displaySmall.Display(),
        headlineLarge = headlineLarge.Display(),
        headlineMedium = headlineMedium.Display(),
        headlineSmall = headlineSmall.Display(),
        displayLargeEmphasized = displayLargeEmphasized.Hero(),
        displayMediumEmphasized = displayMediumEmphasized.DisplayEmphasized(),
        displaySmallEmphasized = displaySmallEmphasized.DisplayEmphasized(),
        headlineLargeEmphasized = headlineLargeEmphasized.DisplayEmphasized(),
        headlineMediumEmphasized = headlineMediumEmphasized.DisplayEmphasized(),
        headlineSmallEmphasized = headlineSmallEmphasized.DisplayEmphasized(),
    )
}

val LocalDarkness = compositionLocalOf { 0f }

fun ColorScheme.PageTones(darkness: Float): ColorScheme = copy(
    background = lerp(surfaceContainer, background, darkness),
    surface = lerp(surfaceContainer, surface, darkness),
    surfaceContainer = lerp(surfaceContainerLowest, surfaceContainerHigh, darkness),
    surfaceContainerHigh = lerp(surfaceContainerHighest, surfaceContainerHigh, darkness),
)

@Composable
fun LightSkyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val darkness by animateFloatAsState(if (darkTheme) 1f else 0f, MotionScheme.expressive().slowEffectsSpec(), label = "darkness")
    KitTheme(LightSkyBrand, if (darkTheme) ThemeMode.Dark else ThemeMode.Light, dynamicColor) {
        val scheme = MaterialTheme.colorScheme
        CompositionLocalProvider(LocalDarkness provides darkness) {
            MaterialExpressiveTheme(
                colorScheme = remember(scheme, darkness) { scheme.PageTones(darkness) },
                typography = LightSkyTypography,
                content = content,
            )
        }
    }
}
