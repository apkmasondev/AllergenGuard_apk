package com.example.allergenguard.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.allergenguard.domain.model.SafetyStatus

data class StatusColors(val container: Color, val content: Color)

@Composable
fun SafetyStatus.colors(): StatusColors = when (this) {
    SafetyStatus.DANGER -> StatusColors(
        MaterialTheme.colorScheme.errorContainer,
        MaterialTheme.colorScheme.onErrorContainer
    )
    SafetyStatus.WARNING -> StatusColors(Color(0xFFFFF3CD), Color(0xFF78350F))
    SafetyStatus.SAFE -> StatusColors(
        MaterialTheme.colorScheme.primaryContainer,
        MaterialTheme.colorScheme.onPrimaryContainer
    )
    SafetyStatus.UNKNOWN -> StatusColors(
        MaterialTheme.colorScheme.surfaceVariant,
        MaterialTheme.colorScheme.onSurfaceVariant
    )
}
