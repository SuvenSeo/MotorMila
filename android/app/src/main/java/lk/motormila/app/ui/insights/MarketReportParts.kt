package lk.motormila.app.ui.insights

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.text.NumberFormat
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import lk.motormila.app.R
import lk.motormila.app.core.format.LkrFormat
import lk.motormila.app.ui.components.MmButton
import lk.motormila.app.ui.components.MmButtonStyle
import lk.motormila.app.ui.kit.MmSurfaceBand
import lk.motormila.app.ui.theme.MmColors
import lk.motormila.app.ui.theme.MmMotion
import lk.motormila.app.ui.theme.MmShapes
import lk.motormila.app.ui.theme.MmSpacing
import lk.motormila.app.ui.theme.MmType

@Composable
internal fun ReportCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = MmColors.current
    Column(
        modifier.fillMaxWidth()
            .clip(MmShapes.lg)
            .background(c.surfaceRaised)
            .border(1.dp, c.outline, MmShapes.lg)
            .padding(MmSpacing.cardPadding),
        verticalArrangement = Arrangement.spacedBy(MmSpacing.sm),
        content = content,
    )
}

@Composable
internal fun ReportNote(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier, color = MmColors.current.textSecondary, style = MmType.current.bodyS)
}

@Composable
internal fun ReportNotice(
    text: String,
    modifier: Modifier = Modifier,
    loading: Boolean = false,
    onRetry: (() -> Unit)? = null,
) {
    MmSurfaceBand(modifier) {
        ReportNote(text)
        if (loading && !MmMotion.reduced) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth().padding(top = MmSpacing.md),
                color = MmColors.current.brandText,
                trackColor = MmColors.current.surfaceHigh,
            )
        }
        if (onRetry != null) {
            MmButton(
                text = stringResource(R.string.mr_retry),
                onClick = onRetry,
                style = MmButtonStyle.Secondary,
                modifier = Modifier.padding(top = MmSpacing.sm),
            )
        }
    }
}

@Composable
internal fun ReportChoice(label: String, selected: Boolean, onSelect: () -> Unit) {
    val c = MmColors.current
    Box(
        Modifier.sizeIn(minWidth = MmSpacing.touch, minHeight = MmSpacing.touch)
            .clip(MmShapes.sm)
            .background(if (selected) c.textPrimary else c.surfaceRaised)
            .border(1.dp, if (selected) c.textPrimary else c.outlineStrong, MmShapes.sm)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect)
            .padding(horizontal = MmSpacing.md, vertical = MmSpacing.sm),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = MmType.current.labelS, color = if (selected) c.background else c.textPrimary)
    }
}

@Composable
internal fun reportLocale(): Locale = LocalConfiguration.current.locales[0] ?: Locale.getDefault()

@Composable
internal fun reportFuelLabel(type: String): String = when (type.trim().lowercase(Locale.ROOT)) {
    "petrol", "gasoline" -> stringResource(R.string.mr_fuel_petrol)
    "diesel" -> stringResource(R.string.mr_fuel_diesel)
    "ev", "electric" -> stringResource(R.string.mr_fuel_electric)
    "hybrid", "petrol hybrid" -> stringResource(R.string.mr_fuel_hybrid)
    "other" -> stringResource(R.string.mr_fuel_other)
    "", "unknown", "unspecified" -> stringResource(R.string.mr_fuel_unknown)
    else -> type
}

internal fun reportMonth(period: String, locale: Locale): String =
    runCatching { YearMonth.parse(period).format(DateTimeFormatter.ofPattern("MMM yyyy", locale)) }
        .getOrDefault(period)

internal fun reportNumber(value: Number?, locale: Locale, minDigits: Int = 0, maxDigits: Int = 2): String {
    if (value == null || !value.toDouble().isFinite()) return LkrFormat.FALLBACK
    return NumberFormat.getNumberInstance(locale).apply {
        minimumFractionDigits = minDigits
        maximumFractionDigits = maxDigits
    }.format(value)
}

internal fun reportPercent(value: Double?, locale: Locale, signed: Boolean = false): String {
    if (value == null || !value.isFinite()) return LkrFormat.FALLBACK
    val prefix = if (signed && value > 0) "+" else ""
    return prefix + NumberFormat.getPercentInstance(locale).apply {
        maximumFractionDigits = 2
    }.format(value / 100)
}

@Composable
internal fun ReportLine(
    values: List<Double>,
    firstLabel: String,
    lastLabel: String,
    description: String,
    tickLabel: (Double) -> String,
    modifier: Modifier = Modifier,
    baseline: Double? = null,
    emptyText: String = stringResource(R.string.mr_one_period),
) {
    if (values.size < 2) {
        val message = if (values.isEmpty()) emptyText else stringResource(R.string.mr_one_period)
        ReportNote(message, modifier)
        return
    }
    val c = MmColors.current
    val min = values.min()
    val max = values.max()
    val low = baseline?.let { minOf(min, it) } ?: min
    val high = baseline?.let { maxOf(max, it) } ?: max
    val pad = if (high == low) (high * 0.02).coerceAtLeast(1.0) else (high - low) * 0.08
    val bottom = low - pad
    val top = high + pad
    val axis = MmType.current.caption
    Column(modifier.semantics { contentDescription = description }) {
        Text(tickLabel(high), style = axis, color = c.textSecondary)
        Canvas(Modifier.fillMaxWidth().height(148.dp)) {
            val stroke = 2.dp.toPx()
            val dot = 3.dp.toPx()
            fun y(v: Double): Float = (size.height * (top - v) / (top - bottom)).toFloat()
            fun xy(i: Int) = Offset(dot + (size.width - 2 * dot) * i / values.lastIndex, y(values[i]))
            listOf(low, high).distinct().forEach { v ->
                drawLine(c.outlineStrong, Offset(0f, y(v)), Offset(size.width, y(v)), 1.dp.toPx())
            }
            if (baseline != null) {
                drawLine(c.textTertiary, Offset(0f, y(baseline)), Offset(size.width, y(baseline)), 1.dp.toPx())
            }
            for (i in 1..values.lastIndex) {
                drawLine(c.brandText, xy(i - 1), xy(i), stroke, StrokeCap.Round)
            }
            values.indices.forEach { drawCircle(c.brandText, radius = dot, center = xy(it)) }
        }
        if (low != high) Text(tickLabel(low), style = axis, color = c.textSecondary)
        Row(
            Modifier.fillMaxWidth().padding(top = MmSpacing.xs),
            horizontalArrangement = Arrangement.spacedBy(MmSpacing.sm),
        ) {
            Text(firstLabel, Modifier.weight(1f), style = axis, color = c.textSecondary)
            Text(lastLabel, Modifier.weight(1f), style = axis, color = c.textSecondary, textAlign = TextAlign.End)
        }
    }
}

@Composable
internal fun ReportBars(
    values: List<Pair<String, Double>>,
    modifier: Modifier = Modifier,
    maximum: Double = values.maxOfOrNull { it.second } ?: 0.0,
) {
    val c = MmColors.current
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(MmSpacing.sm)) {
        values.forEach { (label, value) ->
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(MmSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(label, Modifier.weight(1f), style = MmType.current.bodyS, color = c.textPrimary)
                Canvas(Modifier.weight(1f).height(MmSpacing.sm).clip(MmShapes.pill)) {
                    drawRect(c.surfaceHigh)
                    if (maximum > 0.0) {
                        val fraction = (value / maximum).toFloat().coerceIn(0f, 1f)
                        drawRect(c.brandText, size = Size(size.width * fraction, size.height))
                    }
                }
            }
        }
    }
}
