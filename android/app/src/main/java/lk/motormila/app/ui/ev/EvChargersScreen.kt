package lk.motormila.app.ui.ev

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import lk.motormila.app.R
import lk.motormila.app.core.format.LkrFormat
import lk.motormila.app.core.geo.SriLankaDistricts
import lk.motormila.app.ui.kit.MmCompactHero
import lk.motormila.app.ui.kit.MmHairline
import lk.motormila.app.ui.kit.MmSection
import lk.motormila.app.ui.kit.MmSectionHeader
import lk.motormila.app.ui.theme.MmColors
import lk.motormila.app.ui.theme.MmMotion
import lk.motormila.app.ui.theme.MmSpacing
import lk.motormila.app.ui.theme.MmType
import lk.motormila.app.ui.theme.rememberHaptics

@Composable
fun EvChargersScreen(
    onBack: () -> Unit,
    onOpenUrl: (String) -> Unit,
    viewModel: EvChargersViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val c = MmColors.current
    val reducedMotion = MmMotion.reduced
    val haptics = rememberHaptics()
    val activeDistrict = districtLabel(state.district)
    val radius = stringResource(R.string.hub_ev_radius_km, state.radiusKm)
    val onRadius: (Int) -> Unit = { km ->
        if (km != state.radiusKm) {
            if (!reducedMotion) haptics.tick()
            viewModel.onEvent(EvChargersUiEvent.RadiusChanged(km))
        }
    }

    EvScreenFrame(title = stringResource(R.string.market_ev_directory_title), onBack = onBack) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = MmSpacing.section),
        ) {
            item {
                MmCompactHero(
                    title = stringResource(R.string.market_ev_directory_lead),
                    accent = stringResource(R.string.market_ev_sri_lanka),
                    eyebrow = stringResource(R.string.market_ev_map_source),
                    body = stringResource(R.string.market_ev_directory_intro),
                )
                MmHairline()
            }
            item {
                MmSection(
                    title = stringResource(R.string.market_ev_search_area),
                    topPadding = MmSpacing.lg,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(MmSpacing.md)) {
                        Column(verticalArrangement = Arrangement.spacedBy(MmSpacing.sm)) {
                            Text(
                                text = stringResource(R.string.ui_alerts_district),
                                style = MmType.current.label,
                                color = c.textPrimary,
                            )
                            LazyRow(
                                modifier = Modifier.fillMaxWidth().selectableGroup(),
                                horizontalArrangement = Arrangement.spacedBy(MmSpacing.sm),
                            ) {
                                items(SriLankaDistricts.names, key = { it }) { district ->
                                    EvFilterChoice(
                                        label = districtLabel(district),
                                        selected = state.district == district,
                                        onClick = {
                                            if (district != state.district) {
                                                if (!reducedMotion) haptics.tick()
                                                viewModel.onEvent(EvChargersUiEvent.DistrictChanged(district))
                                            }
                                        },
                                    )
                                }
                            }
                        }
                        EvRadiusChoices(selectedKm = state.radiusKm, onSelect = onRadius)
                    }
                }
            }
            item {
                MmSectionHeader(
                    title = stringResource(R.string.market_ev_nearby_stations),
                    eyebrow = stringResource(R.string.market_ev_directory_eyebrow),
                    modifier = Modifier.padding(top = MmSpacing.section),
                )
                Text(
                    text = stringResource(R.string.market_ev_search_summary, activeDistrict, radius),
                    style = MmType.current.bodyS,
                    color = c.textSecondary,
                    modifier = Modifier.padding(horizontal = MmSpacing.gutter).padding(top = MmSpacing.xs, bottom = MmSpacing.md),
                )
            }
            when {
                state.isLoading -> item {
                    EvStatus(
                        title = stringResource(R.string.hub_loading),
                        modifier = Modifier.padding(horizontal = MmSpacing.gutter),
                    )
                }
                state.error != null -> item {
                    EvStatus(
                        title = stringResource(R.string.market_ev_directory_error),
                        actionLabel = stringResource(R.string.hub_retry),
                        onAction = { viewModel.onEvent(EvChargersUiEvent.Retry) },
                        modifier = Modifier.padding(horizontal = MmSpacing.gutter),
                    )
                }
                state.stations.isEmpty() -> item {
                    val nextRadius = EvRadiusOptionsKm.firstOrNull { it > state.radiusKm }
                    EvStatus(
                        title = stringResource(R.string.hub_ev_chargers_empty_title),
                        description = stringResource(R.string.market_ev_directory_empty),
                        actionLabel = nextRadius?.let {
                            val nextRadiusLabel = stringResource(R.string.hub_ev_radius_km, it)
                            stringResource(R.string.market_ev_widen, nextRadiusLabel)
                        },
                        onAction = nextRadius?.let { { onRadius(it) } },
                        modifier = Modifier.padding(horizontal = MmSpacing.gutter),
                    )
                }
                else -> {
                    item {
                        val count = state.stations.size
                        Text(
                            text = pluralStringResource(R.plurals.market_ev_station_count, count, LkrFormat.count(count)),
                            style = MmType.current.labelS,
                            color = c.textSecondary,
                            modifier = Modifier.padding(horizontal = MmSpacing.gutter).padding(bottom = MmSpacing.sm),
                        )
                        MmHairline(Modifier.padding(horizontal = MmSpacing.gutter))
                    }
                    items(state.stations) { station ->
                        Column(Modifier.padding(horizontal = MmSpacing.gutter)) {
                            EvStationRow(station, onOpenUrl)
                            MmHairline()
                        }
                    }
                }
            }
            item {
                Text(
                    text = stringResource(R.string.market_ev_attribution),
                    style = MmType.current.caption,
                    color = c.textSecondary,
                    modifier = Modifier.padding(horizontal = MmSpacing.gutter).padding(top = MmSpacing.lg),
                )
            }
        }
    }
}

@Composable
private fun districtLabel(name: String): String {
    val res = when (name) {
        "Colombo" -> R.string.market_ev_district_colombo
        "Gampaha" -> R.string.market_ev_district_gampaha
        "Kalutara" -> R.string.market_ev_district_kalutara
        "Kandy" -> R.string.market_ev_district_kandy
        "Matale" -> R.string.market_ev_district_matale
        "Nuwara Eliya" -> R.string.market_ev_district_nuwara_eliya
        "Galle" -> R.string.market_ev_district_galle
        "Matara" -> R.string.market_ev_district_matara
        "Hambantota" -> R.string.market_ev_district_hambantota
        "Jaffna" -> R.string.market_ev_district_jaffna
        "Kilinochchi" -> R.string.market_ev_district_kilinochchi
        "Mannar" -> R.string.market_ev_district_mannar
        "Mullaitivu" -> R.string.market_ev_district_mullaitivu
        "Vavuniya" -> R.string.market_ev_district_vavuniya
        "Batticaloa" -> R.string.market_ev_district_batticaloa
        "Ampara" -> R.string.market_ev_district_ampara
        "Trincomalee" -> R.string.market_ev_district_trincomalee
        "Kurunegala" -> R.string.market_ev_district_kurunegala
        "Puttalam" -> R.string.market_ev_district_puttalam
        "Anuradhapura" -> R.string.market_ev_district_anuradhapura
        "Polonnaruwa" -> R.string.market_ev_district_polonnaruwa
        "Badulla" -> R.string.market_ev_district_badulla
        "Monaragala" -> R.string.market_ev_district_monaragala
        "Ratnapura" -> R.string.market_ev_district_ratnapura
        "Kegalle" -> R.string.market_ev_district_kegalle
        else -> return name
    }
    return stringResource(res)
}
