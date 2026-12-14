package com.kazimirau.rallyadvisor.app

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.kazimirau.rallyadvisor.resources.Res
import com.kazimirau.rallyadvisor.resources.roboto_condensed_bold
import com.kazimirau.rallyadvisor.resources.roboto_condensed_medium
import org.jetbrains.compose.resources.Font

/** Colours sampled from the original design mock-ups (accent values sampled; card and border chosen to read on a phone). */
object RallyColors {
    val background = Color(0xFF090F12)
    val card = Color(0xFF0E171B)
    val cardBorder = Color(0xFF1C2A30)
    val text = Color(0xFFFFFFFF)
    val caption = Color(0xFF9FB0B5)
    val accent = Color(0xFF05F7D8)       // time remaining, GPS dot, arrows
    val accentSoft = Color(0xFF5EDFB5)   // primary buttons, selected card
    val overtime = Color(0xFFFF5A4D)
    val gpsGreen = Color(0xFF00E676)     // GPS dot with a good fix (the teal accent was too close to green)
    val gpsAmber = Color(0xFFFFB300)
    val gpsGrey = Color(0xFF6B7A80)
}

/** The three font roles: numbers (Bold), captions (Medium), buttons (Bold). */
class RallyFonts(val number: FontFamily, val caption: FontFamily, val button: FontFamily) {
    companion object {
        val Default = RallyFonts(FontFamily.Default, FontFamily.Default, FontFamily.Default)
    }
}

val LocalRallyFonts = staticCompositionLocalOf { RallyFonts.Default }

@Composable
fun rememberRallyFonts(): RallyFonts {
    val bold = Font(Res.font.roboto_condensed_bold, FontWeight.Bold)
    val medium = Font(Res.font.roboto_condensed_medium, FontWeight.Medium)
    return remember(bold, medium) {
        RallyFonts(number = FontFamily(bold), caption = FontFamily(medium), button = FontFamily(bold))
    }
}

private fun TextStyle.with(family: FontFamily, weight: FontWeight) = copy(fontFamily = family, fontWeight = weight)

private fun Typography.withFonts(f: RallyFonts) = copy(
    displayLarge = displayLarge.with(f.number, FontWeight.Bold),
    displayMedium = displayMedium.with(f.number, FontWeight.Bold),
    displaySmall = displaySmall.with(f.number, FontWeight.Bold),
    headlineLarge = headlineLarge.with(f.number, FontWeight.Bold),
    headlineMedium = headlineMedium.with(f.number, FontWeight.Bold),
    headlineSmall = headlineSmall.with(f.number, FontWeight.Bold),
    titleLarge = titleLarge.with(f.number, FontWeight.Bold),
    titleMedium = titleMedium.with(f.caption, FontWeight.Medium),
    titleSmall = titleSmall.with(f.caption, FontWeight.Medium),
    bodyLarge = bodyLarge.with(f.caption, FontWeight.Medium),
    bodyMedium = bodyMedium.with(f.caption, FontWeight.Medium),
    bodySmall = bodySmall.with(f.caption, FontWeight.Medium),
    labelLarge = labelLarge.with(f.button, FontWeight.Bold),
    labelMedium = labelMedium.with(f.caption, FontWeight.Medium),
    labelSmall = labelSmall.with(f.caption, FontWeight.Medium),
)

/** Dark theme with Roboto Condensed. Without a Surface a plain `Text` gets the theme's default text style but no text colour, so screens pass fonts and colours explicitly. */
@Composable
fun RallyTheme(content: @Composable () -> Unit) {
    val fonts = rememberRallyFonts()
    CompositionLocalProvider(LocalRallyFonts provides fonts) {
        MaterialTheme(
            colorScheme = darkColorScheme(primary = RallyColors.accentSoft, onPrimary = Color.Black),
            typography = Typography().withFonts(fonts),
            content = content,
        )
    }
}
