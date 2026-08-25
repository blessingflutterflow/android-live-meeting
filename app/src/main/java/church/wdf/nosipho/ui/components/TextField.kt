package church.wdf.nosipho.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import church.wdf.nosipho.ui.theme.WdfColors
import church.wdf.nosipho.ui.theme.WdfShapes

/**
 * .field + input from styles.css — label above, 68dp touch target, ink focus
 * ring, error state.
 *
 * Set [isPassword] to mask the value and show an eye toggle to reveal it; the
 * field owns that visibility state so callers don't manage the transformation.
 */
@Composable
fun WdfTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    helpText: String? = null,
    isError: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    singleLine: Boolean = true,
    isPassword: Boolean = false,
) {
    var revealed by remember { mutableStateOf(false) }
    val effectiveTransformation = when {
        !isPassword -> visualTransformation
        revealed -> VisualTransformation.None
        else -> PasswordVisualTransformation()
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = WdfColors.Muted,
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = placeholder?.let { { Text(it, color = WdfColors.MutedSoft) } },
            singleLine = singleLine,
            isError = isError,
            visualTransformation = effectiveTransformation,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            trailingIcon = if (isPassword) {
                {
                    IconButton(onClick = { revealed = !revealed }) {
                        Icon(
                            imageVector = if (revealed) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = if (revealed) "Hide password" else "Show password",
                            tint = WdfColors.Muted,
                        )
                    }
                }
            } else {
                null
            },
            shape = WdfShapes.Button,
            textStyle = MaterialTheme.typography.bodyLarge,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = WdfColors.Ink,
                unfocusedBorderColor = WdfColors.Hairline,
                errorBorderColor = WdfColors.Error,
                focusedTextColor = WdfColors.Ink,
                unfocusedTextColor = WdfColors.Ink,
                focusedContainerColor = WdfColors.Canvas,
                unfocusedContainerColor = WdfColors.Canvas,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp),
        )
        if (helpText != null) {
            Text(
                text = helpText,
                style = MaterialTheme.typography.bodySmall,
                color = WdfColors.Muted,
            )
        }
    }
}
