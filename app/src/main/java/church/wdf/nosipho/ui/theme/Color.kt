package church.wdf.nosipho.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * WDF Live design tokens — ported 1:1 from web/src/styles.css `:root`.
 * The web app is light-only ([color-scheme: light]); there is no dark variant.
 */
object WdfColors {
    // Brand — rationed to primary actions, the live dot, and the mark.
    val Primary = Color(0xFFCB1019)
    val PrimaryActive = Color(0xFFA50D14)
    val PrimarySoft = Color(0xFFFDF0F0)
    val PrimaryTint = Color(0xFFF6D9DA)
    val OnPrimary = Color(0xFFFFFFFF)

    val Canvas = Color(0xFFFFFFFF)
    val SurfaceSoft = Color(0xFFF7F7F7)
    val SurfaceStrong = Color(0xFFF2F2F2)

    val Hairline = Color(0xFFDDDDDD)
    val HairlineSoft = Color(0xFFEBEBEB)

    val Ink = Color(0xFF222222) // never pure black
    val Body = Color(0xFF3F3F3F)
    val Muted = Color(0xFF6A6A6A)
    val MutedSoft = Color(0xFF929292)

    // Deliberately not the brand red: if "press this" and "you got it wrong"
    // share a colour, neither reads reliably.
    val Error = Color(0xFFC13515)
}
