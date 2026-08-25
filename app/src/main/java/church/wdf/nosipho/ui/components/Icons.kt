package church.wdf.nosipho.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

/**
 * Solar Duotone construction: a soft body shape at low opacity (28%) with a
 * solid detail layer over it — matching web/src/ui.tsx's `.ico .dt` / `.ico .sl`.
 * Ported icon-by-icon as screens need them, rather than the whole set up front.
 */
@Composable
fun InfoIcon(modifier: Modifier = Modifier, size: Int = 24, tint: Color) {
    Canvas(modifier = modifier.size(size.dp)) {
        val r = this.size.minDimension / 2f
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        drawCircle(color = tint.copy(alpha = 0.28f), radius = r)
        val dotRadius = r * 0.12f
        drawCircle(color = tint, radius = dotRadius, center = center - Offset(0f, r * 0.42f))
        drawLine(
            color = tint,
            start = center - Offset(0f, r * 0.12f),
            end = center + Offset(0f, r * 0.42f),
            strokeWidth = dotRadius * 1.7f,
            cap = StrokeCap.Round,
        )
    }
}
