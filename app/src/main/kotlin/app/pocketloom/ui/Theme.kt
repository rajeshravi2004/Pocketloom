package app.pocketloom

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
val Muted = Color(0xFF59665F)
private val LightColors =
    lightColorScheme(
        primary = Color(0xFF245E49),
        onPrimary = Color.White,
        primaryContainer = Mint,
        onPrimaryContainer = Ink,
        background = Paper,
        onBackground = Ink,
        surface = Color.White,
        onSurface = Ink,
        surfaceVariant = Color(0xFFEAF0E8),
        onSurfaceVariant = Muted,
        outline = Color(0xFF758177),
        outlineVariant = Color(0xFFDDE4DB),
        secondaryContainer = Color(0xFFE9E5F7),
    )
private val DarkColors =
    darkColorScheme(
        primary = Mint,
        onPrimary = Ink,
        primaryContainer = Color(0xFF234F41),
        onPrimaryContainer = Mint,
        background = Color(0xFF101815),
        onBackground = Color(0xFFEAF0E8),
        surface = Color(0xFF1A241F),
        onSurface = Color(0xFFEAF0E8),
        surfaceVariant = Color(0xFF26352D),
        onSurfaceVariant = Color(0xFFB6C4BA),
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
                    TextStyle(
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Normal,
                        fontSize = 42.sp,
                        lineHeight = 47.sp,
                        letterSpacing = (-1).sp,
                    ),
                headlineLarge =
                    TextStyle(
                        fontFamily = FontFamily.Serif,
                        fontSize = 34.sp,
                        lineHeight = 40.sp,
                        letterSpacing = (-0.6).sp,
                    ),
                headlineSmall =
                    TextStyle(fontFamily = FontFamily.Serif, fontSize = 26.sp, lineHeight = 32.sp),
                titleLarge =
                    TextStyle(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 20.sp,
                        lineHeight = 26.sp,
                    ),
                titleMedium =
                    TextStyle(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                        lineHeight = 22.sp,
                    ),
                bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
                bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 21.sp),
                labelSmall =
                    TextStyle(
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        letterSpacing = 0.8.sp,
                        fontWeight = FontWeight.Medium,
                    ),
            ),
        content = content,
    )
}
