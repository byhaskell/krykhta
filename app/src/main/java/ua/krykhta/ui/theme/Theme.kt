package ua.krykhta.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.unit.sp
import ua.krykhta.R

@Immutable
class NurseryPalette(val sky: Color, val ink: Color, val paper: Color, val muted: Color, val chart: Color)

private val LightPalette =
    NurseryPalette(Color(0xFFEAF4FF), Color(0xFF2D2A4A), Color(0xFFFFFFFF), Color(0xFF7A7799), Color(0xFF6E5BD9))
private val DarkPalette =
    NurseryPalette(Color(0xFF1C1A2E), Color(0xFFF1EEFF), Color(0xFF2C2946), Color(0xFFA9A5C8), Color(0xFF9D88F5))
private val LocalPalette = staticCompositionLocalOf { LightPalette }

object Nursery {
    val Sky: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.sky
    val Ink: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.ink
    val Paper: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.paper
    val Muted: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.muted
    val Chart: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.chart
    val Sun = Color(0xFFFFC93C)
    val Bubblegum = Color(0xFFFF8FB1)
    val Mint = Color(0xFF7FDCC0)
    val Lilac = Color(0xFFB5A4FF)
    val Peach = Color(0xFFFFB38A)

    private val stickers = listOf(Mint, Bubblegum, Sun, Lilac, Peach, Color(0xFF8CC8FF))

    fun sticker(order: Int): Color = stickers[order.mod(stickers.size)]

    // Наліпки й кнопки однакові в обох темах, тож текст на них обираємо за яскравістю фону.
    fun contentOn(background: Color): Color = if (background.luminance() > 0.25f) LightPalette.ink else DarkPalette.ink
}

val Crayon = FontFamily(Font(R.font.balsamiq_sans_bold, FontWeight.Bold))

@OptIn(ExperimentalTextApi::class)
private fun nunito(weight: Int) = Font(
    R.font.nunito,
    FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
)

private val Rounded = FontFamily(nunito(400), nunito(600), nunito(700), nunito(800))

private val base = Typography()

private val KrykhtaTypography = Typography(
    displayMedium = TextStyle(fontFamily = Crayon, fontWeight = FontWeight.Bold, fontSize = 44.sp, lineHeight = 52.sp),
    displaySmall = TextStyle(fontFamily = Crayon, fontWeight = FontWeight.Bold, fontSize = 36.sp, lineHeight = 44.sp),
    headlineMedium = TextStyle(fontFamily = Crayon, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 36.sp),
    headlineSmall = TextStyle(fontFamily = Crayon, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 30.sp),
    titleLarge = base.titleLarge.copy(fontFamily = Rounded, fontWeight = FontWeight.ExtraBold),
    titleMedium = base.titleMedium.copy(fontFamily = Rounded, fontWeight = FontWeight.ExtraBold),
    titleSmall = base.titleSmall.copy(fontFamily = Rounded, fontWeight = FontWeight.Bold),
    bodyLarge = base.bodyLarge.copy(fontFamily = Rounded),
    bodyMedium = base.bodyMedium.copy(fontFamily = Rounded),
    bodySmall = base.bodySmall.copy(fontFamily = Rounded),
    labelLarge = base.labelLarge.copy(fontFamily = Rounded, fontWeight = FontWeight.ExtraBold),
    labelMedium = base.labelMedium.copy(fontFamily = Rounded, fontWeight = FontWeight.Bold),
    labelSmall = base.labelSmall.copy(fontFamily = Rounded, fontWeight = FontWeight.Bold),
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF6E5BD9),
    onPrimary = LightPalette.paper,
    primaryContainer = Nursery.Lilac,
    onPrimaryContainer = LightPalette.ink,
    secondary = Nursery.Bubblegum,
    onSecondary = LightPalette.ink,
    secondaryContainer = Color(0xFFFFD6E3),
    onSecondaryContainer = LightPalette.ink,
    tertiary = Nursery.Mint,
    background = LightPalette.sky,
    onBackground = LightPalette.ink,
    surface = LightPalette.sky,
    onSurface = LightPalette.ink,
    surfaceVariant = Color(0xFFDDE8F7),
    onSurfaceVariant = LightPalette.muted,
    surfaceContainerLow = LightPalette.paper,
    surfaceContainer = LightPalette.paper,
    surfaceContainerHigh = LightPalette.paper,
    error = Color(0xFFE5484D),
    errorContainer = Color(0xFFFFE0E0),
    onErrorContainer = LightPalette.ink,
)

private val DarkColors = darkColorScheme(
    primary = Nursery.Lilac,
    onPrimary = LightPalette.ink,
    primaryContainer = Color(0xFF4B3F8F),
    onPrimaryContainer = DarkPalette.ink,
    secondary = Nursery.Bubblegum,
    onSecondary = LightPalette.ink,
    secondaryContainer = Color(0xFF5A2E44),
    onSecondaryContainer = DarkPalette.ink,
    tertiary = Nursery.Mint,
    background = DarkPalette.sky,
    onBackground = DarkPalette.ink,
    surface = DarkPalette.sky,
    onSurface = DarkPalette.ink,
    surfaceVariant = Color(0xFF34314F),
    onSurfaceVariant = DarkPalette.muted,
    surfaceContainerLow = DarkPalette.paper,
    surfaceContainer = DarkPalette.paper,
    surfaceContainerHigh = DarkPalette.paper,
    error = Color(0xFFFF6B70),
    errorContainer = Color(0xFF5A2328),
    onErrorContainer = DarkPalette.ink,
)

@Composable
fun KrykhtaTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    CompositionLocalProvider(LocalPalette provides if (dark) DarkPalette else LightPalette) {
        MaterialTheme(colorScheme = if (dark) DarkColors else LightColors, typography = KrykhtaTypography, content = content)
    }
}
