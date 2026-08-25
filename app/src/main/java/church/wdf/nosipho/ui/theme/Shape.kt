package church.wdf.nosipho.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/** Corner radii from styles.css --r-*. Nothing interactive has a sharp edge. */
object WdfShapes {
    val Button = RoundedCornerShape(16.dp)
    val Card = RoundedCornerShape(24.dp)
    val Plate = RoundedCornerShape(20.dp)
    val Tile = RoundedCornerShape(22.dp)
    val Full = CircleShape
}
