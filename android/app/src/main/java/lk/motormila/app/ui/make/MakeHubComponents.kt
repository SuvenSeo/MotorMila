package lk.motormila.app.ui.make

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import lk.motormila.app.R
import lk.motormila.app.core.format.LkrFormat
import lk.motormila.app.domain.model.TrendPoint
import lk.motormila.app.ui.common.mn
import lk.motormila.app.ui.kit.MmTable
import lk.motormila.app.ui.kit.MmChartCard
import lk.motormila.app.ui.kit.MmSection
import lk.motormila.app.ui.kit.MmStat
import lk.motormila.app.ui.theme.MmColors
import lk.motormila.app.ui.theme.MmSpacing
import lk.motormila.app.ui.theme.MmType

@Composable
internal fun makeHubStats(listingCount: Int?, medianPriceLkr: Double?, averagePriceLkr: Double?): List<MmStat> {
    if (listingCount == null) return emptyList()
    val unavailable = stringResource(R.string.discovery_unavailable)
    return listOf(
        MmStat(
            stringResource(R.string.discovery_ad_count),
            LkrFormat.count(listingCount),
            stringResource(R.string.discovery_public_ads),
        ),
        MmStat(
            stringResource(R.string.discovery_median_asking),
            medianPriceLkr?.takeIf { it > 0 }?.let { mn(it) } ?: unavailable,
            stringResource(R.string.discovery_middle_ad),
        ),
        MmStat(
            stringResource(R.string.discovery_average_asking),
            averagePriceLkr?.takeIf { it > 0 }?.let { mn(it) } ?: unavailable,
            stringResource(R.string.discovery_average_ads),
        ),
    )
}

@Composable
internal fun MakeHubTrendSection(points: List<TrendPoint>, coverageNote: String? = null) {
    val c = MmColors.current
    val t = MmType.current
    val visible = points.sortedWith(compareBy({ it.year }, { it.month })).takeLast(MAKE_HUB_TREND_LIMIT)
    val useMedian = visible.any { (it.medianPriceLkr ?: 0.0) > 0 }
    val series = visible.map { point ->
        val price = if (useMedian) point.medianPriceLkr else point.avgPriceLkr
        point to price?.takeIf { it > 0 }
    }
    val values = series.mapNotNull { it.second }
    if (values.isEmpty()) return
    val min = values.min()
    val max = values.max()
    val metric = stringResource(if (useMedian) R.string.discovery_median_asking else R.string.discovery_average_asking)
    val na = stringResource(R.string.discovery_unavailable)
    MmSection(
        eyebrow = stringResource(R.string.make_hub_trend_eyebrow),
        title = stringResource(R.string.make_hub_trend_title),
        description = coverageNote ?: stringResource(R.string.discovery_trend_source),
    ) {
        MmChartCard(
            title = metric,
            subtitle = series.last { it.second != null }.first.periodKey,
            value = mn(values.last()),
            table = MmTable(
                columns = listOf(stringResource(R.string.discovery_trend_period), metric, stringResource(R.string.discovery_ad_count)),
                rows = series.map { (point, price) ->
                    listOf(point.periodKey, price?.let { mn(it) } ?: na, LkrFormat.count(point.listingCount))
                },
            ),
        ) { modifier ->
            Column(modifier, verticalArrangement = Arrangement.spacedBy(MmSpacing.sm)) {
                if (max != min) Text(mn(max), style = t.numeric, color = c.textSecondary)
                Canvas(Modifier.fillMaxWidth().height(MmSpacing.huge * 2)) {
                    val inset = MmSpacing.xs.toPx()
                    var previous: Offset? = null
                    series.forEachIndexed { index, (_, price) ->
                        if (price == null) {
                            previous = null
                        } else {
                            val x = if (series.size == 1) size.width / 2 else {
                                inset + (size.width - inset * 2) * index / (series.size - 1)
                            }
                            val y = if (max == min) size.height / 2 else {
                                inset + (size.height - inset * 2) * ((max - price) / (max - min)).toFloat()
                            }
                            val point = Offset(x, y)
                            previous?.let { drawLine(c.brandText, it, point, strokeWidth = 2.dp.toPx()) }
                            drawCircle(c.brandText, radius = 3.dp.toPx(), center = point)
                            previous = point
                        }
                    }
                }
                if (max != min) Text(mn(min), style = t.numeric, color = c.textSecondary)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(MmSpacing.sm)) {
                    Text(visible.first().periodKey, style = t.caption, color = c.textSecondary, modifier = Modifier.weight(1f))
                    if (visible.size > 1) {
                        Text(
                            visible.last().periodKey,
                            style = t.caption,
                            color = c.textSecondary,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}
