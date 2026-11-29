package lk.motormila.app.ui.insights

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.util.Locale
import lk.motormila.app.R
import lk.motormila.app.core.format.LkrFormat
import lk.motormila.app.domain.model.Listing
import lk.motormila.app.domain.model.PriceIndex
import lk.motormila.app.ui.LocalBottomChrome
import lk.motormila.app.ui.components.MmButton
import lk.motormila.app.ui.components.MmButtonStyle
import lk.motormila.app.ui.kit.MmChartCard
import lk.motormila.app.ui.kit.MmCompactHero
import lk.motormila.app.ui.kit.MmDataTable
import lk.motormila.app.ui.kit.MmDotEyebrow
import lk.motormila.app.ui.kit.MmHairline
import lk.motormila.app.ui.kit.MmHeroArt
import lk.motormila.app.ui.kit.MmHeroSize
import lk.motormila.app.ui.kit.MmMethodBlock
import lk.motormila.app.ui.kit.MmPhotoHero
import lk.motormila.app.ui.kit.MmReportTabs
import lk.motormila.app.ui.kit.MmSection
import lk.motormila.app.ui.kit.MmStat
import lk.motormila.app.ui.kit.MmStatStrip
import lk.motormila.app.ui.kit.MmTable
import lk.motormila.app.ui.theme.MmColors
import lk.motormila.app.ui.theme.MmShapes
import lk.motormila.app.ui.theme.MmSpacing
import lk.motormila.app.ui.theme.MmType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InsightsScreen(
    onOpenPulseDetail: (signalId: String) -> Unit,
    onDrillDistrict: (district: String) -> Unit,
    onSearchModels: (query: String) -> Unit,
    onChargersClick: () -> Unit = {},
    onUpgrade: () -> Unit = {},
    initialTab: Int = 0,
    viewModel: InsightsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val live by viewModel.live.collectAsStateWithLifecycle()
    val tabs = listOf(
        stringResource(R.string.mr_trends),
        stringResource(R.string.mr_ev),
        stringResource(R.string.mr_index_eyebrow),
        stringResource(R.string.mr_districts),
        stringResource(R.string.mr_pulse),
    )
    var tab by rememberSaveable(initialTab) { mutableIntStateOf(initialTab.coerceIn(tabs.indices)) }
    val panes = rememberSaveableStateHolder()
    val colors = MmColors.current
    val refresh: () -> Unit = { viewModel.onEvent(InsightsUiEvent.Refresh) }

    Column(Modifier.fillMaxSize().background(colors.background).statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = MmSpacing.touch).padding(horizontal = MmSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.mr_insights),
                style = MmType.current.titleS,
                color = colors.textPrimary,
                modifier = Modifier.weight(1f).padding(start = MmSpacing.md),
            )
            IconButton(
                onClick = refresh,
                enabled = !state.isLoading && !state.isRefreshing,
                modifier = Modifier.size(MmSpacing.touch),
            ) {
                Icon(Icons.Filled.Refresh, stringResource(R.string.mr_refresh), tint = colors.brandText)
            }
        }
        MmReportTabs(tabs = tabs, selectedIndex = tab, onSelect = { tab = it })
        MmHairline()
        if (state.isRefreshing || state.error != null) {
            ReportNotice(
                text = stringResource(
                    when {
                        state.isRefreshing -> R.string.mr_loading
                        state.offline -> R.string.mr_offline
                        else -> R.string.mr_error
                    },
                ),
                modifier = Modifier.padding(horizontal = MmSpacing.gutter, vertical = MmSpacing.sm),
                loading = state.isRefreshing,
            )
        }
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = refresh,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            indicator = {},
        ) {
            if (state.isLoading) {
                ReportNotice(stringResource(R.string.mr_loading), Modifier.padding(MmSpacing.gutter), loading = true)
            } else {
                panes.SaveableStateProvider(tab) {
                    when (tab) {
                        0 -> TrendsTab(state, viewModel, onSearchModels)
                        1 -> EvTab(state, viewModel, onChargersClick, onSearchModels)
                        2 -> PriceIndexPane(
                            index = if (state.priceIndex.points.isEmpty() && state.priceIndex.methodology.isBlank() && state.priceIndex.segments.isEmpty()) {
                                PriceIndex(points = state.index)
                            } else {
                                state.priceIndex
                            },
                            onOpenPro = onUpgrade,
                        )
                        3 -> DistrictsTab(state, onDrillDistrict)
                        else -> PulseTab(state, live, onOpenPulseDetail)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TrendsTab(state: InsightsUiState, viewModel: InsightsViewModel, onSearchModels: (String) -> Unit) {
    val locale = reportLocale()
    val points = state.trends.sortedWith(compareBy({ it.year }, { it.month }))
    val medians = points.filter { it.medianPriceLkr?.let { price -> price.isFinite() && price > 0 } == true }
    val latest = medians.lastOrNull()
    val selectors = state.selectors
    var make by rememberSaveable { mutableStateOf(selectors.make) }
    var model by rememberSaveable { mutableStateOf(selectors.model) }
    var condition by rememberSaveable { mutableStateOf(selectors.condition) }
    var district by rememberSaveable {
        mutableStateOf(selectors.district.takeUnless { it == "All districts" }.orEmpty())
    }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = reportPadding()) {
        item {
            MmPhotoHero(
                image = MmHeroArt.colombo,
                title = stringResource(R.string.mr_trends_lead),
                accent = stringResource(R.string.mr_trends_accent),
                eyebrow = stringResource(R.string.mr_trends),
                body = stringResource(R.string.mr_trends_intro),
                size = MmHeroSize.Short,
            )
        }
        state.summary?.let { summary ->
            item {
                val snapshot = summary.lastUpdated?.take(10)?.takeIf { it.isNotBlank() }
                val source = if (snapshot == null) stringResource(R.string.mr_live_ads)
                    else stringResource(R.string.mr_live_as_of, snapshot)
                MmSection(title = stringResource(R.string.mr_market_snapshot), eyebrow = stringResource(R.string.mr_trends)) {
                    MmStatStrip(
                        listOf(
                            MmStat(stringResource(R.string.mr_live_listings), reportNumber(summary.totalListings, locale), source),
                            MmStat(
                                stringResource(R.string.mr_new_ads),
                                reportNumber(summary.listingsThisWeek, locale),
                                stringResource(R.string.mr_last_seven_days),
                            ),
                        ),
                    )
                }
            }
        }
        item {
            MmSection(title = stringResource(R.string.mr_filters), eyebrow = stringResource(R.string.mr_trends)) {
                ReportCard {
                    Row(horizontalArrangement = Arrangement.spacedBy(MmSpacing.sm)) {
                        ReportField(stringResource(R.string.mr_make), make, { make = it }, Modifier.weight(1f))
                        ReportField(stringResource(R.string.mr_model), model, { model = it }, Modifier.weight(1f))
                    }
                    ReportField(stringResource(R.string.mr_district), district, { district = it }, Modifier.fillMaxWidth())
                    ReportNote(stringResource(R.string.mr_condition))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(MmSpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(MmSpacing.sm),
                    ) {
                        listOf(
                            "Any" to R.string.mr_any,
                            "used" to R.string.mr_used,
                            "reconditioned" to R.string.mr_reconditioned,
                            "brand_new" to R.string.mr_brand_new,
                        ).forEach { (value, label) ->
                            ReportChoice(stringResource(label), condition == value) { condition = value }
                        }
                    }
                    MmButton(
                        text = stringResource(R.string.mr_apply),
                        onClick = {
                            viewModel.onEvent(InsightsUiEvent.SelectorsChanged(
                                TrendSelectors(make.trim(), model.trim(), condition, district.trim().ifBlank { "All districts" }),
                            ))
                        },
                    )
                }
            }
        }
        item {
            MmSection(
                title = stringResource(R.string.mr_trends_history),
                eyebrow = stringResource(R.string.mr_history),
                description = stringResource(R.string.mr_trends_history_note),
            ) {
                if (points.isEmpty()) {
                    ReportNote(stringResource(R.string.mr_trends_empty))
                } else {
                    MmChartCard(
                        title = stringResource(R.string.mr_median),
                        value = latest?.let { LkrFormat.compact(it.medianPriceLkr) },
                        subtitle = latest?.let {
                            stringResource(
                                R.string.mr_ads_period,
                                reportNumber(it.listingCount, locale),
                                reportMonth(it.reportPeriod(), locale),
                            )
                        },
                        table = MmTable(
                            columns = listOf(
                                stringResource(R.string.mr_month),
                                stringResource(R.string.mr_median_lkr),
                                stringResource(R.string.mr_avg_lkr),
                                stringResource(R.string.mr_ads),
                            ),
                            rows = points.map {
                                listOf(
                                    reportMonth(it.reportPeriod(), locale),
                                    reportNumber(it.medianPriceLkr, locale),
                                    reportNumber(it.avgPriceLkr, locale),
                                    reportNumber(it.listingCount, locale),
                                )
                            },
                        ),
                    ) { chart ->
                        ReportLine(
                            values = medians.mapNotNull { it.medianPriceLkr },
                            firstLabel = medians.firstOrNull()?.let { reportMonth(it.reportPeriod(), locale) }.orEmpty(),
                            lastLabel = latest?.let { reportMonth(it.reportPeriod(), locale) }.orEmpty(),
                            description = stringResource(R.string.mr_trends_chart_desc),
                            tickLabel = { LkrFormat.axis(it) },
                            modifier = chart,
                            emptyText = stringResource(R.string.mr_trends_no_median),
                        )
                    }
                }
                state.trendCoverageNote?.takeIf { it.isNotBlank() }?.let {
                    ReportNote(
                        if (locale.language == "en") it else stringResource(R.string.mr_trends_coverage),
                        Modifier.padding(top = MmSpacing.md),
                    )
                }
                MmButton(
                    text = stringResource(R.string.mr_search_ads),
                    onClick = { onSearchModels("${selectors.make} ${selectors.model}".trim()) },
                    style = MmButtonStyle.Secondary,
                    modifier = Modifier.padding(top = MmSpacing.md),
                )
            }
        }
    }
}

@Composable
private fun ReportField(label: String, value: String, onChange: (String) -> Unit, modifier: Modifier) {
    val c = MmColors.current
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        modifier = modifier.heightIn(min = MmSpacing.touch),
        label = { Text(label, style = MmType.current.labelS) },
        textStyle = MmType.current.bodyM,
        singleLine = true,
        shape = MmShapes.sm,
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = c.textPrimary,
            unfocusedTextColor = c.textPrimary,
            focusedLabelColor = c.brandText,
            unfocusedLabelColor = c.textSecondary,
            focusedBorderColor = c.brandText,
            unfocusedBorderColor = c.outlineStrong,
            cursorColor = c.brandText,
        ),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EvTab(
    state: InsightsUiState,
    viewModel: InsightsViewModel,
    onChargersClick: () -> Unit,
    onSearchModels: (String) -> Unit,
) {
    val ev = state.ev
    val locale = reportLocale()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = reportPadding()) {
        item {
            MmCompactHero(
                title = stringResource(R.string.mr_ev_lead),
                accent = stringResource(R.string.mr_ev_accent),
                eyebrow = stringResource(R.string.mr_ev),
                body = stringResource(R.string.mr_ev_intro),
            )
        }
        item {
            MmSection(title = stringResource(R.string.mr_ev_snapshot), eyebrow = stringResource(R.string.mr_ev)) {
                if (ev == null) {
                    ReportNote(stringResource(R.string.mr_ev_empty))
                } else {
                    val source = stringResource(R.string.mr_live_ads)
                    MmStatStrip(
                        listOf(
                            MmStat(stringResource(R.string.mr_ev_listings), reportNumber(ev.count, locale), source),
                            MmStat(stringResource(R.string.mr_ev_share), reportPercent(ev.sharePct, locale), source),
                        ),
                    )
                    if (ev.avgPriceLkr != null || ev.aquaMedianLkr != null) {
                        ReportCard(Modifier.padding(top = MmSpacing.md)) {
                            val basis = stringResource(R.string.mr_ads_period, reportNumber(ev.count, locale), source)
                            ev.avgPriceLkr?.takeIf { it > 0 }?.let {
                                ReportNote(stringResource(R.string.mr_ev_avg, LkrFormat.compact(it), basis))
                            }
                            ev.aquaMedianLkr?.takeIf { it > 0 }?.let {
                                ReportNote(stringResource(R.string.mr_ev_hybrid, LkrFormat.compact(it)))
                            }
                        }
                    }
                }
            }
        }
        if (!ev?.topModels.isNullOrEmpty()) {
            item {
                MmSection(title = stringResource(R.string.mr_ev_models), eyebrow = stringResource(R.string.mr_ev)) {
                    ReportCard {
                        ev?.topModels.orEmpty().forEachIndexed { index, name ->
                            if (index != 0) MmHairline()
                            ReportLink(title = name, onClick = { onSearchModels(name) })
                        }
                    }
                }
            }
        }
        if (state.fuelMix.isNotEmpty()) {
            item {
                MmSection(
                    title = stringResource(R.string.mr_fuel_mix),
                    eyebrow = stringResource(R.string.mr_ev),
                    description = stringResource(R.string.mr_fuel_note),
                ) {
                    val rows = state.fuelMix.filter { it.pct.isFinite() }
                    val labels = rows.map { reportFuelLabel(it.fuelType) }
                    MmChartCard(
                        title = stringResource(R.string.mr_fuel_share),
                        table = MmTable(
                            listOf(stringResource(R.string.mr_fuel), stringResource(R.string.mr_share), stringResource(R.string.mr_ads)),
                            rows.mapIndexed { i, bucket ->
                                listOf(labels[i], reportPercent(bucket.pct, locale), reportNumber(bucket.count, locale))
                            },
                        ),
                    ) { chart -> ReportBars(labels.zip(rows.map { it.pct }), chart, maximum = 100.0) }
                }
            }
        }
        item {
            MmSection(title = stringResource(R.string.mr_charging), eyebrow = stringResource(R.string.mr_ev)) {
                ReportCard {
                    ReportNote(stringResource(R.string.mr_charging_source))
                    ReportNote(stringResource(R.string.mr_charging_radius))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(MmSpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(MmSpacing.sm),
                    ) {
                        listOf(10, 25, 50, 100).forEach { km ->
                            ReportChoice(
                                stringResource(R.string.mr_km, reportNumber(km, locale)),
                                selected = state.chargerRadiusKm == km,
                            ) { viewModel.onEvent(InsightsUiEvent.ChargerRadiusChanged(km)) }
                        }
                    }
                    if (state.chargers.isEmpty()) {
                        ReportNote(stringResource(R.string.mr_charging_empty))
                    } else {
                        state.chargers.take(6).forEach {
                            MmHairline()
                            ReportNote(
                                if (it.endsWith(" · nearby")) stringResource(R.string.mr_nearby, it.removeSuffix(" · nearby")) else it,
                            )
                        }
                    }
                    MmButton(
                        text = stringResource(R.string.mr_charging_map),
                        onClick = onChargersClick,
                        style = MmButtonStyle.Secondary,
                    )
                }
            }
        }
        item {
            MmSection(title = stringResource(R.string.mr_ev_checks), eyebrow = stringResource(R.string.mr_ev)) {
                MmMethodBlock(
                    title = stringResource(R.string.mr_ev_checks),
                    steps = listOf(
                        stringResource(R.string.mr_ev_battery_check),
                        stringResource(R.string.mr_ev_duty_check),
                        stringResource(R.string.mr_ev_charging_check),
                    ),
                )
            }
        }
    }
}

@Composable
private fun DistrictsTab(state: InsightsUiState, onDrillDistrict: (String) -> Unit) {
    val locale = reportLocale()
    val districts = state.districts.sortedByDescending { it.count }
    val velocities = state.velocities.filter { it.velocityScore.isFinite() }.take(8)
    LazyColumn(Modifier.fillMaxSize(), contentPadding = reportPadding()) {
        item {
            MmCompactHero(
                title = stringResource(R.string.mr_districts_lead),
                accent = stringResource(R.string.mr_districts_accent),
                eyebrow = stringResource(R.string.mr_districts),
                body = stringResource(R.string.mr_districts_intro),
            )
        }
        item {
            MmSection(title = stringResource(R.string.mr_district_supply), eyebrow = stringResource(R.string.mr_districts)) {
                if (districts.isEmpty()) {
                    ReportNote(stringResource(R.string.mr_district_empty))
                } else {
                    val rows = districts.take(8)
                    MmChartCard(
                        title = stringResource(R.string.mr_live_listings),
                        subtitle = stringResource(R.string.mr_district_supply_note),
                        table = MmTable(
                            listOf(stringResource(R.string.mr_district), stringResource(R.string.mr_ads)),
                            rows.map { listOf(it.district, reportNumber(it.count, locale)) },
                        ),
                    ) { chart -> ReportBars(rows.map { it.district to it.count.toDouble() }, chart) }
                }
            }
        }
        if (districts.isNotEmpty()) {
            item {
                MmSection(
                    title = stringResource(R.string.mr_district_prices),
                    eyebrow = stringResource(R.string.mr_districts),
                    description = stringResource(R.string.mr_district_prices_note),
                ) {
                    ReportCard {
                        DistrictEvidenceRow(
                            title = stringResource(R.string.mr_district),
                            model = null,
                            median = stringResource(R.string.mr_median_lkr),
                            count = stringResource(R.string.mr_ads),
                        )
                        districts.forEach { row ->
                            MmHairline()
                            DistrictEvidenceRow(
                                title = row.district,
                                model = listOfNotNull(row.topMake, row.topModel).joinToString(" ").trim().takeIf { it.isNotEmpty() },
                                median = reportNumber(row.medianPriceLkr, locale),
                                count = reportNumber(row.count, locale),
                                onClick = { onDrillDistrict(row.district) },
                            )
                        }
                    }
                }
            }
        }
        if (velocities.isNotEmpty()) {
            item {
                MmSection(
                    title = stringResource(R.string.mr_velocity),
                    eyebrow = stringResource(R.string.mr_districts),
                    description = stringResource(R.string.mr_velocity_note),
                ) {
                    MmChartCard(
                        title = stringResource(R.string.mr_new_share),
                        table = MmTable(
                            listOf(
                                stringResource(R.string.mr_district),
                                stringResource(R.string.mr_new_ads),
                                stringResource(R.string.mr_ads),
                                stringResource(R.string.mr_share),
                            ),
                            velocities.map {
                                listOf(
                                    it.district,
                                    reportNumber(it.new7dCount, locale),
                                    reportNumber(it.listingCount, locale),
                                    reportPercent(100 * it.velocityScore, locale),
                                )
                            },
                        ),
                    ) { chart ->
                        ReportBars(velocities.map { it.district to it.velocityScore }, chart, maximum = 1.0)
                    }
                }
            }
        }
    }
}

@Composable
private fun DistrictEvidenceRow(
    title: String,
    model: String?,
    median: String,
    count: String,
    onClick: (() -> Unit)? = null,
) {
    val c = MmColors.current
    val type = MmType.current
    Row(
        Modifier.fillMaxWidth()
            .then(if (onClick == null) Modifier else Modifier.heightIn(min = MmSpacing.touch).clickable(role = Role.Button, onClick = onClick))
            .padding(vertical = MmSpacing.sm),
        horizontalArrangement = Arrangement.spacedBy(MmSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1.2f)) {
            Text(title, style = type.labelS, color = if (onClick == null) c.textSecondary else c.brandText)
            if (model != null) Text(model, style = type.caption, color = c.textSecondary)
        }
        Text(median, Modifier.weight(1f), style = type.numeric, color = c.textPrimary, textAlign = TextAlign.End)
        Text(count, Modifier.weight(0.55f), style = type.numeric, color = c.textPrimary, textAlign = TextAlign.End)
    }
}

@Composable
private fun PulseTab(state: InsightsUiState, live: List<Listing>, onOpenPulseDetail: (String) -> Unit) {
    val locale = reportLocale()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = reportPadding()) {
        item {
            MmCompactHero(
                title = stringResource(R.string.mr_pulse_lead),
                accent = stringResource(R.string.mr_pulse_accent),
                eyebrow = stringResource(R.string.mr_pulse),
                body = stringResource(R.string.mr_pulse_intro),
            )
        }
        if (live.isNotEmpty()) {
            item {
                MmSection(
                    title = stringResource(R.string.mr_recent_ads),
                    eyebrow = stringResource(R.string.mr_pulse),
                    description = stringResource(R.string.mr_live_ads),
                ) {
                    ReportCard {
                        MmDataTable(
                            MmTable(
                                listOf(stringResource(R.string.mr_model), stringResource(R.string.mr_asking_lkr)),
                                live.map { listOf(it.displayName, reportNumber(it.priceLkr, locale)) },
                            ),
                        )
                    }
                }
            }
        }
        if (state.priceDrops.isNotEmpty()) {
            item {
                MmSection(
                    title = stringResource(R.string.mr_price_drops),
                    eyebrow = stringResource(R.string.mr_pulse),
                    description = stringResource(R.string.mr_last_seven_days),
                ) {
                    ReportCard {
                        MmDataTable(
                            MmTable(
                                listOf(
                                    stringResource(R.string.mr_model),
                                    stringResource(R.string.mr_before_lkr),
                                    stringResource(R.string.mr_now_lkr),
                                    stringResource(R.string.mr_change),
                                ),
                                state.priceDrops.take(5).map { drop ->
                                    listOf(
                                        drop.listing.displayName,
                                        reportNumber(drop.previousPriceLkr, locale),
                                        reportNumber(drop.newPriceLkr, locale),
                                        reportPercent(-kotlin.math.abs(drop.dropPct), locale, signed = true),
                                    )
                                },
                            ),
                        )
                    }
                }
            }
        }
        item {
            MmSection(title = stringResource(R.string.mr_signals), eyebrow = stringResource(R.string.mr_pulse)) {
                if (state.pulse.isEmpty()) {
                    ReportNote(stringResource(R.string.mr_signals_empty))
                } else {
                    ReportCard {
                        state.pulse.forEachIndexed { i, signal ->
                            if (i != 0) MmHairline()
                            Column(
                                Modifier.fillMaxWidth().heightIn(min = MmSpacing.touch)
                                    .clickable(role = Role.Button) { onOpenPulseDetail(signal.id) }
                                    .padding(vertical = MmSpacing.sm),
                                verticalArrangement = Arrangement.spacedBy(MmSpacing.xs),
                            ) {
                                MmDotEyebrow(listOf(signal.tag, signal.timeLabel).filter { it.isNotBlank() }.joinToString(" · "))
                                Text(signal.title, style = MmType.current.titleS, color = MmColors.current.textPrimary)
                                ReportNote(signal.body)
                            }
                        }
                    }
                }
            }
        }
        if (state.news.isNotEmpty()) {
            item {
                MmSection(title = stringResource(R.string.mr_news), eyebrow = stringResource(R.string.mr_pulse)) {
                    ReportCard {
                        state.news.forEachIndexed { i, news ->
                            if (i != 0) MmHairline()
                            Text(news.title, style = MmType.current.label, color = MmColors.current.textPrimary)
                            ReportNote(listOf(news.source, news.timeLabel).filter { it.isNotBlank() }.joinToString(" · "))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportLink(title: String, onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().heightIn(min = MmSpacing.touch)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(title, style = MmType.current.label, color = MmColors.current.brandText)
    }
}

@Composable
private fun reportPadding() = PaddingValues(bottom = LocalBottomChrome.current.contentPadding + MmSpacing.lg)

private fun lk.motormila.app.domain.model.TrendPoint.reportPeriod(): String =
    "%04d-%02d".format(Locale.ROOT, year, month)
