package lk.motormila.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/**
 * Corner scale, v3 — the website's four steps (web `--radius-control/card/sheet`):
 * 8dp tags, 10dp controls, 12dp rows, 16dp cards, 24dp sheets and dialogs,
 * pills fully round. The old 24–32dp "liquid glass" corners read soft and
 * decorative next to the site's tighter geometry.
 */
object MmShapes {
    val xs = RoundedCornerShape(8.dp)    // tags, tiny chips, chart tooltips
    val sm = RoundedCornerShape(10.dp)   // inputs, inner tiles, image thumbs
    val md = RoundedCornerShape(12.dp)   // list rows, compact cards
    val lg = RoundedCornerShape(16.dp)   // standard card
    val xl = RoundedCornerShape(24.dp)   // hero media / dialogs
    val sheet = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    val pill = RoundedCornerShape(percent = 50)
}
