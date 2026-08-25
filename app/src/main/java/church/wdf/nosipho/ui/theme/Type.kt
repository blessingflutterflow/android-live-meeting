package church.wdf.nosipho.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp

/**
 * Type ladder scaled ~1.6x from Airbnb (web/src/styles.css). Airbnb keeps
 * display sizes modest because photography carries its pages; we have no
 * photography, so type and the accent carry it instead — and it suits a
 * congregation spanning generations reading on phones in daylight.
 *
 * System font only (Roboto on Android) — no webfont download, matching
 * the web app's own constraint for members paying per megabyte.
 */
val WdfTypography = Typography(
    headlineLarge = TextStyle(fontSize = 34.sp, fontWeight = FontWeight.Bold, letterSpacing = (-1.4).sp, lineHeight = 39.sp), // h1
    headlineMedium = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.8).sp, lineHeight = 33.sp), // h2
    headlineSmall = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.SemiBold, lineHeight = 27.sp), // h3
    titleLarge = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.SemiBold, lineHeight = 27.sp), // .mtitle
    titleMedium = TextStyle(fontSize = 19.sp, fontWeight = FontWeight.SemiBold, lineHeight = 25.sp), // brand-name-ish
    bodyLarge = TextStyle(fontSize = 19.sp, fontWeight = FontWeight.Normal, lineHeight = 29.sp), // body default
    bodyMedium = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.Normal, lineHeight = 26.sp), // .muted / .msub
    bodySmall = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Normal, lineHeight = 23.sp), // .help
    labelLarge = TextStyle(fontSize = 19.sp, fontWeight = FontWeight.SemiBold), // .btn
    labelMedium = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold), // .field label
    labelSmall = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.9.sp), // .section-label / .eyebrow
)

/**
 * One-off component styles that don't map onto a Material3 Typography slot —
 * the CSS classes with a single, specific job (the meeting-card big number,
 * the eyebrow label). Kept alongside [WdfTypography] rather than forced into it.
 */
object WdfTextStyles {
    val Mbig = TextStyle(fontSize = 46.sp, fontWeight = FontWeight.Bold, letterSpacing = (-1.6).sp, lineHeight = 48.sp)
    val MbigSm = TextStyle(fontSize = 36.sp, fontWeight = FontWeight.Bold, letterSpacing = (-1.1).sp, lineHeight = 38.sp)
    val Eyebrow = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
    val BrandName = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.4).sp)
    val ButtonCentered = TextStyle(fontSize = 19.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
}
