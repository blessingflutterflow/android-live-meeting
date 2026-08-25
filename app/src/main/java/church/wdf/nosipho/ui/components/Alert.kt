package church.wdf.nosipho.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import church.wdf.nosipho.ui.theme.WdfColors
import church.wdf.nosipho.ui.theme.WdfShapes

/** .alert / .alert-info from styles.css. */
@Composable
fun AlertBanner(message: String, modifier: Modifier = Modifier, info: Boolean = false) {
    val borderColor = if (info) WdfColors.Primary else WdfColors.Error
    val bg = if (info) WdfColors.PrimarySoft else WdfColors.Canvas
    val iconTint = if (info) WdfColors.Primary else WdfColors.Error

    Row(
        modifier = modifier
            .fillMaxWidth()
            .border(BorderStroke(2.dp, borderColor), WdfShapes.Button)
            .background(bg, WdfShapes.Button)
            .padding(horizontal = 17.dp, vertical = 15.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        InfoIcon(size = 24, tint = iconTint)
        Text(message, style = MaterialTheme.typography.bodyMedium, color = WdfColors.Ink)
    }
}
