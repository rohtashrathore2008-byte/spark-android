package app.spark.lang.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import app.spark.lang.R

@Immutable
data class SparkColors(
    val isDark: Boolean,
    val ground: Color,
    val sheet: Color,
    val pill: Color,
    val line: Color,
    val faint: Color,
    val ink: Color,
    val stone: Color,
    val dim: Color,
    val jade: Color,
    val amber: Color,
    val peri: Color,
    val coral: Color,
    val btnBg: Color,
    val btnFg: Color,
    val tabBar: Color,
)

val DarkSparkColors = SparkColors(
    isDark = true,
    ground = Color(0xFF000000),
    sheet = Color(0xFF141311),
    pill = Color(0xFF1E1D1A),
    line = Color(0xFF2E2C28),
    faint = Color(0xFF1C1B18),
    ink = Color(0xFFECE8E1),
    stone = Color(0xFFA9A49C),
    dim = Color(0xFF6E6A63),
    jade = Color(0xFF7ED3B2),
    amber = Color(0xFFEDC25E),
    peri = Color(0xFF93A8FF),
    coral = Color(0xFFFF7466),
    btnBg = Color(0xFFECE8E1),
    btnFg = Color(0xFF0E0E0D),
    tabBar = Color(0xFF0B0B0A),
)

val LightSparkColors = SparkColors(
    isDark = false,
    ground = Color(0xFFF5F1E8),
    sheet = Color(0xFFECE6DA),
    pill = Color(0xFFE6DFD1),
    line = Color(0xFFD6CFC1),
    faint = Color(0xFFE5DFD2),
    ink = Color(0xFF181715),
    stone = Color(0xFF645F57),
    dim = Color(0xFF8C867C),
    jade = Color(0xFF1F7A5C),
    amber = Color(0xFFAE6E10),
    peri = Color(0xFF3854C2),
    coral = Color(0xFFC43B2E),
    btnBg = Color(0xFF181715),
    btnFg = Color(0xFFF5F1E8),
    tabBar = Color(0xFFEFE9DD),
)

val LocalSparkColors = staticCompositionLocalOf { DarkSparkColors }

val AtkinsonFontFamily = FontFamily(
    Font(R.font.atkinson_hyperlegible_next, weight = FontWeight.Normal),
    Font(R.font.atkinson_hyperlegible_next, weight = FontWeight.Medium),
    Font(R.font.atkinson_hyperlegible_next, weight = FontWeight.SemiBold),
    Font(R.font.atkinson_hyperlegible_next, weight = FontWeight.Bold),
)

val LiterataFontFamily = FontFamily(
    Font(R.font.literata, weight = FontWeight.Normal),
    Font(R.font.literata, weight = FontWeight.Medium),
    Font(R.font.literata, weight = FontWeight.SemiBold),
    Font(R.font.literata, weight = FontWeight.Bold),
)

@Composable
fun SparkTheme(
    dark: Boolean,
    content: @Composable () -> Unit,
) {
    val c = if (dark) DarkSparkColors else LightSparkColors
    val scheme = if (dark) {
        darkColorScheme(
            background = c.ground,
            surface = c.sheet,
            surfaceVariant = c.pill,
            onBackground = c.ink,
            onSurface = c.ink,
            onSurfaceVariant = c.stone,
            primary = c.btnBg,
            onPrimary = c.btnFg,
            outline = c.line,
        )
    } else {
        lightColorScheme(
            background = c.ground,
            surface = c.sheet,
            surfaceVariant = c.pill,
            onBackground = c.ink,
            onSurface = c.ink,
            onSurfaceVariant = c.stone,
            primary = c.btnBg,
            onPrimary = c.btnFg,
            outline = c.line,
        )
    }
    CompositionLocalProvider(LocalSparkColors provides c) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
