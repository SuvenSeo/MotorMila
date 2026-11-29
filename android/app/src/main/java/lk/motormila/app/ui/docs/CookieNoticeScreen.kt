package lk.motormila.app.ui.docs

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import lk.motormila.app.R
import lk.motormila.app.core.SupportContact
import lk.motormila.app.ui.kit.MmSection
import lk.motormila.app.ui.theme.MmColors
import lk.motormila.app.ui.theme.MmShapes
import lk.motormila.app.ui.theme.MmSpacing
import lk.motormila.app.ui.theme.MmType

/**
 * `/cookies` — the cookie notice, carried over from
 * `src/pages/CookieNotice.tsx` word for word. Each stored item is one card,
 * as the web page renders it on phones: a four-column table would be cut off
 * behind a sideways scroll on a phone.
 */
@Composable
fun CookieNoticeScreen(
    onBack: () -> Unit,
    onOpenPrivacy: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val items = remember {
        listOf(
            CookieItem(
                name = R.string.cookie_item_session_name,
                kind = R.string.cookie_item_session_kind,
                purpose = R.string.cookie_item_session_purpose,
                lasts = R.string.cookie_item_session_lasts,
            ),
            CookieItem(
                name = R.string.cookie_item_auth_name,
                kind = R.string.cookie_item_auth_kind,
                purpose = R.string.cookie_item_auth_purpose,
                lasts = R.string.cookie_item_auth_lasts,
            ),
            CookieItem(
                name = R.string.cookie_item_prefs_name,
                kind = R.string.cookie_item_prefs_kind,
                purpose = R.string.cookie_item_prefs_purpose,
                lasts = R.string.cookie_item_prefs_lasts,
            ),
            CookieItem(
                name = R.string.cookie_item_analytics_name,
                kind = R.string.cookie_item_analytics_kind,
                purpose = R.string.cookie_item_analytics_purpose,
                lasts = R.string.cookie_item_analytics_lasts,
            ),
        )
    }

    MmProsePage(
        screenTitle = stringResource(R.string.cookie_screen_title),
        title = stringResource(R.string.cookie_title),
        eyebrow = stringResource(R.string.cookie_eyebrow),
        body = stringResource(R.string.cookie_body),
        onBack = onBack,
        updated = stringResource(R.string.cookie_updated),
    ) {
        item(key = "what") {
            MmSection(title = stringResource(R.string.cookie_what_title), topPadding = MmSpacing.md) {
                Column(verticalArrangement = Arrangement.spacedBy(MmSpacing.md)) {
                    MmProse(listOf(stringResource(R.string.cookie_what_p1)))
                    items.forEach { item ->
                        CookieItemCard(
                            name = stringResource(item.name),
                            kind = stringResource(item.kind),
                            purpose = stringResource(item.purpose),
                            lasts = stringResource(item.lasts),
                        )
                    }
                }
            }
        }
        item(key = "choices") {
            MmSection(title = stringResource(R.string.cookie_choices_title), topPadding = MmSpacing.md) {
                Column(verticalArrangement = Arrangement.spacedBy(MmSpacing.md)) {
                    MmProse(
                        listOf(
                            stringResource(R.string.cookie_choices_p1),
                            stringResource(R.string.cookie_choices_p2),
                        ),
                    )
                    if (onOpenPrivacy != null) {
                        MmLinkRow(stringResource(R.string.cookie_privacy_link), onOpenPrivacy)
                    }
                    MmLinkRow(
                        label = SupportContact.EMAIL,
                        onClick = { openMail(context, SupportContact.EMAIL) },
                        trailing = null,
                    )
                }
            }
        }
    }
}

private data class CookieItem(
    val name: Int,
    val kind: Int,
    val purpose: Int,
    val lasts: Int,
)

@Composable
private fun CookieItemCard(name: String, kind: String, purpose: String, lasts: String) {
    val c = MmColors.current
    Column(
        Modifier
            .fillMaxWidth()
            .clip(MmShapes.md)
            .background(c.surfaceRaised)
            .border(1.dp, c.outline, MmShapes.md)
            .padding(MmSpacing.cardPadding),
    ) {
        Text(name, style = MmType.current.label, color = c.textPrimary)
        Spacer(Modifier.height(2.dp))
        Text(kind, style = MmType.current.caption, color = c.textTertiary)
        Spacer(Modifier.height(MmSpacing.sm))
        Text(purpose, style = MmType.current.bodyS, color = c.textSecondary)
        Spacer(Modifier.height(4.dp))
        Text(lasts, style = MmType.current.caption, color = c.textTertiary)
    }
}

/** Opens the device's mail app on the support address; no in-app mail client exists. */
internal fun openMail(context: Context, email: String) {
    runCatching { context.startActivity(Intent(Intent.ACTION_SENDTO, android.net.Uri.parse("mailto:$email"))) }
}
