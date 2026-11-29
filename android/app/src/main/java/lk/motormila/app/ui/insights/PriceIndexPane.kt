package lk.motormila.app.ui.insights

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import lk.motormila.app.R
import lk.motormila.app.core.format.LkrFormat
import lk.motormila.app.domain.model.PriceIndex
import lk.motormila.app.ui.LocalBottomChrome
import lk.motormila.app.ui.kit.MmChartCard
import lk.motormila.app.ui.kit.MmDataTable
import lk.motormila.app.ui.kit.MmHeroArt
import lk.motormila.app.ui.kit.MmHeroSize
import lk.motormila.app.ui.kit.MmMethodBlock
import lk.motormila.app.ui.kit.MmPhotoHero
import lk.motormila.app.ui.kit.MmResultPanel
import lk.motormila.app.ui.kit.MmResultRow
import lk.motormila.app.ui.kit.MmSection
import lk.motormila.app.ui.kit.MmSlice
import lk.motormila.app.ui.kit.MmTable
import lk.motormila.app.ui.theme.MmColors
import lk.motormila.app.ui.theme.MmSpacing

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PriceIndexPane(
    index: PriceIndex,
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") onOpenPro: () -> Unit = {},
) {
    val locale = reportLocale()
    val c = MmColors.current
    val overallLabel = stringResource(R.string.mr_index_market)
    val segments = index.segments.mapValues { (_, values) ->
        values.filter { it.indexValue.isFinite() && it.indexValue > 0 }.sortedBy { it.period }
    }.filterKeys { !it.equals("overall", ignoreCase = true) }.filterValues { it.isNotEmpty() }.toSortedMap()
    val overall = index.points.filter { it.indexValue.isFinite() && it.indexValue > 0 }.sortedBy { it.period }
    val latest = overall.lastOrNull()
    val base = index.basePeriod?.takeIf { it.isNotBlank() }
        ?: overall.firstOrNull()?.takeIf { it.indexValue == 100.0 }?.period
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    val segment = selected?.takeIf { it in segments }
    val points = segment?.let(segments::get) ?: overall
    val latestSelected = points.lastOrNull()
    val selectedLabel = segment ?: overallLabel
    val selectedBase = if (segment == null) base else points.firstOrNull()?.takeIf { it.indexValue == 100.0 }?.period
    val segmentSamples = latest?.let { current ->
        segments.mapNotNull { (name, readings) ->
            readings.firstOrNull { it.period == current.period && it.listingCount > 0 }?.let { name to it.listingCount }
        }
    }.orEmpty()
    val palette = listOf(c.brand, c.textPrimary, c.textTertiary, c.outlineStrong)
    val sampled = segmentSamples.sumOf { it.second.toLong() }

    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = LocalBottomChrome.current.contentPadding + MmSpacing.lg),
    ) {
        item {
            MmPhotoHero(
                image = MmHeroArt.colombo,
                eyebrow = stringResource(R.string.mr_index_eyebrow),
                title = stringResource(R.string.mr_index_lead),
                accent = stringResource(R.string.mr_index_accent),
                body = stringResource(R.string.mr_index_intro),
                size = MmHeroSize.Short,
            )
        }
        if (latest == null) {
            item {
                MmSection(title = stringResource(R.string.mr_index_reading), eyebrow = stringResource(R.string.mr_index_eyebrow)) {
                    ReportNote(stringResource(R.string.mr_index_empty))
                }
            }
        } else {
            item {
                val period = reportMonth(latest.period, locale)
                MmSection(
                    title = stringResource(R.string.mr_index_reading),
                    eyebrow = stringResource(R.string.mr_index_eyebrow),
                    description = if (segmentSamples.isNotEmpty()) stringResource(R.string.mr_index_mix) else null,
                ) {
                    MmResultPanel(
                        value = reportNumber(latest.indexValue, locale, minDigits = 1),
                        label = overallLabel,
                        caption = stringResource(R.string.mr_ads_period, reportNumber(latest.listingCount, locale), period),
                        slices = segmentSamples.mapIndexed { i, (name, count) ->
                            MmSlice(
                                label = stringResource(
                                    R.string.mr_sample_slice,
                                    name,
                                    reportNumber(count, locale),
                                    reportPercent(100.0 * count / sampled, locale),
                                ),
                                value = count.toDouble(),
                                color = palette[i % palette.size],
                            )
                        },
                        rows = buildList {
                            base?.let {
                                add(MmResultRow(stringResource(R.string.mr_index_base_label), reportMonth(it, locale)))
                                add(MmResultRow(stringResource(R.string.mr_index_since_base), reportPercent(latest.indexValue - 100.0, locale, signed = true)))
                            }
                            latest.momChangePct?.let {
                                add(MmResultRow(stringResource(R.string.mr_previous_period), reportPercent(it, locale, signed = true)))
                            }
                            if (latest.medianPriceLkr > 0.0) {
                                add(MmResultRow(
                                    label = stringResource(R.string.mr_index_weighted_medians),
                                    value = LkrFormat.compact(latest.medianPriceLkr),
                                    hint = period,
                                ))
                            }
                        },
                        footnote = if (segmentSamples.isNotEmpty()) stringResource(R.string.mr_index_mix_note) else null,
                    )
                }
            }
        }
        if (latestSelected != null) {
            item {
                MmSection(
                    title = stringResource(R.string.mr_index_history),
                    eyebrow = stringResource(R.string.mr_history),
                    description = if (segments.isNotEmpty()) stringResource(R.string.mr_index_choose) else null,
                ) {
                    if (segments.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(MmSpacing.sm),
                            verticalArrangement = Arrangement.spacedBy(MmSpacing.sm),
                        ) {
                            ReportChoice(overallLabel, segment == null) { selected = null }
                            segments.keys.forEach { name -> ReportChoice(name, segment == name) { selected = name } }
                        }
                    }
                    MmChartCard(
                        title = selectedLabel,
                        modifier = if (segments.isNotEmpty()) Modifier.padding(top = MmSpacing.md) else Modifier,
                        subtitle = selectedBase?.let { stringResource(R.string.mr_index_base_equals, reportMonth(it, locale)) },
                        value = reportNumber(latestSelected.indexValue, locale, minDigits = 1),
                        table = MmTable(
                            columns = listOf(
                                stringResource(R.string.mr_month),
                                stringResource(R.string.mr_index_value),
                                stringResource(R.string.mr_previous_period),
                                stringResource(R.string.mr_ads),
                            ),
                            rows = points.map {
                                listOf(
                                    reportMonth(it.period, locale),
                                    reportNumber(it.indexValue, locale, minDigits = 1),
                                    reportPercent(it.momChangePct, locale, signed = true),
                                    reportNumber(it.listingCount, locale),
                                )
                            },
                        ),
                    ) { chart ->
                        ReportLine(
                            values = points.map { it.indexValue },
                            firstLabel = reportMonth(points.first().period, locale),
                            lastLabel = reportMonth(latestSelected.period, locale),
                            description = stringResource(R.string.mr_index_chart_desc, selectedLabel),
                            tickLabel = { reportNumber(it, locale) },
                            modifier = chart,
                            baseline = if (selectedBase != null) 100.0 else null,
                        )
                    }
                }
            }
        }
        if (segments.isNotEmpty()) {
            item {
                MmSection(
                    title = stringResource(R.string.mr_index_segments),
                    eyebrow = stringResource(R.string.mr_index_segments_eyebrow),
                    description = stringResource(R.string.mr_index_segments_note),
                ) {
                    ReportCard {
                        MmDataTable(
                            MmTable(
                                columns = listOf(
                                    stringResource(R.string.mr_make),
                                    stringResource(R.string.mr_month),
                                    stringResource(R.string.mr_index_value),
                                    stringResource(R.string.mr_previous_period),
                                ),
                                rows = segments.map { (name, series) ->
                                    val point = series.last()
                                    listOf(
                                        name,
                                        reportMonth(point.period, locale),
                                        reportNumber(point.indexValue, locale, minDigits = 1),
                                        reportPercent(point.momChangePct, locale, signed = true),
                                    )
                                },
                            ),
                        )
                    }
                }
            }
        }
        item {
            MmSection(title = stringResource(R.string.mr_index_method_section), eyebrow = stringResource(R.string.mr_index_evidence)) {
                MmMethodBlock(
                    title = stringResource(R.string.mr_index_method),
                    steps = listOf(
                        stringResource(R.string.mr_index_step_collect),
                        stringResource(R.string.mr_index_step_compare),
                        stringResource(R.string.mr_index_step_weight),
                    ),
                    footnote = stringResource(R.string.mr_asking_note),
                )
                if (index.methodology.isNotBlank() && locale.language == "en" && !index.methodology.contains("n/a")) {
                    ReportNote(index.methodology, Modifier.padding(top = MmSpacing.md))
                }
            }
        }
    }
}
