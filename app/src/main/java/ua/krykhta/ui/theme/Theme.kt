package ua.krykhta.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.unit.sp
import ua.krykhta.R

object Nursery {
    val Sky = Color(0xFFEAF4FF)
    val Ink = Color(0xFF2D2A4A)
    val Sun = Color(0xFFFFC93C)
    val Bubblegum = Color(0xFFFF8FB1)
    val Mint = Color(0xFF7FDCC0)
    val Lilac = Color(0xFFB5A4FF)
    val Peach = Color(0xFFFFB38A)
    val Paper = Color(0xFFFFFFFF)
    val Muted = Color(0xFF7A7799)

    private val stickers = listOf(Mint, Bubblegum, Sun, Lilac, Peach, Color(0xFF8CC8FF))

    fun sticker(order: Int): Color = stickers[order.mod(stickers.size)]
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

private val NurseryColors = lightColorScheme(
    primary = Color(0xFF6E5BD9),
    onPrimary = Nursery.Paper,
    primaryContainer = Nursery.Lilac,
    onPrimaryContainer = Nursery.Ink,
    secondary = Nursery.Bubblegum,
    onSecondary = Nursery.Ink,
    secondaryContainer = Color(0xFFFFD6E3),
    onSecondaryContainer = Nursery.Ink,
    tertiary = Nursery.Mint,
    background = Nursery.Sky,
    onBackground = Nursery.Ink,
    surface = Nursery.Sky,
    onSurface = Nursery.Ink,
    surfaceVariant = Color(0xFFDDE8F7),
    onSurfaceVariant = Nursery.Muted,
    surfaceContainerLow = Nursery.Paper,
    surfaceContainer = Nursery.Paper,
    surfaceContainerHigh = Nursery.Paper,
    error = Color(0xFFE5484D),
    errorContainer = Color(0xFFFFE0E0),
    onErrorContainer = Nursery.Ink,
)

@Composable
fun KrykhtaTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = NurseryColors, typography = KrykhtaTypography, content = content)
}
