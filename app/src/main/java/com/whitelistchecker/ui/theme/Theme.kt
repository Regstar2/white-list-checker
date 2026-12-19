package com.whitelistchecker.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.whitelistchecker.R
import com.whitelistchecker.domain.model.AppThemeMode
import io.github.regstar2.designsystem.LocalRegstarPalette
import io.github.regstar2.designsystem.RegstarMetrics
import io.github.regstar2.designsystem.RegstarTheme

private val Inter = FontFamily(
    Font(R.font.inter_400, FontWeight.Normal),
    Font(R.font.inter_500, FontWeight.Medium),
    Font(R.font.inter_600, FontWeight.SemiBold),
    Font(R.font.inter_700, FontWeight.Bold),
)

@Composable
fun WhiteListCheckerTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val dark = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }
    RegstarTheme(darkTheme = dark, fontFamily = Inter) {
        val p = LocalRegstarPalette.current
        val selected = p.primary.copy(alpha = RegstarMetrics.selectedOpacity).compositeOver(p.surface)
        val type = MaterialTheme.typography
        MaterialTheme(
            colorScheme = MaterialTheme.colorScheme.copy(
                surfaceContainerLowest = p.background,
                surfaceContainerLow = p.surface,
                surfaceContainer = p.surface,
                surfaceContainerHigh = p.surface,
                surfaceContainerHighest = p.surface,
                surfaceTint = p.primary,
                outlineVariant = p.border,
                primaryContainer = selected,
                onPrimaryContainer = p.text,
                secondaryContainer = selected,
                onSecondaryContainer = p.text,
                tertiary = p.warning,
                tertiaryContainer = p.warning.copy(alpha = 0.12f).compositeOver(p.surface),
                onTertiaryContainer = p.text,
                errorContainer = p.error.copy(alpha = 0.12f).compositeOver(p.surface),
                onErrorContainer = p.text,
                inverseSurface = p.text,
                inverseOnSurface = p.background,
            ),
            typography = type.copy(
                headlineSmall = type.headlineLarge,
                titleSmall = type.titleMedium,
                bodySmall = type.labelSmall,
            ),
            content = content,
        )
    }
}
