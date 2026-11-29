package lk.motormila.app.ui.pulse

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import lk.motormila.app.R
import lk.motormila.app.ui.common.MmScreen
import lk.motormila.app.ui.components.MmButton
import lk.motormila.app.ui.components.MmButtonStyle
import lk.motormila.app.ui.kit.MmCompactHero
import lk.motormila.app.ui.kit.MmSection
import lk.motormila.app.ui.theme.MmColors
import lk.motormila.app.ui.theme.MmSpacing
import lk.motormila.app.ui.theme.MmType

@Composable
fun OfficialPulseDetailScreen(
    onBack: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onOpenGuide: (String) -> Unit,
    viewModel: OfficialPulseDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val signal = state.signal
    val title = stringResource(R.string.hub_pulse_detail_title)
    val gutter = Modifier.padding(horizontal = MmSpacing.gutter)

    MmScreen(title = title, onBack = onBack, largeTitle = false) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = MmSpacing.section),
        ) {
            if (signal == null || state.error != null) {
                MmCompactHero(title = title, eyebrow = stringResource(R.string.hub_pulse_title))
                if (state.isLoading) {
                    PulseLoading(gutter)
                } else {
                    PulsePaperCard(gutter) {
                        Text(
                            state.error ?: stringResource(R.string.hub_pulse_detail_missing),
                            style = MmType.current.bodyM,
                            color = MmColors.current.textPrimary,
                        )
                        MmButton(stringResource(R.string.market_v3_retry), viewModel::refresh, style = MmButtonStyle.Secondary)
                    }
                }
            } else {
                val guide = PulseGuides.match(signal.source, signal.signalType)?.let { localizedPulseGuide(it) }
                MmCompactHero(
                    title = pulseTitle(signal),
                    eyebrow = pulseSourceLine(signal),
                    body = guide?.summary,
                )
                PulseEvidence(signal, modifier = gutter, showHeading = false)
                if (guide != null) {
                    MmSection(title = stringResource(R.string.market_v3_pulse_context)) {
                        Text(guide.whyItMatters.first(), style = MmType.current.bodyM, color = MmColors.current.textSecondary)
                        MmButton(
                            text = stringResource(R.string.market_v3_pulse_open_guide),
                            onClick = { onOpenGuide(guide.key) },
                            modifier = Modifier.padding(top = MmSpacing.sm),
                            style = MmButtonStyle.Secondary,
                        )
                    }
                }
                pulseExternalUrl(signal.sourceUrl)?.let { url ->
                    MmSection(title = stringResource(R.string.market_v3_pulse_original)) {
                        MmButton(
                            text = stringResource(R.string.hub_pulse_open_source),
                            onClick = { onOpenUrl(url) },
                            style = MmButtonStyle.Ghost,
                            trailingIcon = Icons.AutoMirrored.Filled.OpenInNew,
                        )
                    }
                }
            }
        }
    }
}
