package ai.ashna.tqrespec.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color

/** Dark-first TQ gold/bronze palette inspired by Titan Quest's UI. */
object TqColors {
    val Gold = Color(0xFFC8A24A)
    val Bronze = Color(0xFFB08D57)
    val DarkBackground = Color(0xFF121212)
    val DarkSurface = Color(0xFF1E1B16)
    val DarkSurfaceVariant = Color(0xFF2A261E)
    val DarkOnSurface = Color(0xFFE8E2D0)
    val Amber = Color(0xFFE0B252)
    val Sand = Color(0xFFD7C9A7)
    val ErrorRed = Color(0xFFCF6679)
}

/** Dark-only color scheme (the app is dark-themed by design). */
val TqDarkColorScheme: ColorScheme = darkColorScheme(
    primary = TqColors.Gold,
    onPrimary = Color(0xFF1E1B16),
    primaryContainer = TqColors.DarkSurfaceVariant,
    onPrimaryContainer = TqColors.Amber,
    secondary = TqColors.Bronze,
    onSecondary = Color(0xFF1E1B16),
    secondaryContainer = Color(0xFF3A3226),
    onSecondaryContainer = TqColors.Sand,
    tertiary = TqColors.Amber,
    onTertiary = Color(0xFF1E1B16),
    background = TqColors.DarkBackground,
    onBackground = TqColors.DarkOnSurface,
    surface = TqColors.DarkSurface,
    onSurface = TqColors.DarkOnSurface,
    surfaceVariant = TqColors.DarkSurfaceVariant,
    onSurfaceVariant = Color(0xFFB5AC99),
    error = TqColors.ErrorRed,
    onError = Color(0xFF121212),
    errorContainer = Color(0xFFB00020),
    onErrorContainer = Color(0xFFFCE4EC)
)
