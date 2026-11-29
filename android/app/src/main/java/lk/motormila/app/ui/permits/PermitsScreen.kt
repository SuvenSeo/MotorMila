package lk.motormila.app.ui.permits

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import lk.motormila.app.R
import lk.motormila.app.domain.model.Permit
import lk.motormila.app.ui.common.MmScreen
import lk.motormila.app.ui.common.mn
import lk.motormila.app.ui.components.MmButton
import lk.motormila.app.ui.components.MmButtonStyle
import lk.motormila.app.ui.kit.MmCompactHero
import lk.motormila.app.ui.kit.MmDocumentToc
import lk.motormila.app.ui.kit.MmHairline
import lk.motormila.app.ui.kit.MmSection
import lk.motormila.app.ui.kit.MmTocEntry
import lk.motormila.app.ui.theme.MmColors
import lk.motormila.app.ui.theme.MmMotion
import lk.motormila.app.ui.theme.MmSpacing
import lk.motormila.app.ui.theme.MmType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PermitsScreen(
    onBack: () -> Unit,
    onOpenCalculator: () -> Unit,
    viewModel: PermitsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val reduced = MmMotion.reduced
    val title = stringResource(R.string.market_v3_permits_title)
    val headingIndex = stringResource(R.string.market_v3_permits_index)
    val headingNote = stringResource(R.string.ui_permits_indicative_prices_only)
    val headingAbout = stringResource(R.string.market_v3_permits_about)
    val headings = listOf(headingIndex, headingNote, headingAbout)
    val refresh = { viewModel.onEvent(PermitsUiEvent.Refresh) }
    val gutter = Modifier.padding(horizontal = MmSpacing.gutter)
    val colors = MmColors.current
    val type = MmType.current

    MmScreen(title = title, onBack = onBack, largeTitle = false) {
        PullToRefreshBox(isRefreshing = state.isRefreshing, onRefresh = refresh, modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                state = listState,
                contentPadding = PaddingValues(bottom = MmSpacing.section),
            ) {
                item("hero") {
                    MmCompactHero(
                        title = title,
                        eyebrow = stringResource(R.string.market_v3_permits_eyebrow),
                        body = stringResource(R.string.market_v3_permits_intro),
                    )
                }
                item("contents") {
                    MmDocumentToc(
                        title = stringResource(R.string.market_v3_permits_contents),
                        entries = headings.mapIndexed { index, heading ->
                            MmTocEntry(heading) {
                                scope.launch {
                                    val item = index + 2
                                    if (reduced) listState.scrollToItem(item) else listState.animateScrollToItem(item)
                                }
                            }
                        },
                        modifier = gutter,
                    )
                }
                item("index") {
                    MmSection(
                        title = headingIndex,
                        description = stringResource(R.string.market_v3_permits_index_source),
                    ) {
                        val error = state.error
                        when {
                            state.isLoading && state.permits.isEmpty() -> Text(
                                stringResource(R.string.hub_loading),
                                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                                style = type.bodyS,
                                color = colors.textSecondary,
                            )
                            error != null && state.permits.isEmpty() -> {
                                Text(error, style = type.bodyM, color = colors.textSecondary)
                                MmButton(
                                    stringResource(R.string.market_v3_retry),
                                    refresh,
                                    style = MmButtonStyle.Secondary,
                                    modifier = Modifier.padding(top = MmSpacing.sm),
                                )
                            }
                            state.permits.isEmpty() -> {
                                Text(stringResource(R.string.ui_permits_no_permit_data_yet), style = type.titleS, color = colors.textPrimary)
                                Text(
                                    stringResource(R.string.market_v3_permits_empty),
                                    style = type.bodyS,
                                    color = colors.textSecondary,
                                    modifier = Modifier.padding(top = MmSpacing.xs),
                                )
                            }
                            else -> {
                                Row(
                                    Modifier.fillMaxWidth().padding(bottom = MmSpacing.sm),
                                    horizontalArrangement = Arrangement.spacedBy(MmSpacing.sm),
                                    verticalAlignment = Alignment.Bottom,
                                ) {
                                    Text(
                                        stringResource(R.string.market_v3_permits_col_name),
                                        modifier = Modifier.weight(1.4f),
                                        style = type.labelS,
                                        color = colors.textSecondary,
                                    )
                                    Text(
                                        stringResource(R.string.market_v3_permits_col_price),
                                        modifier = Modifier.weight(1f),
                                        style = type.labelS,
                                        color = colors.textSecondary,
                                        textAlign = TextAlign.End,
                                    )
                                }
                                state.permits.forEach { permit ->
                                    MmHairline()
                                    PermitPriceRow(permit, modifier = Modifier.padding(vertical = MmSpacing.md))
                                }
                                MmHairline()
                            }
                        }
                    }
                }
                item("notes") {
                    MmSection(title = headingNote) {
                        Text(stringResource(R.string.market_v3_permits_disclaimer), style = type.bodyM, color = colors.textSecondary)
                    }
                }
                item("about") {
                    MmSection(title = headingAbout) {
                        Text(stringResource(R.string.market_v3_permits_explained), style = type.bodyM, color = colors.textSecondary)
                        Text(
                            stringResource(R.string.market_v3_permits_landed_cost),
                            modifier = Modifier.padding(top = MmSpacing.sm),
                            style = type.bodyM,
                            color = colors.textSecondary,
                        )
                        MmButton(
                            text = stringResource(R.string.market_v3_permits_calculator),
                            onClick = onOpenCalculator,
                            modifier = Modifier.padding(top = MmSpacing.md),
                            style = MmButtonStyle.Secondary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun PermitPriceRow(permit: Permit, modifier: Modifier = Modifier) {
    val colors = MmColors.current
    val type = MmType.current
    Row(
        modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(MmSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1.4f), verticalArrangement = Arrangement.spacedBy(MmSpacing.xs)) {
            Text(permitName(permit.name), style = type.label, color = colors.textPrimary)
            Text(permitTypeLabel(permit.type), style = type.bodyS, color = colors.textSecondary)
        }
        Text(
            mn(permit.marketPriceLkr),
            style = type.priceS,
            color = colors.textPrimary,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun permitName(raw: String): String = when (raw.trim().replace(Regex("\\s+"), " ").lowercase()) {
    "assembled vehicle permit (general)" -> stringResource(R.string.market_v3_permits_name_assembled_general)
    "full import permit" -> stringResource(R.string.market_v3_permits_name_full_import)
    "category i retirement permit" -> stringResource(R.string.market_v3_permits_name_retirement_cat1)
    "category ii retirement permit" -> stringResource(R.string.market_v3_permits_name_retirement_cat2)
    "category iii retirement permit" -> stringResource(R.string.market_v3_permits_name_retirement_cat3)
    "government doctor permit" -> stringResource(R.string.market_v3_permits_name_gov_doctor)
    "government mp / state officer permit" -> stringResource(R.string.market_v3_permits_name_gov_mp_state_officer)
    "special ev import permit (remittance)" -> stringResource(R.string.market_v3_permits_name_special_ev_remittance)
    "foreign employment ev permit" -> stringResource(R.string.market_v3_permits_name_foreign_employment_ev)
    else -> raw
}

@Composable
private fun permitTypeLabel(raw: String): String = when (raw.trim().lowercase()) {
    "assembled" -> stringResource(R.string.market_v3_permits_type_assembled)
    "full_import" -> stringResource(R.string.market_v3_permits_type_full_import)
    "retirement_cat1", "retirement_cat_1" -> stringResource(R.string.market_v3_permits_type_retirement_cat1)
    "retirement_cat2", "retirement_cat_2" -> stringResource(R.string.market_v3_permits_type_retirement_cat2)
    "retirement_cat3", "retirement_cat_3" -> stringResource(R.string.market_v3_permits_type_retirement_cat3)
    "duty_free" -> stringResource(R.string.market_v3_permits_type_duty_free)
    "ev" -> stringResource(R.string.market_v3_permits_type_ev)
    "general" -> stringResource(R.string.market_v3_permits_type_general)
    "" -> stringResource(R.string.market_v3_permits_type_unspecified)
    else -> PermitLabels.displayType(raw)
}
