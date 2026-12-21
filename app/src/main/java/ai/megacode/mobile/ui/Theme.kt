package ai.megacode.mobile.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val MegaCodeColors = darkColorScheme(
    primary = Color(0xFF7CDA7A),
    onPrimary = Color(0xFF06210A),
    secondary = Color(0xFF7DD3FC),
    onSecondary = Color(0xFF06202A),
    background = Color(0xFF0B1220),
    onBackground = Color(0xFFE6EDF7),
    surface = Color(0xFF121B2E),
    onSurface = Color(0xFFE6EDF7),
    surfaceVariant = Color(0xFF19243A),
    onSurfaceVariant = Color(0xFFB7C5D8),
    outline = Color(0xFF33445F),
    error = Color(0xFFFF8A8A)
)

@Composable
fun MegaCodeTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = MegaCodeColors, content = content)
}
