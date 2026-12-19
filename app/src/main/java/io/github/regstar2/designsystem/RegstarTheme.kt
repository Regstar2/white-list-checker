package io.github.regstar2.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** The app supplies its own licensed Inter font family; SansSerif is the explicit fallback. */
val LocalRegstarPalette = staticCompositionLocalOf { RegstarColors.dark }

private fun style(size: RegstarTypeSize, fontFamily: FontFamily) = TextStyle(
    fontFamily = fontFamily,
    fontSize = size.size.sp,
    lineHeight = size.lineHeight.sp,
    fontWeight = FontWeight(size.weight)
)

/** Shared Regstar tokens, not a claim of complete Material3 theme equivalence. */
@Composable
fun RegstarTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    fontFamily: FontFamily = FontFamily.SansSerif,
    content: @Composable () -> Unit
) {
    val p = if (darkTheme) RegstarColors.dark else RegstarColors.light
    val colors = if (darkTheme) darkColorScheme(
        primary = p.primary, onPrimary = p.onPrimary,
        secondary = p.primary, onSecondary = p.onPrimary,
        tertiary = p.support, onTertiary = p.background,
        background = p.background, onBackground = p.text,
        surface = p.surface, onSurface = p.text,
        surfaceVariant = p.surface, onSurfaceVariant = p.textSecondary,
        outline = p.controlBorder, error = p.error, onError = p.background
    ) else lightColorScheme(
        primary = p.primary, onPrimary = p.onPrimary,
        secondary = p.primary, onSecondary = p.onPrimary,
        tertiary = p.support, onTertiary = p.surface,
        background = p.background, onBackground = p.text,
        surface = p.surface, onSurface = p.text,
        surfaceVariant = p.surface, onSurfaceVariant = p.textSecondary,
        outline = p.controlBorder, error = p.error, onError = p.surface
    )
    val typography = Typography(
        displayLarge = style(RegstarType.display, fontFamily),
        headlineLarge = style(RegstarType.pageHeading, fontFamily),
        headlineMedium = style(RegstarType.sectionHeading, fontFamily),
        titleLarge = style(RegstarType.sectionHeading, fontFamily),
        titleMedium = style(RegstarType.cardTitle, fontFamily),
        bodyLarge = style(RegstarType.androidBody, fontFamily),
        bodyMedium = style(RegstarType.body, fontFamily),
        labelLarge = style(RegstarType.button, fontFamily),
        labelMedium = style(RegstarType.androidTab, fontFamily),
        labelSmall = style(RegstarType.caption, fontFamily)
    )
    CompositionLocalProvider(LocalRegstarPalette provides p) {
        MaterialTheme(
            colorScheme = colors,
            typography = typography,
            shapes = Shapes(
                extraSmall = RoundedCornerShape(RegstarMetrics.smallRadius.dp),
                small = RoundedCornerShape(RegstarMetrics.smallRadius.dp),
                medium = RoundedCornerShape(RegstarMetrics.radius.dp),
                large = RoundedCornerShape(RegstarMetrics.largeRadius.dp),
                extraLarge = RoundedCornerShape(RegstarMetrics.largeRadius.dp)
            ),
            content = content
        )
    }
}
