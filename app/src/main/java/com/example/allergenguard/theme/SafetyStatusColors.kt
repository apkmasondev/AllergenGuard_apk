package com.example.allergenguard.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.example.allergenguard.domain.model.SafetyStatus

data class StatusColors(val container: Color, val content: Color)

@Composable
fun SafetyStatus.colors(): StatusColors = when (this) {
    SafetyStatus.DANGER -> StatusColors(
        MaterialTheme.colorScheme.errorContainer,
        MaterialTheme.colorScheme.onErrorContainer
    )
    // Jedyny status bez odpowiednika w rolach Material, więc para kolorów jest
    // dobierana ręcznie — ale zależnie od motywu, a nie zapisana na sztywno.
    SafetyStatus.WARNING -> if (isDarkScheme()) {
        StatusColors(WarningContainerDark, OnWarningContainerDark)
    } else {
        StatusColors(WarningContainerLight, OnWarningContainerLight)
    }
    SafetyStatus.SAFE -> StatusColors(
        MaterialTheme.colorScheme.primaryContainer,
        MaterialTheme.colorScheme.onPrimaryContainer
    )
    SafetyStatus.UNKNOWN -> StatusColors(
        MaterialTheme.colorScheme.surfaceVariant,
        MaterialTheme.colorScheme.onSurfaceVariant
    )
}

/**
 * Motyw jest rozpoznawany po jasności tła, a nie po [isSystemInDarkTheme], bo
 * `AllergenGuardTheme` przyjmuje `darkTheme` jako parametr i może się rozjechać
 * z ustawieniem systemowym (np. w podglądach Compose i testach).
 */
@Composable
private fun isDarkScheme(): Boolean = MaterialTheme.colorScheme.surface.luminance() < 0.5f
