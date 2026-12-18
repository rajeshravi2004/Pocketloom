package app.pocketloom.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val Ink = Color(0xFF101C25)
val Mint = Color(0xFFA2E8CC)
val Paper = Color(0xFFF7F8F3)
private val Muted = Color(0xFF59665F)

private val LightColors =
    lightColorScheme(
        primary = Color(0xFF245E49),
        onPrimary = Color.White,
        primaryContainer = Mint,
        onPrimaryContainer = Ink,
        secondaryContainer = Color(0xFFDCEFE5),
        onSecondaryContainer = Ink,
        background = Paper,
        onBackground = Ink,
        surface = Color.White,
        onSurface = Ink,
        surfaceVariant = Color(0xFFEAF0E8),
        onSurfaceVariant = Muted,
        surfaceContainer = Color(0xFFF0F3EE),
        outline = Color(0xFF758177),
        outlineVariant = Color(0xFFDDE4DB),
        error = Color(0xFFB3261E),
    )
private val DarkColors =
    darkColorScheme(
        primary = Mint,
        onPrimary = Ink,
        primaryContainer = Color(0xFF234F41),
        onPrimaryContainer = Mint,
        secondaryContainer = Color(0xFF26352D),
        onSecondaryContainer = Color(0xFFEAF0E8),
        background = Color(0xFF0E1512),
        onBackground = Color(0xFFEAF0E8),
        surface = Color(0xFF18221D),
        onSurface = Color(0xFFEAF0E8),
        surfaceVariant = Color(0xFF26352D),
        onSurfaceVariant = Color(0xFFB6C4BA),
        surfaceContainer = Color(0xFF1C2822),
        outline = Color(0xFF7F9185),
        outlineVariant = Color(0xFF37473C),
    )

@Composable
fun PocketloomTheme(preference: String, content: @Composable () -> Unit) {
    val dark = preference == "dark" || (preference == "system" && isSystemInDarkTheme())
    MaterialTheme(
        colorScheme = if (dark) DarkColors else LightColors,
        typography =
            Typography(
                displaySmall =
                    TextStyle(fontFamily = FontFamily.Serif, fontSize = 38.sp, lineHeight = 44.sp, letterSpacing = (-0.8).sp),
                headlineMedium =
                    TextStyle(fontFamily = FontFamily.Serif, fontSize = 30.sp, lineHeight = 36.sp, letterSpacing = (-0.5).sp),
                headlineSmall = TextStyle(fontFamily = FontFamily.Serif, fontSize = 24.sp, lineHeight = 30.sp),
                titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 26.sp),
                titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
                titleSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
                bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
                bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 21.sp),
                bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 17.sp),
                labelSmall =
                    TextStyle(fontSize = 11.sp, lineHeight = 16.sp, letterSpacing = 0.6.sp, fontWeight = FontWeight.Medium),
            ),
        content = content,
    )
}
