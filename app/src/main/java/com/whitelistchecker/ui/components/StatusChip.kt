package com.whitelistchecker.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

enum class StatusTone {
    SUCCESS,
    WARNING,
    ERROR,
    NEUTRAL,
}

@Composable
fun StatusChip(
    text: String,
    tone: StatusTone,
    modifier: Modifier = Modifier,
) {
    val palette = io.github.regstar2.designsystem.LocalRegstarPalette.current
    val accent = when (tone) {
        StatusTone.SUCCESS -> palette.success
        StatusTone.WARNING -> palette.warning
        StatusTone.ERROR -> palette.error
        StatusTone.NEUTRAL -> palette.textSecondary
    }
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = accent.copy(alpha = 0.12f),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = palette.text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}
