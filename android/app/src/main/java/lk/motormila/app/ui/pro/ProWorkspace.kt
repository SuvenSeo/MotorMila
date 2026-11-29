package lk.motormila.app.ui.pro

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import lk.motormila.app.R
import lk.motormila.app.core.format.formatPct
import lk.motormila.app.domain.model.ProDistrict
import lk.motormila.app.domain.model.VehicleLane
import lk.motormila.app.ui.common.mmScreenPadding
import lk.motormila.app.ui.common.mn
import lk.motormila.app.ui.components.MmButton
import lk.motormila.app.ui.components.MmButtonStyle
import lk.motormila.app.ui.kit.MmCompactHero
import lk.motormila.app.ui.kit.MmHairline
import lk.motormila.app.ui.kit.MmMethodBlock
import lk.motormila.app.ui.kit.MmSection
import lk.motormila.app.ui.kit.MmSectionHeader
import lk.motormila.app.ui.theme.MmColors
import lk.motormila.app.ui.theme.MmShapes
import lk.motormila.app.ui.theme.MmSpacing
import lk.motormila.app.ui.theme.MmType

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ProWorkspace(
    state: ProUiState,
    onOpenDistrict: (district: String) -> Unit,
    onSelectLane: (make: String, model: String) -> Unit,
    onToggleDistrict: (district: String) -> Unit,
    onThreshold: (pct: Double) -> Unit,
    onExportCsv: () -> Unit,
) {
    val c = MmColors.current
    val type = MmType.current
    val locale = LocalConfiguration.current.locales[0] ?: Locale.getDefault()
    val counts = NumberFormat.getIntegerInstance(locale)
    val dealScores = NumberFormat.getNumberInstance(locale).apply {
        minimumFractionDigits = 1
        maximumFractionDigits = 1
    }
    val significant = state.significantGaps()
    LazyColumn(
        Modifier.fillMaxSize().background(c.background),
        contentPadding = mmScreenPadding(bottom = MmSpacing.xl),
        verticalArrangement = Arrangement.spacedBy(MmSpacing.sm),
    ) {
        item(key = "hero") {
            MmCompactHero(
                title = stringResource(R.string.pp3_pro_desk_title),
                accent = stringResource(R.string.pp3_pro_desk_accent),
                eyebrow = stringResource(R.string.scr_pro_title),
                body = stringResource(R.string.pp3_pro_desk_body),
            )
        }
        if (state.offline) {
            item(key = "offline") {
                ProPaper(Modifier.padding(horizontal = MmSpacing.gutter)) {
                    Text(
                        stringResource(R.string.offline_cached_data),
                        style = type.bodyM,
                        color = c.textSecondary,
                        modifier = Modifier.padding(MmSpacing.cardPadding),
                    )
                }
            }
        }
        item(key = "snapshot") {
            val snap = state.snapshot
            val date = listOfNotNull(snap?.lastUpdated, snap?.generatedAt).firstNotNullOfOrNull { timestamp ->
                runCatching {
                    LocalDate.parse(timestamp.take(10))
                        .format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale))
                }.getOrNull()
            }
            MmSection(
                title = stringResource(R.string.pp3_pro_snapshot),
                eyebrow = state.planName,
                description = date?.let { stringResource(R.string.pp3_pro_updated, it) },
                topPadding = MmSpacing.sm,
            ) {
                if (snap == null) {
                    Text(stringResource(R.string.pp3_pro_no_snapshot), style = type.bodyM, color = c.textSecondary)
                } else {
                    ProPaper {
                        val rows = listOf(
                            stringResource(R.string.pp3_pro_listings) to counts.format(snap.totalListings),
                            stringResource(R.string.pp3_pro_average) to mn(snap.avgPriceLkr),
                            stringResource(R.string.pp3_pro_median) to mn(snap.medianPriceLkr),
                            stringResource(R.string.pp3_pro_new) to counts.format(snap.newListings7d),
                            stringResource(R.string.pp3_pro_hot) to counts.format(snap.hotDealCount),
                            stringResource(R.string.pp3_pro_districts) to counts.format(snap.districtsCovered),
                            stringResource(R.string.pp3_pro_sources) to counts.format(snap.sourceCount),
                        )
                        rows.forEachIndexed { index, (label, value) ->
                            if (index != 0) MmHairline()
                            ProEvidenceRow(label, value)
                        }
                    }
                    Text(
                        stringResource(R.string.pp3_pro_source_public),
                        style = type.bodyS,
                        color = c.textSecondary,
                        modifier = Modifier.padding(vertical = MmSpacing.md),
                    )
                    MmButton(
                        text = stringResource(R.string.pp3_pro_export),
                        onClick = onExportCsv,
                        leadingIcon = Icons.Filled.Share,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        item(key = "lanes_heading") {
            MmSectionHeader(
                title = stringResource(R.string.pp3_pro_lanes),
                eyebrow = stringResource(R.string.pp3_pro_inventory),
                modifier = Modifier.padding(top = MmSpacing.xxl),
            )
        }
        if (state.lanes.isEmpty()) {
            item(key = "no_lanes") { ProEmpty(R.string.ui_pro_no_lane_data_yet) }
        }
        items(state.lanes) { lane ->
            ProLaneRow(lane, state, counts, dealScores) { onSelectLane(lane.make, lane.model) }
        }
        item(key = "districts_heading") {
            MmSectionHeader(
                title = stringResource(R.string.pp3_pro_districts),
                eyebrow = stringResource(R.string.pp3_pro_areas),
                modifier = Modifier.padding(top = MmSpacing.xxl),
            )
        }
        if (state.districts.isEmpty()) {
            item(key = "no_districts") { ProEmpty(R.string.ui_pro_no_district_data_yet) }
        }
        items(state.districts) { district ->
            ProDistrictRow(
                district = district,
                state = state,
                counts = counts,
                onOpen = { onOpenDistrict(district.district) },
                onInspect = { onToggleDistrict(district.district) },
            )
        }
        item(key = "gaps_heading") {
            MmSection(
                title = stringResource(R.string.pp3_pro_gaps),
                eyebrow = stringResource(R.string.pp3_pro_areas),
                description = stringResource(
                    R.string.pp3_pro_significant_at,
                    counts.format(significant.size),
                    formatPct(state.arbitrageThresholdPct, digits = 0),
                ),
                topPadding = MmSpacing.xxl,
            ) {
                FlowRow(
                    modifier = Modifier.selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(MmSpacing.sm),
                    verticalArrangement = Arrangement.spacedBy(MmSpacing.sm),
                ) {
                    listOf(3.0, 5.0, 8.0).forEach { pct ->
                        val selected = state.arbitrageThresholdPct == pct
                        Text(
                            stringResource(R.string.pp3_pro_threshold, formatPct(pct, digits = 0)),
                            style = type.label,
                            color = if (selected) c.textPrimary else c.textSecondary,
                            modifier = Modifier
                                .clip(MmShapes.sm)
                                .background(if (selected) c.surfaceHigh else c.surfaceRaised)
                                .border(1.dp, if (selected) c.outlineStrong else c.outline, MmShapes.sm)
                                .selectable(selected = selected, role = Role.RadioButton, onClick = { onThreshold(pct) })
                                .heightIn(min = MmSpacing.touch)
                                .padding(horizontal = MmSpacing.md).wrapContentHeight(),
                        )
                    }
                }
            }
        }
        if (state.arbitrage.isEmpty()) {
            item(key = "no_gaps") { ProEmpty(R.string.ui_pro_no_arbitrage_gaps_for_your) }
        }
        items(state.arbitrage) { gap ->
            val hot = gap.gapPct >= state.arbitrageThresholdPct
            ProPaper(Modifier.padding(horizontal = MmSpacing.gutter)) {
                Column(
                    Modifier.fillMaxWidth().padding(MmSpacing.cardPadding),
                    verticalArrangement = Arrangement.spacedBy(MmSpacing.xs),
                ) {
                    Text(
                        stringResource(R.string.pp3_pro_buy_sell, gap.buyDistrict, gap.sellDistrict),
                        style = type.titleS,
                        color = c.textPrimary,
                    )
                    Text(
                        stringResource(
                            R.string.pp3_pro_spread,
                            mn(gap.sellMedianLkr - gap.buyMedianLkr),
                            formatPct(gap.gapPct),
                        ),
                        style = type.priceS,
                        color = if (hot) c.brandText else c.textPrimary,
                    )
                    if (hot) {
                        Text(stringResource(R.string.pp3_pro_significant), style = type.labelS, color = c.brandText)
                    }
                    Text(
                        stringResource(
                            R.string.pp3_pro_gap_counts,
                            counts.format(gap.buyListingCount),
                            counts.format(gap.sellListingCount),
                        ),
                        style = type.bodyS,
                        color = c.textSecondary,
                    )
                }
            }
        }
        item(key = "sources") {
            MmSection(
                title = stringResource(R.string.pp3_pro_quality),
                eyebrow = stringResource(R.string.pp3_pro_sources),
                topPadding = MmSpacing.xxl,
            ) {
                Text(stringResource(R.string.pp3_pro_quality_body), style = type.bodyM, color = c.textSecondary)
            }
        }
        item(key = "method") {
            MmMethodBlock(
                title = stringResource(R.string.pp3_method_title),
                steps = listOf(
                    stringResource(R.string.pp3_method_public_ads),
                    stringResource(R.string.pp3_method_asking),
                    stringResource(R.string.pp3_method_gap),
                ),
                modifier = Modifier.padding(horizontal = MmSpacing.gutter).padding(top = MmSpacing.md),
            )
        }
    }
}

@Composable
private fun ProLaneRow(
    lane: VehicleLane,
    state: ProUiState,
    counts: NumberFormat,
    dealScores: NumberFormat,
    onSelect: () -> Unit,
) {
    val c = MmColors.current
    val type = MmType.current
    val expanded = state.selectedLaneKey == lane.make + "|" + lane.model
    val detail = state.laneDetail
    val expandState = stringResource(if (expanded) R.string.pp3_pro_expanded else R.string.pp3_pro_collapsed)
    ProPaper(Modifier.padding(horizontal = MmSpacing.gutter)) {
        Row(
            Modifier.fillMaxWidth()
                .clickable(role = Role.Button, onClick = onSelect)
                .semantics { stateDescription = expandState }
                .heightIn(min = MmSpacing.touch)
                .padding(MmSpacing.cardPadding),
            horizontalArrangement = Arrangement.spacedBy(MmSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(MmSpacing.xs)) {
                Text(
                    (lane.make + " " + lane.model).trim().ifBlank { stringResource(R.string.pp3_pro_lane) },
                    style = type.titleS,
                    color = c.textPrimary,
                )
                Text(
                    stringResource(R.string.pp3_pro_lane_median, counts.format(lane.listingCount), mn(lane.medianPriceLkr)),
                    style = type.bodyS,
                    color = c.textSecondary,
                )
                lane.avgDealScore?.let { score ->
                    Text(
                        stringResource(R.string.pp3_pro_avg_score, dealScores.format(score)),
                        style = type.numeric,
                        color = c.brandText,
                    )
                } ?: lane.topDistrict?.let {
                    Text(it, style = type.bodyS, color = c.textSecondary)
                }
            }
            Icon(
                if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                contentDescription = null,
                modifier = Modifier.size(MmSpacing.xl),
                tint = c.textSecondary,
            )
        }
        if (expanded) {
            MmHairline()
            ProDetail(
                loading = state.loadingDetail,
                error = state.detailError,
                hasDetail = detail != null,
            ) {
                if (detail != null) {
                    ProEvidenceRow(stringResource(R.string.pp3_pro_range), mn(detail.minPriceLkr) + " – " + mn(detail.maxPriceLkr))
                    ProEvidenceRow(
                        stringResource(R.string.pp3_pro_district_sources),
                        counts.format(detail.districtCount) + " / " + counts.format(detail.sourceCount),
                    )
                    ProEvidenceRow(
                        stringResource(R.string.pp3_pro_top_district_source),
                        (detail.topDistrict ?: "—") + " / " + (detail.topSource ?: "—"),
                    )
                }
            }
        }
    }
}

@Composable
private fun ProDistrictRow(
    district: ProDistrict,
    state: ProUiState,
    counts: NumberFormat,
    onOpen: () -> Unit,
    onInspect: () -> Unit,
) {
    val c = MmColors.current
    val type = MmType.current
    val expanded = state.districtDetailKey == district.district
    val detail = state.districtDetail
    ProPaper(Modifier.padding(horizontal = MmSpacing.gutter)) {
        Row(
            Modifier.fillMaxWidth()
                .clickable(role = Role.Button, onClick = onOpen)
                .heightIn(min = MmSpacing.touch)
                .padding(MmSpacing.cardPadding),
            horizontalArrangement = Arrangement.spacedBy(MmSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(MmSpacing.xs)) {
                Text(district.district, style = type.titleS, color = c.textPrimary)
                Text(
                    stringResource(
                        R.string.pp3_pro_lane_median,
                        counts.format(district.listingCount),
                        mn(district.medianPriceLkr),
                    ),
                    style = type.bodyS,
                    color = c.textSecondary,
                )
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = c.textSecondary)
        }
        MmHairline()
        MmButton(
            text = stringResource(if (expanded) R.string.pp3_pro_hide else R.string.pp3_pro_inspect),
            onClick = onInspect,
            style = MmButtonStyle.Ghost,
            modifier = Modifier.align(Alignment.End),
        )
        if (expanded) {
            MmHairline()
            ProDetail(
                loading = state.loadingDetail,
                error = state.detailError,
                hasDetail = detail != null,
            ) {
                if (detail != null) {
                    ProEvidenceRow(stringResource(R.string.pp3_pro_average), mn(detail.avgPriceLkr))
                    ProEvidenceRow(stringResource(R.string.pp3_pro_sources), counts.format(detail.sourceCount))
                    ProEvidenceRow(
                        stringResource(R.string.pp3_pro_top_make_model),
                        (detail.topMake ?: "—") + " / " + (detail.topModel ?: "—"),
                    )
                }
            }
        }
    }
}

@Composable
private fun ProDetail(loading: Boolean, error: String?, hasDetail: Boolean, content: @Composable () -> Unit) {
    when {
        loading -> Text(
            stringResource(R.string.pp3_pro_loading_detail),
            modifier = Modifier.padding(MmSpacing.cardPadding),
            style = MmType.current.bodyS,
            color = MmColors.current.textSecondary,
        )
        hasDetail -> content()
        error != null -> Text(
            error,
            modifier = Modifier.padding(MmSpacing.cardPadding),
            style = MmType.current.bodyS,
            color = MmColors.current.danger,
        )
    }
}

@Composable
internal fun ProPaper(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val c = MmColors.current
    Column(
        modifier.fillMaxWidth()
            .clip(MmShapes.lg)
            .background(c.surfaceRaised)
            .border(1.dp, c.outline, MmShapes.lg),
        content = content,
    )
}

@Composable
internal fun ProEvidenceRow(label: String, value: String) {
    val c = MmColors.current
    Row(
        Modifier.fillMaxWidth().padding(horizontal = MmSpacing.cardPadding, vertical = MmSpacing.sm),
        horizontalArrangement = Arrangement.spacedBy(MmSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MmType.current.bodyS, color = c.textSecondary, modifier = Modifier.weight(1f))
        Text(
            value,
            style = MmType.current.priceS,
            color = c.textPrimary,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ProEmpty(text: Int) {
    Text(
        stringResource(text),
        style = MmType.current.bodyM,
        color = MmColors.current.textSecondary,
        modifier = Modifier.padding(horizontal = MmSpacing.gutter),
    )
}
