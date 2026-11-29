package lk.motormila.app.ui.pulse

import androidx.annotation.ArrayRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import lk.motormila.app.R
import lk.motormila.app.ui.common.MmScreen
import lk.motormila.app.ui.components.MmButton
import lk.motormila.app.ui.components.MmButtonStyle
import lk.motormila.app.ui.kit.MmCompactHero
import lk.motormila.app.ui.kit.MmMethodBlock
import lk.motormila.app.ui.kit.MmSection
import lk.motormila.app.ui.theme.MmColors
import lk.motormila.app.ui.theme.MmSpacing
import lk.motormila.app.ui.theme.MmType

@Composable
fun PulseGuideScreen(
    guideKey: String,
    onBack: () -> Unit,
    onOpenPulse: () -> Unit,
    onOpenCalculator: () -> Unit,
) {
    val guide = PulseGuides.byKey(guideKey)?.let { localizedPulseGuide(it) }
    val title = stringResource(R.string.market_v3_guide_title)
    val eyebrow = guide?.let { pulseSourceLabel(it.source) } ?: stringResource(R.string.hub_pulse_title)
    val gutter = Modifier.padding(horizontal = MmSpacing.gutter)

    MmScreen(title = title, onBack = onBack, largeTitle = false) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = MmSpacing.section),
        ) {
            MmCompactHero(
                title = guide?.title ?: stringResource(R.string.ui_pulse_guide_not_found),
                eyebrow = eyebrow,
                body = guide?.summary ?: stringResource(R.string.market_v3_guide_not_found_body),
            )
            if (guide == null) {
                MmButton(
                    text = stringResource(R.string.market_v3_guide_pulse),
                    onClick = onOpenPulse,
                    modifier = gutter,
                    style = MmButtonStyle.Secondary,
                )
                return@Column
            }

            MmSection(title = stringResource(R.string.market_v3_guide_why), topPadding = MmSpacing.sm) {
                Column(verticalArrangement = Arrangement.spacedBy(MmSpacing.md)) {
                    guide.whyItMatters.forEach { point ->
                        Text(point, style = MmType.current.bodyM, color = MmColors.current.textSecondary)
                    }
                }
            }
            MmMethodBlock(
                title = stringResource(R.string.market_v3_guide_how),
                steps = guide.howWeReadIt,
                modifier = gutter.padding(top = MmSpacing.section),
            )
            MmSection(title = stringResource(R.string.market_v3_guide_tip)) {
                Text(guide.dealerTip, style = MmType.current.bodyM, color = MmColors.current.textSecondary)
            }
            MmSection(title = stringResource(R.string.market_v3_guide_next)) {
                Column(verticalArrangement = Arrangement.spacedBy(MmSpacing.xs)) {
                    MmButton(
                        text = stringResource(R.string.market_v3_guide_pulse),
                        onClick = onOpenPulse,
                        style = MmButtonStyle.Secondary,
                    )
                    MmButton(
                        text = stringResource(R.string.market_v3_permits_calculator),
                        onClick = onOpenCalculator,
                        style = MmButtonStyle.Ghost,
                    )
                }
            }
        }
    }
}

private data class GuideCopy(
    @StringRes val title: Int,
    @StringRes val summary: Int,
    @ArrayRes val reasons: Int,
    @ArrayRes val steps: Int,
    @StringRes val tip: Int,
)

@Composable
internal fun localizedPulseGuide(guide: PulseSourceGuide): PulseSourceGuide {
    val copy = when (guide.key) {
        "dmt_registrations" -> GuideCopy(
            R.string.market_v3_guide_registrations_title,
            R.string.market_v3_guide_registrations_summary,
            R.array.market_v3_guide_registrations_why,
            R.array.market_v3_guide_registrations_how,
            R.string.market_v3_guide_registrations_tip,
        )
        "dmt_transfers" -> GuideCopy(
            R.string.market_v3_guide_transfers_title,
            R.string.market_v3_guide_transfers_summary,
            R.array.market_v3_guide_transfers_why,
            R.array.market_v3_guide_transfers_how,
            R.string.market_v3_guide_transfers_tip,
        )
        "customs_tenders" -> GuideCopy(
            R.string.market_v3_guide_tenders_title,
            R.string.market_v3_guide_tenders_summary,
            R.array.market_v3_guide_tenders_why,
            R.array.market_v3_guide_tenders_how,
            R.string.market_v3_guide_tenders_tip,
        )
        "import_parity" -> GuideCopy(
            R.string.market_v3_guide_import_parity_title,
            R.string.market_v3_guide_import_parity_summary,
            R.array.market_v3_guide_import_parity_why,
            R.array.market_v3_guide_import_parity_how,
            R.string.market_v3_guide_import_parity_tip,
        )
        else -> return guide
    }
    return guide.copy(
        title = stringResource(copy.title),
        summary = stringResource(copy.summary),
        whyItMatters = stringArrayResource(copy.reasons).asList(),
        howWeReadIt = stringArrayResource(copy.steps).asList(),
        dealerTip = stringResource(copy.tip),
    )
}
