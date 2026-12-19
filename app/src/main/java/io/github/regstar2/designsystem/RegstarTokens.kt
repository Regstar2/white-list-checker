// GENERATED from tokens/regstar-style.json; do not edit directly.
package io.github.regstar2.designsystem

import androidx.compose.ui.graphics.Color

data class RegstarPalette(
    val background: Color,
    val surface: Color,
    val border: Color,
    val text: Color,
    val textSecondary: Color,
    val primary: Color,
    val support: Color,
    val onPrimary: Color,
    val success: Color,
    val error: Color,
    val warning: Color,
    val overlay: Color,
    val controlBorder: Color,
    val disabledSurface: Color,
    val disabledText: Color
)

object RegstarColors {
    val dark = RegstarPalette(
        background = Color(0xFF0D0D0D),
        surface = Color(0xFF191919),
        border = Color(0xFF303030),
        text = Color(0xFFF5F5F5),
        textSecondary = Color(0xFFAAAAAA),
        primary = Color(0xFF45BDB5),
        support = Color(0xFFEB7870),
        onPrimary = Color(0xFF0D0D0D),
        success = Color(0xFF6BBF80),
        error = Color(0xFFEF6464),
        warning = Color(0xFFDDB65C),
        overlay = Color(0xFF242424),
        controlBorder = Color(0xFF858585),
        disabledSurface = Color(0xFF252525),
        disabledText = Color(0xFF909090)
    )
    val light = RegstarPalette(
        background = Color(0xFFF5F7F7),
        surface = Color(0xFFFFFFFF),
        border = Color(0xFFDCE3E2),
        text = Color(0xFF172322),
        textSecondary = Color(0xFF526361),
        primary = Color(0xFF247E78),
        support = Color(0xFFB94C45),
        onPrimary = Color(0xFFFFFFFF),
        success = Color(0xFF287A43),
        error = Color(0xFFB83232),
        warning = Color(0xFF8A6418),
        overlay = Color(0xFFFFFFFF),
        controlBorder = Color(0xFF737373),
        disabledSurface = Color(0xFFE8ECEC),
        disabledText = Color(0xFF606B69)
    )
}

object RegstarMetrics {
    const val smallRadius = 4
    const val radius = 8
    const val largeRadius = 12
    const val cardPadding = 16
    const val sectionGap = 24
    const val buttonMinHeight = 48
    const val inputMinHeight = 56
    const val tabMinHeight = 48
    const val rowMinHeight = 48
    const val touchTarget = 48
    const val buttonHorizontalPadding = 16
    const val selectedOpacity = 0.12f
}

data class RegstarTypeSize(val size: Int, val lineHeight: Int, val weight: Int)
object RegstarType {
    val display = RegstarTypeSize(40, 48, 700)
    val keyMetric = RegstarTypeSize(32, 40, 700)
    val pageHeading = RegstarTypeSize(28, 36, 700)
    val sectionHeading = RegstarTypeSize(20, 28, 600)
    val cardTitle = RegstarTypeSize(16, 24, 600)
    val body = RegstarTypeSize(14, 20, 400)
    val button = RegstarTypeSize(14, 20, 500)
    val navigation = RegstarTypeSize(14, 20, 500)
    val tab = RegstarTypeSize(14, 20, 500)
    val caption = RegstarTypeSize(12, 16, 400)
    val androidBody = RegstarTypeSize(16, 24, 400)
    val androidTab = RegstarTypeSize(16, 24, 500)
}
