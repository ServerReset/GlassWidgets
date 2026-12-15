package com.lordreset.glasswidgets.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lordreset.glasswidgets.R
import com.lordreset.glasswidgets.data.AppSettings
import com.lordreset.glasswidgets.data.FontChoice
import com.lordreset.glasswidgets.data.ThemeMode

val HeroShape = RoundedCornerShape(topStart = 36.dp, topEnd = 36.dp, bottomStart = 36.dp, bottomEnd = 12.dp)
val TileShape = RoundedCornerShape(28.dp)
val TileAccentShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomStart = 28.dp, bottomEnd = 10.dp)
val SmallTileShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 24.dp, bottomEnd = 10.dp)
val ChipShape = RoundedCornerShape(50)

val GlassShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp),
    largeIncreased = RoundedCornerShape(32.dp),
    extraLargeIncreased = RoundedCornerShape(44.dp),
    extraExtraLarge = RoundedCornerShape(56.dp),
)

private val GlassLightColors: ColorScheme = lightColorScheme(
    primary = Color(0xFF9C4100),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFDBC8),
    onPrimaryContainer = Color(0xFF341100),
    secondary = Color(0xFF74584A),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFDCCB),
    onSecondaryContainer = Color(0xFF2A170C),
    tertiary = Color(0xFF006A6A),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFF9CF2F1),
    onTertiaryContainer = Color(0xFF002020),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFFFF8F5),
    onBackground = Color(0xFF221A15),
    surface = Color(0xFFFFF8F5),
    onSurface = Color(0xFF221A15),
    surfaceVariant = Color(0xFFF4DED3),
    onSurfaceVariant = Color(0xFF52443C),
    outline = Color(0xFF85736B),
    outlineVariant = Color(0xFFD7C2B8),
    scrim = Color(0xFF000000),
    inverseSurface = Color(0xFF382E29),
    inverseOnSurface = Color(0xFFF1DFD5),
    inversePrimary = Color(0xFFFFB68C),
    surfaceDim = Color(0xFFE7D7CE),
    surfaceBright = Color(0xFFFFF8F5),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFF1E9),
    surfaceContainer = Color(0xFFFCEAE0),
    surfaceContainerHigh = Color(0xFFF6E4DA),
    surfaceContainerHighest = Color(0xFFF0DED4),
    surfaceTint = Color(0xFF9C4100),
)

private val GlassDarkColors: ColorScheme = darkColorScheme(
    primary = Color(0xFFFFB68C),
    onPrimary = Color(0xFF532200),
    primaryContainer = Color(0xFF7A3300),
    onPrimaryContainer = Color(0xFFFFDBC8),
    secondary = Color(0xFFE5BEAB),
    onSecondary = Color(0xFF422B1E),
    secondaryContainer = Color(0xFF5B4133),
    onSecondaryContainer = Color(0xFFFFDCCB),
    tertiary = Color(0xFF80D5D4),
    onTertiary = Color(0xFF003737),
    tertiaryContainer = Color(0xFF004F4F),
    onTertiaryContainer = Color(0xFF9CF2F1),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF1A120D),
    onBackground = Color(0xFFF0DED4),
    surface = Color(0xFF1A120D),
    onSurface = Color(0xFFF0DED4),
    surfaceVariant = Color(0xFF52443C),
    onSurfaceVariant = Color(0xFFD7C2B8),
    outline = Color(0xFF9F8D84),
    outlineVariant = Color(0xFF52443C),
    scrim = Color(0xFF000000),
    inverseSurface = Color(0xFFF0DED4),
    inverseOnSurface = Color(0xFF382E29),
    inversePrimary = Color(0xFF9C4100),
    surfaceDim = Color(0xFF1A120D),
    surfaceBright = Color(0xFF413731),
    surfaceContainerLowest = Color(0xFF140C08),
    surfaceContainerLow = Color(0xFF231A15),
    surfaceContainer = Color(0xFF271E19),
    surfaceContainerHigh = Color(0xFF322823),
    surfaceContainerHighest = Color(0xFF3D322C),
    surfaceTint = Color(0xFFFFB68C),
)

/**
 * Atkinson Hyperlegible (Braille Institute, OFL — see
 * assets/fonts/atkinsonhyperlegible-OFL.txt), bundled so the app renders the
 * same highly legible type on every device. Sp-based styles still scale with
 * the system font-size setting; display/headline sizes additionally scale with
 * window width in [GlassWidgetsTheme].
 */
val AtkinsonHyperlegible = FontFamily(
    Font(R.font.atkinson_hyperlegible_regular, FontWeight.Normal, FontStyle.Normal),
    Font(R.font.atkinson_hyperlegible_bold, FontWeight.Bold, FontStyle.Normal),
    Font(R.font.atkinson_hyperlegible_italic, FontWeight.Normal, FontStyle.Italic),
    Font(R.font.atkinson_hyperlegible_bolditalic, FontWeight.Bold, FontStyle.Italic),
)

/** Builds the full type scale in [Sans]; called with the system family by default, or Atkinson when the user picks it in Settings. */
fun buildGlassTypography(Sans: FontFamily): Typography = Typography(
    displayLarge = TextStyle(
        fontFamily = Sans, fontWeight = FontWeight.Black, fontSize = 64.sp,
        lineHeight = 66.sp, letterSpacing = (-2.5).sp, fontFeatureSettings = "tnum",
    ),
    displayMedium = TextStyle(
        fontFamily = Sans, fontWeight = FontWeight.Black, fontSize = 48.sp,
        lineHeight = 52.sp, letterSpacing = (-1.6).sp, fontFeatureSettings = "tnum",
    ),
    displaySmall = TextStyle(
        fontFamily = Sans, fontWeight = FontWeight.ExtraBold, fontSize = 36.sp,
        lineHeight = 40.sp, letterSpacing = (-0.8).sp, fontFeatureSettings = "tnum",
    ),
    headlineLarge = TextStyle(
        fontFamily = Sans, fontWeight = FontWeight.ExtraBold, fontSize = 32.sp,
        lineHeight = 38.sp, letterSpacing = (-0.6).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = Sans, fontWeight = FontWeight.Bold, fontSize = 28.sp,
        lineHeight = 34.sp, letterSpacing = (-0.4).sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = Sans, fontWeight = FontWeight.Bold, fontSize = 24.sp,
        lineHeight = 30.sp, letterSpacing = (-0.25).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = Sans, fontWeight = FontWeight.Bold, fontSize = 22.sp,
        lineHeight = 28.sp, letterSpacing = (-0.2).sp,
    ),
    titleMedium = TextStyle(
        fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 16.sp,
        lineHeight = 22.sp, letterSpacing = 0.1.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 14.sp,
        lineHeight = 20.sp, letterSpacing = 0.1.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = Sans, fontWeight = FontWeight.Normal, fontSize = 16.sp,
        lineHeight = 24.sp, letterSpacing = 0.15.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = Sans, fontWeight = FontWeight.Normal, fontSize = 14.sp,
        lineHeight = 20.sp, letterSpacing = 0.15.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = Sans, fontWeight = FontWeight.Normal, fontSize = 12.sp,
        lineHeight = 16.sp, letterSpacing = 0.2.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 14.sp,
        lineHeight = 20.sp, letterSpacing = 0.1.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 12.sp,
        lineHeight = 16.sp, letterSpacing = 0.4.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 11.sp,
        lineHeight = 16.sp, letterSpacing = 0.5.sp,
    ),
)

/** Scales display/headline/title type for wider windows, bodyLarge at half-rate; labels stay put (system font scale still applies). */
fun scaledGlassTypography(scale: Float, base: Typography): Typography {
    if (scale == 1f) return base
    fun TextStyle.scaled(f: Float) = copy(fontSize = fontSize * f, lineHeight = lineHeight * f)
    return base.copy(
        displayLarge = base.displayLarge.scaled(scale),
        displayMedium = base.displayMedium.scaled(scale),
        displaySmall = base.displaySmall.scaled(scale),
        headlineLarge = base.headlineLarge.scaled(scale),
        headlineMedium = base.headlineMedium.scaled(scale),
        headlineSmall = base.headlineSmall.scaled(scale),
        titleLarge = base.titleLarge.scaled(scale),
        titleMedium = base.titleMedium.scaled(scale),
        bodyLarge = base.bodyLarge.scaled(1f + (scale - 1f) * 0.5f),
    )
}

fun typographyScaleForWidth(widthDp: Float): Float = when {
    widthDp >= 1600f -> 1.42f
    widthDp >= 1200f -> 1.28f
    widthDp >= 840f -> 1.18f
    widthDp >= 600f -> 1.08f
    else -> 1f
}

/** One place decides dark/light so the status-bar polarity and the theme never disagree. */
fun resolveDark(settings: AppSettings, systemDark: Boolean): Boolean = when (settings.themeMode) {
    ThemeMode.SYSTEM -> systemDark
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun GlassWidgetsTheme(settings: AppSettings, content: @Composable () -> Unit) {
    val dark = resolveDark(settings, isSystemInDarkTheme())
    val context = LocalContext.current
    val colors = if (settings.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        if (dark) GlassDarkColors else GlassLightColors
    }
    val fontFamily = if (settings.font == FontChoice.ATKINSON) AtkinsonHyperlegible else FontFamily.SansSerif
    val baseTypography = remember(fontFamily) { buildGlassTypography(fontFamily) }
    val windowWidthDp = LocalWindowInfo.current.containerDpSize.width.value
    val typeScale = typographyScaleForWidth(windowWidthDp)
    val typography = remember(typeScale, baseTypography) { scaledGlassTypography(typeScale, baseTypography) }
    MaterialExpressiveTheme(
        colorScheme = colors,
        motionScheme = MotionScheme.expressive(),
        shapes = GlassShapes,
        typography = typography,
        content = content,
    )
}

val NumberTextStyle: TextStyle
    @Composable get() = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum")
