package de.pianoflow.ui.theme

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Light = lightColorScheme(
    primary = Color(0xFF2F5BEA), onPrimary = Color.White,
    secondary = Color(0xFF5B6B8C), background = Color(0xFFF7F8FB), surface = Color.White,
    surfaceVariant = Color(0xFFE9EDF5),
)
private val Dark = darkColorScheme(
    primary = Color(0xFF8FA9FF), onPrimary = Color(0xFF0B1B4D),
    secondary = Color(0xFFA9B4CC), background = Color(0xFF101319), surface = Color(0xFF181C24),
    surfaceVariant = Color(0xFF252B36),
)

@Composable
fun PianoFlowTheme(dark: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (dark) Dark else Light, content = content)
}
