package lk.motormila.app.ui.trust

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import lk.motormila.app.R
import lk.motormila.app.core.SupportContact
import lk.motormila.app.ui.docs.MmBoldParagraph
import lk.motormila.app.ui.docs.MmBulletList
import lk.motormila.app.ui.docs.MmCodeBox
import lk.motormila.app.ui.docs.MmLinkRow
import lk.motormila.app.ui.docs.MmProse
import lk.motormila.app.ui.docs.MmProsePage
import lk.motormila.app.ui.docs.openMail
import lk.motormila.app.ui.kit.MmSection
import lk.motormila.app.ui.theme.MmSpacing

/** The user agent MotorMilaBot sends on every request (web `src/pages/BotInfo.tsx`). */
private const val USER_AGENT = "MotorMilaBot/1.0 (+https://motormila.pages.dev/bot)"

/**
 * `/bot` — what the MotorMilaBot crawler reads, how it behaves, and how a site
 * owner opts out. Port of `src/pages/BotInfo.tsx`; the contact address opens
 * the device's mail app rather than a web page.
 */
@Composable
fun BotInfoScreen(
    onBack: () -> Unit,
    onOpenRemoval: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    MmProsePage(
        screenTitle = stringResource(R.string.bot_screen_title),
        title = stringResource(R.string.bot_title),
        eyebrow = stringResource(R.string.bot_eyebrow),
        body = stringResource(R.string.bot_body),
        onBack = onBack,
        updated = stringResource(R.string.bot_updated),
    ) {
        item(key = "what") {
            MmSection(title = stringResource(R.string.bot_what_title), topPadding = MmSpacing.md) {
                Column(verticalArrangement = Arrangement.spacedBy(MmSpacing.md)) {
                    MmBoldParagraph(stringResource(R.string.bot_what_p1))
                    MmCodeBox(USER_AGENT)
                    MmProse(listOf(stringResource(R.string.bot_what_p2, SupportContact.EMAIL)))
                    MmLinkRow(
                        label = SupportContact.EMAIL,
                        onClick = { openMail(context, SupportContact.EMAIL) },
                        trailing = null,
                    )
                }
            }
        }

        item(key = "collects") {
            MmSection(title = stringResource(R.string.bot_collect_title), topPadding = MmSpacing.md) {
                Column(verticalArrangement = Arrangement.spacedBy(MmSpacing.md)) {
                    MmProse(listOf(stringResource(R.string.bot_collect_p1)))
                    MmBoldParagraph(stringResource(R.string.bot_collect_p2))
                }
            }
        }

        item(key = "polite") {
            MmSection(title = stringResource(R.string.bot_polite_title), topPadding = MmSpacing.md) {
                MmBulletList(
                    listOf(
                        stringResource(R.string.bot_polite_b1),
                        stringResource(R.string.bot_polite_b2),
                        stringResource(R.string.bot_polite_b3),
                        stringResource(R.string.bot_polite_b4),
                    ),
                )
            }
        }

        item(key = "optout") {
            MmSection(title = stringResource(R.string.bot_optout_title), topPadding = MmSpacing.md) {
                Column(verticalArrangement = Arrangement.spacedBy(MmSpacing.sm)) {
                    MmProse(listOf(stringResource(R.string.bot_optout_p, SupportContact.EMAIL)))
                    if (onOpenRemoval != null) {
                        MmLinkRow(stringResource(R.string.bot_optout_link), onOpenRemoval)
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
