package lk.motormila.app.ui.ev

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import lk.motormila.app.R
import lk.motormila.app.core.format.LkrFormat
import lk.motormila.app.domain.model.EvStats
import lk.motormila.app.domain.model.FuelMixBucket
import lk.motormila.app.ui.components.MmButton
import lk.motormila.app.ui.components.MmButtonStyle
import lk.motormila.app.ui.kit.MmCompactHero
import lk.motormila.app.ui.kit.MmHairline
import lk.motormila.app.ui.kit.MmResultPanel
import lk.motormila.app.ui.kit.MmResultRow
import lk.motormila.app.ui.kit.MmSection
import lk.motormila.app.ui.kit.MmSurfaceBand
import lk.motormila.app.ui.theme.MmColors
import lk.motormila.app.ui.theme.MmMotion
import lk.motormila.app.ui.theme.MmShapes
import lk.motormila.app.ui.theme.MmSpacing
import lk.motormila.app.ui.theme.MmType
import lk.motormila.app.ui.theme.rememberHaptics

@Suppress("UNUSED_PARAMETER")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EvHubScreen(
    onBack: () -> Unit,
    onSearchModels: (query: String) -> Unit,
    onOpenListing: (Int) -> Unit,
    onChargersClick: () -> Unit = {},
    viewModel: EvHubViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val refresh = { viewModel.onEvent(EvHubUiEvent.Refresh) }
    val reducedMotion = MmMotion.reduced
    val haptics = rememberHaptics()
    val c = MmColors.current
    val pullState = rememberPullToRefreshState()
    val readyToRefresh by remember(pullState) { derivedStateOf { pullState.distanceFraction >= 1f } }

    EvScreenFrame(
        title = stringResource(R.string.hub_ev_title),
        onBack = onBack,
        onRefresh = refresh,
        refreshing = state.isRefreshing,
    ) {
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = refresh,
            modifier = Modifier.fillMaxSize(),
            state = pullState,
            indicator = {
                if (readyToRefresh || state.isRefreshing) {
                    Text(
                        text = stringResource(if (state.isRefreshing) R.string.hub_loading else R.string.market_ev_release_refresh),
                        modifier = Modifier.align(Alignment.TopCenter)
                            .padding(MmSpacing.sm)
                            .background(c.surfaceRaised, MmShapes.sm)
                            .border(1.dp, c.outline, MmShapes.sm)
                            .padding(horizontal = MmSpacing.md, vertical = MmSpacing.sm),
                        style = MmType.current.labelS,
                        color = c.textPrimary,
                    )
                }
            },
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = MmSpacing.section),
            ) {
                item {
                    MmCompactHero(
                        title = stringResource(R.string.market_ev_hub_lead),
                        accent = stringResource(R.string.market_ev_sri_lanka),
                        eyebrow = stringResource(R.string.hub_ev_eyebrow),
                        body = stringResource(R.string.hub_ev_description),
                    ) {
                        MmButton(
                            text = stringResource(R.string.market_ev_find_chargers),
                            onClick = onChargersClick,
                            style = MmButtonStyle.Secondary,
                            leadingIcon = Icons.Filled.Bolt,
                            haptic = !reducedMotion,
                        )
                    }
                    MmHairline()
                }
                item { EvChargingCost(state) }
                if (state.offline) {
                    item {
                        Text(
                            text = stringResource(R.string.market_ev_offline),
                            modifier = Modifier.padding(horizontal = MmSpacing.gutter).padding(top = MmSpacing.lg),
                            style = MmType.current.bodyS,
                            color = c.textSecondary,
                        )
                    }
                }
                val market = state.ev
                val hasMarketData = market != null || state.chargers.isNotEmpty() || state.fuelMix.isNotEmpty()
                when {
                    state.isLoading || (state.isRefreshing && !hasMarketData) -> item {
                        EvStatus(
                            title = stringResource(R.string.hub_loading),
                            modifier = Modifier.padding(horizontal = MmSpacing.gutter).padding(top = MmSpacing.section),
                        )
                    }
                    state.error != null -> item {
                        EvStatus(
                            title = stringResource(R.string.hub_ev_error_title),
                            actionLabel = stringResource(R.string.hub_retry),
                            onAction = refresh,
                            onDismiss = if (hasMarketData) {
                                { viewModel.onEvent(EvHubUiEvent.DismissError) }
                            } else {
                                null
                            },
                            modifier = Modifier.padding(horizontal = MmSpacing.gutter).padding(top = MmSpacing.section),
                        )
                    }
                    market == null || market.count <= 0 -> item {
                        EvStatus(
                            title = stringResource(R.string.market_ev_inventory_empty_title),
                            description = stringResource(R.string.market_ev_inventory_empty_body),
                            actionLabel = stringResource(R.string.hub_retry),
                            onAction = refresh,
                            modifier = Modifier.padding(horizontal = MmSpacing.gutter).padding(top = MmSpacing.section),
                        )
                    }
                }
                if (market != null && market.count > 0) {
                    item { EvMarketSnapshot(market) }
                }
                if (state.fuelMix.isNotEmpty()) {
                    item { EvFuelMix(state.fuelMix) }
                }
                if (state.visibleModels.isNotEmpty()) {
                    item {
                        EvTopModels(state.visibleModels, showUpgrade = !state.unlocked) { model ->
                            if (!reducedMotion) haptics.tick()
                            onSearchModels(model)
                        }
                    }
                }
                item { EvDecisionModules() }
                item { EvOwnershipGuidelines() }
                item {
                    MmSection(
                        title = stringResource(R.string.hub_ev_chargers_title),
                        eyebrow = stringResource(R.string.market_ev_map_source),
                        description = stringResource(R.string.market_ev_nearby_location),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(MmSpacing.sm)) {
                            EvRadiusChoices(selectedKm = state.chargerRadiusKm) { km ->
                                if (km != state.chargerRadiusKm) {
                                    if (!reducedMotion) haptics.tick()
                                    viewModel.onEvent(EvHubUiEvent.ChargerRadiusChanged(km))
                                }
                            }
                            if (state.chargers.isNotEmpty()) {
                                Column {
                                    MmHairline()
                                    state.chargers.forEach { station ->
                                        EvStationRow(station)
                                        MmHairline()
                                    }
                                }
                            } else if (!state.isLoading && !state.isRefreshing && state.error == null) {
                                Text(
                                    text = stringResource(R.string.hub_ev_chargers_empty_body),
                                    style = MmType.current.bodyS,
                                    color = c.textSecondary,
                                )
                            }
                            MmButton(
                                text = stringResource(R.string.market_ev_open_directory),
                                onClick = onChargersClick,
                                style = MmButtonStyle.Secondary,
                                haptic = !reducedMotion,
                            )
                        }
                    }
                }
                item {
                    MmButton(
                        text = stringResource(R.string.hub_ev_browse_cta),
                        onClick = { onSearchModels("electric") },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = MmSpacing.gutter).padding(top = MmSpacing.section),
                        leadingIcon = Icons.Filled.Search,
                        haptic = !reducedMotion,
                    )
                }
            }
        }
    }
}

@Composable
private fun EvChargingCost(state: EvHubUiState) {
    val evMonthly = TCO_EV_PER_KM_LKR.toDouble() * TCO_KM_PER_YEAR / 12
    val petrolMonthly = TCO_PETROL_PER_KM_LKR.toDouble() * TCO_KM_PER_YEAR / 12
    val evMonthlyLabel = stringResource(R.string.market_ev_lkr, LkrFormat.group(evMonthly))
    val petrolMonthlyLabel = stringResource(R.string.market_ev_lkr, LkrFormat.group(petrolMonthly))
    val annualSavings = stringResource(R.string.market_ev_lkr, LkrFormat.group(state.annualFuelSavingLkr))
    val evPerKm = stringResource(R.string.hub_ev_tco_per_km, TCO_EV_PER_KM_LKR)
    val petrolPerKm = stringResource(R.string.hub_ev_tco_per_km, TCO_PETROL_PER_KM_LKR)
    val payback = state.paybackYears
    val rows = listOf(
        MmResultRow(stringResource(R.string.market_ev_off_peak), evPerKm),
        MmResultRow(stringResource(R.string.hub_ev_tco_petrol_label), petrolPerKm),
        MmResultRow(stringResource(R.string.market_ev_petrol_month), petrolMonthlyLabel),
        MmResultRow(stringResource(R.string.hub_ev_tco_savings_label), annualSavings, emphasis = true),
    ) + if (payback != null) {
        listOf(
            MmResultRow(
                label = stringResource(R.string.hub_ev_tco_payback_label),
                value = stringResource(R.string.hub_ev_tco_payback_value, payback),
                hint = stringResource(R.string.hub_ev_tco_payback_note),
            ),
        )
    } else {
        emptyList()
    }
    MmSection(
        title = stringResource(R.string.market_ev_charging_cost),
        eyebrow = stringResource(R.string.market_ev_running_costs),
        topPadding = MmSpacing.lg,
    ) {
        MmResultPanel(
            value = evMonthlyLabel,
            label = stringResource(R.string.market_ev_charging_month),
            caption = stringResource(R.string.market_ev_annual_mileage, LkrFormat.count(TCO_KM_PER_YEAR)),
            rows = rows,
            footnote = stringResource(R.string.hub_ev_tco_disclaimer),
        )
    }
}

@Composable
private fun EvMarketSnapshot(market: EvStats) {
    MmSection(
        title = stringResource(R.string.hub_ev_live_inventory),
        eyebrow = stringResource(R.string.market_ev_snapshot),
    ) {
        MmHairline()
        EvEvidenceRow(
            title = stringResource(R.string.hub_ev_count_label),
            value = LkrFormat.count(market.count),
            hint = stringResource(R.string.hub_ev_count_note),
        )
        if (market.sharePct > 0.0) {
            MmHairline()
            EvEvidenceRow(
                title = stringResource(R.string.hub_ev_share_label),
                value = fuelShareLabel(market.sharePct),
                hint = stringResource(R.string.hub_ev_share_note),
            )
        }
        if (market.avgPriceLkr != null) {
            MmHairline()
            EvEvidenceRow(
                title = stringResource(R.string.market_ev_asking_price),
                value = LkrFormat.compact(market.avgPriceLkr),
                hint = stringResource(R.string.market_ev_asking_hint),
            )
        }
        MmHairline()
    }
}

internal fun fuelShareLabel(pct: Double?): String = when {
    pct == null -> "—"
    pct > 0.0 && pct < 1.0 -> "<1%"
    else -> "${kotlin.math.round(pct).toInt()}%"
}

@Composable
private fun EvFuelMix(mix: List<FuelMixBucket>) {
    val c = MmColors.current
    MmSection(
        title = stringResource(R.string.hub_ev_fuel_mix),
        description = stringResource(R.string.market_ev_fuel_mix_hint),
    ) {
        MmHairline()
        mix.sortedByDescending { it.pct }.forEach { bucket ->
            Row(
                Modifier.fillMaxWidth().padding(vertical = MmSpacing.sm),
                horizontalArrangement = Arrangement.spacedBy(MmSpacing.sm),
            ) {
                Text(
                    text = bucket.fuelType,
                    modifier = Modifier.weight(1f),
                    style = MmType.current.bodyM,
                    color = c.textPrimary,
                )
                Text(fuelShareLabel(bucket.pct), style = MmType.current.numeric, color = c.textPrimary)
            }
            MmHairline()
        }
    }
}

@Composable
private fun EvTopModels(models: List<String>, showUpgrade: Boolean, onSearchModels: (String) -> Unit) {
    val c = MmColors.current
    MmSection(
        title = stringResource(R.string.hub_ev_top_models),
        eyebrow = stringResource(R.string.hub_ev_live_inventory),
    ) {
        MmHairline()
        models.forEach { model ->
            val searchLabel = stringResource(R.string.hub_ev_search_model, model)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = MmSpacing.touch)
                    .clickable(role = Role.Button, onClickLabel = searchLabel) { onSearchModels(model) }
                    .padding(vertical = MmSpacing.sm),
                horizontalArrangement = Arrangement.spacedBy(MmSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(model, modifier = Modifier.weight(1f), style = MmType.current.titleS, color = c.textPrimary)
                Icon(Icons.Filled.Search, contentDescription = null, tint = c.brandText, modifier = Modifier.size(MmSpacing.xl))
            }
            MmHairline()
        }
        if (showUpgrade) {
            MmSurfaceBand(Modifier.padding(top = MmSpacing.md)) {
                Text(stringResource(R.string.hub_ev_upgrade_title), style = MmType.current.titleS, color = c.textPrimary)
                Text(
                    text = stringResource(R.string.hub_ev_upgrade_body),
                    modifier = Modifier.padding(top = MmSpacing.xs),
                    style = MmType.current.bodyS,
                    color = c.textSecondary,
                )
            }
        }
    }
}

@Composable
private fun EvDecisionModules() {
    val c = MmColors.current
    val modules = listOf(
        Triple(R.string.hub_ev_module_battery_step, R.string.hub_ev_module_battery_title, R.string.hub_ev_module_battery_body),
        Triple(R.string.hub_ev_module_duty_step, R.string.hub_ev_module_duty_title, R.string.hub_ev_module_duty_body),
        Triple(R.string.hub_ev_module_charging_step, R.string.hub_ev_module_charging_title, R.string.hub_ev_module_charging_body),
    )
    MmSection(
        title = stringResource(R.string.hub_ev_modules),
        eyebrow = stringResource(R.string.market_ev_before_buying),
    ) {
        MmHairline()
        modules.forEach { (step, title, body) ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = MmSpacing.md),
                horizontalArrangement = Arrangement.spacedBy(MmSpacing.md),
            ) {
                Text(stringResource(step), style = MmType.current.numeric, color = c.brandText)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(MmSpacing.xs),
                ) {
                    Text(stringResource(title), style = MmType.current.titleS, color = c.textPrimary)
                    Text(stringResource(body), style = MmType.current.bodyS, color = c.textSecondary)
                }
            }
            MmHairline()
        }
    }
}

@Composable
private fun EvOwnershipGuidelines() {
    val checks = listOf(
        Triple(R.string.hub_ev_own_battery_label, R.string.hub_ev_own_battery_value, R.string.hub_ev_own_battery_note),
        Triple(R.string.hub_ev_own_home_label, R.string.hub_ev_own_home_value, R.string.hub_ev_own_home_note),
        Triple(R.string.hub_ev_own_resale_label, R.string.hub_ev_own_resale_value, R.string.hub_ev_own_resale_note),
    )
    MmSection(title = stringResource(R.string.hub_ev_ownership)) {
        MmHairline()
        checks.forEach { (label, value, note) ->
            EvEvidenceRow(stringResource(label), stringResource(value), stringResource(note))
            MmHairline()
        }
    }
}

@Composable
private fun EvEvidenceRow(title: String, value: String, hint: String) {
    val c = MmColors.current
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = MmSpacing.md),
        verticalArrangement = Arrangement.spacedBy(MmSpacing.xs),
    ) {
        Text(title, style = MmType.current.labelS, color = c.textSecondary)
        Text(value, style = MmType.current.priceS, color = c.textPrimary)
        Text(hint, style = MmType.current.bodyS, color = c.textSecondary)
    }
}
