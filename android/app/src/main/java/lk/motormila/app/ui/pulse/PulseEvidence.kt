package lk.motormila.app.ui.pulse

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.core.os.ConfigurationCompat
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import lk.motormila.app.R
import lk.motormila.app.domain.model.MarketSignal
import lk.motormila.app.ui.common.mn
import lk.motormila.app.ui.kit.MmDotEyebrow
import lk.motormila.app.ui.theme.MmColors
import lk.motormila.app.ui.theme.MmShapes
import lk.motormila.app.ui.theme.MmSpacing
import lk.motormila.app.ui.theme.MmType

@Composable
internal fun PulsePaperCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MmColors.current
    Column(
        modifier
            .fillMaxWidth()
            .clip(MmShapes.lg)
            .background(colors.surfaceRaised)
            .border(MmSpacing.xxs / 2, colors.outline, MmShapes.lg)
            .padding(MmSpacing.cardPadding),
        verticalArrangement = Arrangement.spacedBy(MmSpacing.sm),
        content = content,
    )
}

@Composable
internal fun PulseEvidence(
    signal: MarketSignal,
    modifier: Modifier = Modifier,
    showHeading: Boolean = true,
    action: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val colors = MmColors.current
    val type = MmType.current
    val value = pulseValue(signal)
    val period = pulsePeriod(signal)
    val observed = if (period == null || !showHeading) pulseObservedDate(signal) else null
    if (!showHeading && value == null && period == null && observed == null) return

    PulsePaperCard(modifier) {
        if (showHeading) {
            pulseSourceLine(signal)?.let { MmDotEyebrow(it) }
            Text(pulseTitle(signal), style = type.titleS, color = colors.textPrimary, modifier = Modifier.semantics { heading() })
        }
        value?.let { Text(it, style = type.priceM, color = colors.textPrimary) }
        period?.let { Text(stringResource(R.string.hub_pulse_period, it), style = type.bodyS, color = colors.textSecondary) }
        observed?.let { Text(stringResource(R.string.market_v3_pulse_observed, it), style = type.bodyS, color = colors.textSecondary) }
        action?.invoke(this)
    }
}

@Composable
internal fun pulseSourceLabel(raw: String): String = when (raw.trim().lowercase()) {
    "dmt" -> stringResource(R.string.hub_pulse_source_dmt)
    "customs" -> stringResource(R.string.hub_pulse_source_customs)
    "import_parity" -> stringResource(R.string.hub_pulse_source_import_parity)
    "import_reference" -> stringResource(R.string.hub_pulse_source_import_reference)
    "cbsl" -> stringResource(R.string.hub_pulse_source_cbsl)
    "dcs" -> stringResource(R.string.hub_pulse_source_dcs)
    else -> PulseLabels.humanize(raw)
}

@Composable
internal fun pulseSourceLine(signal: MarketSignal): String? =
    listOf(pulseSourceLabel(signal.source), pulseTypeLabel(signal.signalType)).filter { it.isNotBlank() }
        .distinct().joinToString(" · ").ifBlank { null }

@Composable
private fun pulseTypeLabel(raw: String): String = when (raw.trim().lowercase()) {
    "registrations" -> stringResource(R.string.market_v3_pulse_type_registrations)
    "transfers" -> stringResource(R.string.market_v3_pulse_type_transfers)
    "tender_sales" -> stringResource(R.string.market_v3_pulse_type_tenders)
    "landed_cost" -> stringResource(R.string.market_v3_pulse_type_landed_cost)
    "exchange_rate" -> stringResource(R.string.market_v3_pulse_type_exchange_rate)
    "inflation" -> stringResource(R.string.market_v3_pulse_type_inflation)
    else -> PulseLabels.signalTypeLabel(raw)
}

@Composable
internal fun pulseTitle(signal: MarketSignal): String {
    val metric = signal.metric.ifBlank { signal.category.orEmpty() }
    return when (metric.trim().lowercase()) {
        "reference_page_available" -> stringResource(R.string.market_v3_pulse_metric_reference)
        "vehicle_tender_count" -> stringResource(R.string.market_v3_pulse_metric_tenders)
        "document_count" -> stringResource(R.string.market_v3_pulse_metric_documents)
        "usd_lkr_spot", "usd_lkr" -> stringResource(R.string.market_v3_pulse_metric_spot)
        "ccpi_colombo" -> stringResource(R.string.market_v3_pulse_metric_ccpi_index)
        "ccpi_yoy_percent" -> stringResource(R.string.market_v3_pulse_metric_ccpi_yoy)
        else -> PulseLabels.metricLabel(metric).ifBlank { pulseTypeLabel(signal.signalType) }
            .ifBlank { stringResource(R.string.hub_pulse_detail_title) }
    }
}

@Composable
private fun pulseValue(signal: MarketSignal): String? {
    val value = signal.valueNumeric?.takeIf { it.isFinite() } ?: return null
    return when (signal.unit?.trim()?.lowercase()) {
        "boolean", "bool" -> stringResource(
            if (value > 0.0) R.string.market_v3_pulse_available else R.string.market_v3_pulse_unavailable,
        )
        else -> PulseLabels.value(signal) { mn(it) }
    }
}

@Composable
private fun pulsePeriod(signal: MarketSignal): String? {
    val year = signal.periodYear?.takeIf { it in 1..9999 } ?: return null
    val month = signal.periodMonth?.takeIf { it in 1..12 }
    return if (month == null) year.toString() else {
        YearMonth.of(year, month).format(DateTimeFormatter.ofPattern("MMM uuuu", pulseLocale()))
    }
}

@Composable
private fun pulseObservedDate(signal: MarketSignal): String? {
    val date = runCatching { LocalDate.parse(signal.observedAt.take(10)) }.getOrNull() ?: return null
    return date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(pulseLocale()))
}

@Composable
private fun pulseLocale(): Locale = ConfigurationCompat.getLocales(LocalConfiguration.current)[0] ?: Locale.getDefault()

internal fun pulseExternalUrl(raw: String?): String? = raw?.trim()?.takeIf {
    val uri = Uri.parse(it)
    (uri.scheme.equals("https", ignoreCase = true) || uri.scheme.equals("http", ignoreCase = true)) &&
        !uri.host.isNullOrBlank()
}
