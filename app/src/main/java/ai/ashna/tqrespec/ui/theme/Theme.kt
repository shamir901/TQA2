package ai.ashna.tqrespec.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable

/**
 * App theme: always-dark Material 3 with TQ gold/bronze accents.
 */
@Composable
fun TQRespecTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = TqDarkColorScheme,
        typography = TqTypography,
        content = content
    )
}

/** Typography tuned for the dark TQ look. */
val TqTypography = Typography()
