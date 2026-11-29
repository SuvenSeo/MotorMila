package lk.motormila.app.ui.pulse

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import lk.motormila.app.R
import lk.motormila.app.domain.model.VehicleNews
import lk.motormila.app.ui.common.MmScreen
import lk.motormila.app.ui.components.MmButton
import lk.motormila.app.ui.components.MmButtonStyle
import lk.motormila.app.ui.kit.MmCompactHero
import lk.motormila.app.ui.kit.MmDotEyebrow
import lk.motormila.app.ui.kit.MmHairline
import lk.motormila.app.ui.kit.MmReportTabs
import lk.motormila.app.ui.kit.MmSectionHeader
import lk.motormila.app.ui.permits.PermitPriceRow
import lk.motormila.app.ui.theme.MmColors
import lk.motormila.app.ui.theme.MmShapes
import lk.motormila.app.ui.theme.MmSpacing
import lk.motormila.app.ui.theme.MmType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OfficialPulseScreen(
    onBack: () -> Unit,
    onOpenUrl: (url: String) -> Unit,
    onOpenSignal: (Int) -> Unit = {},
    viewModel: OfficialPulseViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snacks = remember { SnackbarHostState() }
    val title = stringResource(R.string.hub_pulse_title)
    val sections = PulseSection.entries
    val tabLabels = listOf(
        stringResource(R.string.hub_pulse_tab_signals),
        stringResource(R.string.hub_pulse_tab_news),
        stringResource(R.string.hub_pulse_tab_permits),
    )
    val gutter = Modifier.padding(horizontal = MmSpacing.gutter)
    val noContent = state.signals.isEmpty() && state.news.isEmpty() && state.permits.isEmpty()
    val error = state.error
    val refresh = { viewModel.onEvent(OfficialPulseUiEvent.Refresh) }
    val filter: (String) -> Unit = { viewModel.onEvent(OfficialPulseUiEvent.SourceFilterChanged(it)) }

    LaunchedEffect(error, noContent) {
        if (error != null && !noContent) {
            snacks.showSnackbar(error)
            viewModel.onEvent(OfficialPulseUiEvent.DismissError)
        }
    }

    MmScreen(title = title, onBack = onBack, largeTitle = false, snackbarHostState = snacks) {
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = refresh,
            modifier = Modifier.fillMaxSize(),
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = MmSpacing.section),
                verticalArrangement = Arrangement.spacedBy(MmSpacing.cardGap),
            ) {
                item {
                    MmCompactHero(
                        title = title,
                        accent = stringResource(R.string.market_v3_pulse_accent),
                        body = stringResource(R.string.hub_pulse_description),
                    )
                    MmHairline()
                    MmReportTabs(
                        tabs = tabLabels,
                        selectedIndex = sections.indexOf(state.section),
                        onSelect = { viewModel.onEvent(OfficialPulseUiEvent.SectionChanged(sections[it])) },
                    )
                }
                if (state.offline) {
                    item {
                        Text(
                            stringResource(R.string.offline_cached_data),
                            modifier = gutter.semantics { liveRegion = LiveRegionMode.Polite },
                            style = MmType.current.bodyS,
                            color = MmColors.current.textSecondary,
                        )
                    }
                }
                when {
                    state.isLoading -> item { PulseLoading(gutter) }
                    error != null && noContent -> item {
                        PulsePaperCard(gutter) {
                            Text(stringResource(R.string.hub_pulse_error_title), style = MmType.current.titleS, color = MmColors.current.textPrimary)
                            Text(error, style = MmType.current.bodyS, color = MmColors.current.textSecondary)
                            MmButton(stringResource(R.string.market_v3_retry), refresh, style = MmButtonStyle.Secondary)
                        }
                    }
                    state.section == PulseSection.SIGNALS -> {
                        item { MmSectionHeader(title = stringResource(R.string.market_v3_pulse_recent)) }
                        if (state.sourceKeys.any { it.isNotBlank() }) {
                            item { PulseSourceFilters(state, onSelect = filter, modifier = gutter) }
                        }
                        val signals = state.visibleSignals
                        if (signals.isEmpty()) {
                            item {
                                val all = state.sourceFilter == OfficialPulseUiState.SOURCE_ALL
                                PulsePaperCard(gutter) {
                                    Text(stringResource(R.string.hub_pulse_signals_empty_title), style = MmType.current.titleS, color = MmColors.current.textPrimary)
                                    Text(
                                        stringResource(if (all) R.string.hub_pulse_signals_empty_body else R.string.hub_pulse_signals_filtered_empty),
                                        style = MmType.current.bodyS,
                                        color = MmColors.current.textSecondary,
                                    )
                                    if (!all) {
                                        MmButton(
                                            text = stringResource(R.string.hub_pulse_all_sources),
                                            onClick = { filter(OfficialPulseUiState.SOURCE_ALL) },
                                            style = MmButtonStyle.Secondary,
                                        )
                                    }
                                }
                            }
                        } else {
                            items(signals, key = { "signal-${it.id}" }) { signal ->
                                PulseEvidence(signal, modifier = gutter) {
                                    MmButton(
                                        text = stringResource(R.string.market_v3_pulse_open_signal),
                                        onClick = { onOpenSignal(signal.id) },
                                        style = MmButtonStyle.Secondary,
                                    )
                                }
                            }
                            if (!state.unlocked) item { PulseUpgradeNote(gutter) }
                        }
                    }
                    state.section == PulseSection.NEWS -> {
                        val news = state.visibleNews
                        if (news.isEmpty()) {
                            item {
                                PulseNote(
                                    title = stringResource(R.string.hub_pulse_news_empty_title),
                                    body = stringResource(R.string.hub_pulse_news_empty_body),
                                    modifier = gutter,
                                )
                            }
                        } else {
                            items(news, key = { "news-${it.id}" }) { headline -> PulseNewsCard(headline, onOpenUrl, gutter) }
                            if (!state.unlocked) item { PulseUpgradeNote(gutter) }
                        }
                    }
                    else -> {
                        if (state.permits.isEmpty()) {
                            item {
                                PulseNote(
                                    title = stringResource(R.string.hub_pulse_permits_empty_title),
                                    body = stringResource(R.string.hub_pulse_permits_empty_body),
                                    modifier = gutter,
                                )
                            }
                        } else {
                            item {
                                PulsePaperCard(gutter) {
                                    Text(stringResource(R.string.market_v3_permits_index), style = MmType.current.titleS, color = MmColors.current.textPrimary)
                                    state.permits.forEach { permit ->
                                        MmHairline()
                                        PermitPriceRow(permit)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PulseSourceFilters(
    state: OfficialPulseUiState,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MmColors.current
    val filterLabel = stringResource(R.string.hub_pulse_filter_aria)
    val sources = listOf(OfficialPulseUiState.SOURCE_ALL) + state.sourceKeys.filter { it.isNotBlank() }
    FlowRow(
        modifier = modifier.selectableGroup().semantics { contentDescription = filterLabel },
        horizontalArrangement = Arrangement.spacedBy(MmSpacing.sm),
        verticalArrangement = Arrangement.spacedBy(MmSpacing.xs),
    ) {
        sources.forEach { source ->
            val selected = state.sourceFilter.equals(source, ignoreCase = true)
            Box(
                modifier = Modifier
                    .clip(MmShapes.sm)
                    .background(if (selected) colors.textPrimary else colors.surfaceRaised)
                    .border(MmSpacing.xxs / 2, colors.outlineStrong, MmShapes.sm)
                    .selectable(selected = selected, role = Role.RadioButton, onClick = { onSelect(source) })
                    .sizeIn(minWidth = MmSpacing.touch, minHeight = MmSpacing.touch)
                    .padding(horizontal = MmSpacing.md, vertical = MmSpacing.sm),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (source == OfficialPulseUiState.SOURCE_ALL) stringResource(R.string.hub_pulse_all_sources)
                    else pulseSourceLabel(source),
                    style = MmType.current.labelS,
                    color = if (selected) colors.background else colors.textPrimary,
                )
            }
        }
    }
}

@Composable
private fun PulseNewsCard(headline: VehicleNews, onOpenUrl: (String) -> Unit, modifier: Modifier) {
    PulsePaperCard(modifier) {
        MmDotEyebrow(headline.source.ifBlank { stringResource(R.string.hub_pulse_news_source_fallback) })
        Text(headline.title, style = MmType.current.titleS, color = MmColors.current.textPrimary)
        if (headline.timeLabel.isNotBlank()) {
            Text(headline.timeLabel, style = MmType.current.bodyS, color = MmColors.current.textSecondary)
        }
        pulseExternalUrl(headline.url)?.let { url ->
            MmButton(
                stringResource(R.string.hub_pulse_open_source),
                { onOpenUrl(url) },
                style = MmButtonStyle.Secondary,
                trailingIcon = Icons.AutoMirrored.Filled.OpenInNew,
            )
        }
    }
}

@Composable
private fun PulseUpgradeNote(modifier: Modifier) {
    PulseNote(
        title = stringResource(R.string.hub_pulse_upgrade_title),
        body = stringResource(R.string.hub_pulse_upgrade_body),
        modifier = modifier,
    )
}

@Composable
internal fun PulseNote(title: String, body: String, modifier: Modifier = Modifier) {
    PulsePaperCard(modifier) {
        Text(title, style = MmType.current.titleS, color = MmColors.current.textPrimary)
        Text(body, style = MmType.current.bodyS, color = MmColors.current.textSecondary)
    }
}

@Composable
internal fun PulseLoading(modifier: Modifier = Modifier) {
    Text(
        stringResource(R.string.hub_loading),
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
        style = MmType.current.bodyS,
        color = MmColors.current.textSecondary,
    )
}
