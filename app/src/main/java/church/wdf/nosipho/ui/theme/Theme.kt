package church.wdf.nosipho.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

/**
 * The web app is light-only ([color-scheme: light] in styles.css) — there is
 * no dark palette to switch to, so this ignores system dark mode by design.
 */
private val WdfColorScheme = lightColorScheme(
    primary = WdfColors.Primary,
    onPrimary = WdfColors.OnPrimary,
    primaryContainer = WdfColors.PrimarySoft,
    onPrimaryContainer = WdfColors.Primary,
    secondary = WdfColors.Primary,
    onSecondary = WdfColors.OnPrimary,
    background = WdfColors.Canvas,
    onBackground = WdfColors.Ink,
    surface = WdfColors.Canvas,
    onSurface = WdfColors.Ink,
    surfaceVariant = WdfColors.SurfaceSoft,
    onSurfaceVariant = WdfColors.Body,
    outline = WdfColors.Hairline,
    outlineVariant = WdfColors.HairlineSoft,
    error = WdfColors.Error,
    onError = WdfColors.OnPrimary,
)

@Composable
fun WdfLiveTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = WdfColorScheme,
        typography = WdfTypography,
        content = content,
    )
}
