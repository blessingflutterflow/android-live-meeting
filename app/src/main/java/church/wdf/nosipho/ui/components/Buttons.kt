package church.wdf.nosipho.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Button
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import church.wdf.nosipho.ui.theme.WdfColors
import church.wdf.nosipho.ui.theme.WdfShapes
import church.wdf.nosipho.ui.theme.WdfTextStyles

enum class WdfButtonVariant { Primary, Outline, Quiet, Danger }

/** .btn / .btn-primary / .btn-outline / .btn-quiet / .btn-danger from styles.css. */
@Composable
fun WdfButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: WdfButtonVariant = WdfButtonVariant.Primary,
    enabled: Boolean = true,
    fullWidth: Boolean = false,
    small: Boolean = false,
) {
    val height = if (small) 48.dp else 62.dp
    val hPad = if (small) 18.dp else 28.dp
    val widthMod = if (fullWidth) modifier.fillMaxWidth() else modifier
    val colors = when (variant) {
        WdfButtonVariant.Primary -> ButtonDefaults.buttonColors(
            containerColor = WdfColors.Primary,
            contentColor = WdfColors.OnPrimary,
            disabledContainerColor = WdfColors.Primary.copy(alpha = 0.5f),
            disabledContentColor = WdfColors.OnPrimary.copy(alpha = 0.5f),
        )
        WdfButtonVariant.Danger -> ButtonDefaults.buttonColors(
            containerColor = WdfColors.Canvas,
            contentColor = WdfColors.Error,
        )
        else -> ButtonDefaults.buttonColors(containerColor = Color.Transparent)
    }

    when (variant) {
        WdfButtonVariant.Primary, WdfButtonVariant.Danger -> {
            Button(
                onClick = onClick,
                enabled = enabled,
                shape = WdfShapes.Button,
                colors = colors,
                border = if (variant == WdfButtonVariant.Danger) BorderStroke(1.dp, WdfColors.PrimaryTint) else null,
                contentPadding = PaddingValues(horizontal = hPad),
                modifier = widthMod.height(height),
            ) { Text(text, style = WdfTextStyles.ButtonCentered.copy(fontSize = if (small) 16.sp else WdfTextStyles.ButtonCentered.fontSize)) }
        }
        WdfButtonVariant.Outline -> {
            OutlinedButton(
                onClick = onClick,
                enabled = enabled,
                shape = WdfShapes.Button,
                border = BorderStroke(1.dp, WdfColors.Ink),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = WdfColors.Ink),
                contentPadding = PaddingValues(horizontal = hPad),
                modifier = widthMod.height(height),
            ) { Text(text, style = WdfTextStyles.ButtonCentered) }
        }
        WdfButtonVariant.Quiet -> {
            OutlinedButton(
                onClick = onClick,
                enabled = enabled,
                shape = WdfShapes.Button,
                border = BorderStroke(1.dp, WdfColors.Hairline),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = WdfColors.Muted,
                    disabledContentColor = WdfColors.Muted,
                ),
                contentPadding = PaddingValues(horizontal = hPad),
                modifier = widthMod.height(height),
            ) { Text(text, style = WdfTextStyles.ButtonCentered) }
        }
    }
}

/** .link-btn — underlined text-only button used for mode switches. */
@Composable
fun WdfLinkButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    TextButton(onClick = onClick, contentPadding = PaddingValues(0.dp), modifier = modifier) {
        Text(text, color = WdfColors.Ink, textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline)
    }
}
