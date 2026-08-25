package church.wdf.nosipho.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import church.wdf.nosipho.R
import church.wdf.nosipho.ui.theme.WdfColors
import church.wdf.nosipho.ui.theme.WdfTextStyles

/** The World Development Fund globe, at header size. */
@Composable
fun BrandMark(size: Int = 42, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(if (size > 96) R.drawable.wdf_mark else R.drawable.wdf_mark_192),
        contentDescription = null,
        modifier = modifier.size(size.dp),
    )
}

/** Full lockup: globe plus the organisation's name. */
@Composable
fun BrandLogo(width: Int = 260, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.wdf_logo),
        contentDescription = "World Development Fund",
        modifier = modifier.width(width.dp),
    )
}

/** Compact lockup for page headers: globe + product name. */
@Composable
fun Brand(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BrandMark()
        Text(text = "WDF Live", style = WdfTextStyles.BrandName, color = WdfColors.Ink)
    }
}
