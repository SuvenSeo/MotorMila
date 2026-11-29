package lk.motormila.app.ui.kit

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import lk.motormila.app.R
import lk.motormila.app.ui.components.MmButton
import lk.motormila.app.ui.components.MmButtonSize
import lk.motormila.app.ui.components.MmButtonStyle
import lk.motormila.app.ui.theme.MmColors
import lk.motormila.app.ui.theme.MmShapes
import lk.motormila.app.ui.theme.MmSpacing
import lk.motormila.app.ui.theme.MmType

/** One marketplace the index draws from, with how many ads it supplied. */
@Immutable
data class MmSourceEntry(val name: String, val count: Int, val note: String? = null)

@Immutable
data class MmResultRow(val label: String, val value: String, val emphasis: Boolean = false, val hint: String? = null)

/** One slice of a stacked breakdown bar: label, value, and the chart slot it takes. */
@Immutable
data class MmSlice(val label: String, val value: Double, val color: Color)

@Immutable
data class MmTable(val columns: List<String>, val rows: List<List<String>>)

/**
 * Source ledger: the named marketplaces and their ad counts, right-aligned on
 * tabular figures, with the total underneath. This is the block that makes
 * "12 sources" a fact instead of a claim.
 */
@Composable
fun MmSourceLedger(
    entries: List<MmSourceEntry>,
    modifier: Modifier = Modifier,
    title: String = stringResource(R.string.kit_sources_title),
    totalLabel: String? = null,
    total: Int? = null,
    note: String? = null,
) {
    val c = MmColors.current
    Column(
        modifier
            .fillMaxWidth()
            .clip(MmShapes.md)
            .background(c.surfaceRaised)
            .border(1.dp, c.outline, MmShapes.md)
            .padding(MmSpacing.cardPadding),
    ) {
        Text(
            text = title,
            style = MmType.current.labelS,
            color = c.textSecondary,
        )
        Spacer(Modifier.height(10.dp))
        entries.forEach { entry ->
            Row(
                Modifier.fillMaxWidth().heightIn(min = 32.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = entry.name,
                    style = MmType.current.bodyS,
                    color = c.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                entry.note?.let {
                    Text(
                        text = it,
                        style = MmType.current.caption,
                        color = c.textTertiary,
                        modifier = Modifier.padding(horizontal = 8.dp),
                    )
                }
                Text(
                    text = entry.count.toString(),
                    style = MmType.current.numeric,
                    color = c.textPrimary,
                    textAlign = TextAlign.End,
                )
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(c.outline))
        }
        if (total != null) {
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = totalLabel.orEmpty(),
                    style = MmType.current.labelS,
                    color = c.textSecondary,
                    modifier = Modifier.weight(1f),
                )
                Text(total.toString(), style = MmType.current.priceS, color = c.textPrimary)
            }
        }
        if (!note.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(note, style = MmType.current.caption, color = c.textTertiary)
        }
    }
}

/**
 * Method block: how a number on this screen was produced, in numbered steps.
 * Every price and score on the product gets one of these somewhere on its
 * screen or one tap away — the site's rule, kept here.
 */
@Composable
fun MmMethodBlock(
    title: String,
    steps: List<String>,
    modifier: Modifier = Modifier,
    footnote: String? = null,
) {
    val c = MmColors.current
    Column(
        modifier
            .fillMaxWidth()
            .clip(MmShapes.md)
            .background(c.surface)
            .padding(MmSpacing.cardPadding),
    ) {
        MmDotEyebrow(stringResource(R.string.kit_method_eyebrow))
        Spacer(Modifier.height(8.dp))
        Text(title, style = MmType.current.titleS, color = c.textPrimary)
        Spacer(Modifier.height(10.dp))
        steps.forEachIndexed { index, step ->
            Row(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                Text(
                    text = (index + 1).toString().padStart(2, '0'),
                    style = MmType.current.numeric,
                    color = c.textTertiary,
                    modifier = Modifier.width(28.dp),
                )
                Text(step, style = MmType.current.bodyS, color = c.textSecondary)
            }
        }
        if (!footnote.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(footnote, style = MmType.current.caption, color = c.textTertiary)
        }
    }
}

/**
 * Result panel: one headline value, a stacked bar of how it was built, then
 * the rows behind the bar. The value is the answer; the bar is why anyone
 * should believe it.
 */
@Composable
fun MmResultPanel(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    caption: String? = null,
    slices: List<MmSlice> = emptyList(),
    rows: List<MmResultRow> = emptyList(),
    footnote: String? = null,
) {
    val c = MmColors.current
    Column(
        modifier
            .fillMaxWidth()
            .clip(MmShapes.lg)
            .background(c.surfaceRaised)
            .border(1.dp, c.outline, MmShapes.lg)
            .padding(MmSpacing.cardPadding),
    ) {
        Text(
            text = label.uppercase(),
            style = MmType.current.overline,
            color = c.textSecondary,
        )
        Spacer(Modifier.height(6.dp))
        Text(value, style = MmType.current.priceHero, color = c.textPrimary)
        if (!caption.isNullOrBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(caption, style = MmType.current.caption, color = c.textTertiary)
        }
        if (slices.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            MmStackedBar(slices)
            Spacer(Modifier.height(12.dp))
            slices.forEach { slice ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.width(8.dp).height(8.dp).clip(RoundedCornerShape(2.dp)).background(slice.color))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = slice.label,
                        style = MmType.current.caption,
                        color = c.textSecondary,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        if (rows.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(c.outline))
            rows.forEach { row ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = row.label,
                            style = if (row.emphasis) MmType.current.label else MmType.current.bodyS,
                            color = if (row.emphasis) c.textPrimary else c.textSecondary,
                        )
                        row.hint?.let {
                            Text(it, style = MmType.current.caption, color = c.textTertiary)
                        }
                    }
                    Text(
                        text = row.value,
                        style = if (row.emphasis) MmType.current.priceS else MmType.current.numeric,
                        color = if (row.emphasis) c.textPrimary else c.textSecondary,
                    )
                }
            }
        }
        if (!footnote.isNullOrBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(footnote, style = MmType.current.caption, color = c.textTertiary)
        }
    }
}

/** Proportional bar: slices keep their order and never touch a legend colour outside the set. */
@Composable
fun MmStackedBar(slices: List<MmSlice>, modifier: Modifier = Modifier) {
    val positive = slices.filter { it.value > 0.0 }
    val sum = positive.sumOf { it.value }.takeIf { it > 0.0 } ?: 1.0
    Row(
        modifier
            .fillMaxWidth()
            .height(10.dp)
            .clip(RoundedCornerShape(percent = 50))
            .background(MmColors.current.surfaceHigh),
    ) {
        positive.forEach { slice ->
            Box(
                Modifier
                    .weight((slice.value / sum).toFloat().coerceAtLeast(0.02f))
                    .height(10.dp)
                    .background(slice.color),
            )
        }
    }
}

/**
 * Chart card: a titled figure that switches to the same numbers as a table.
 * The toggle is not decoration — the table is how a screen-reader user and a
 * sceptical buyer read the chart.
 */
@Composable
fun MmChartCard(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    value: String? = null,
    table: MmTable? = null,
    chart: @Composable (Modifier) -> Unit,
) {
    val c = MmColors.current
    var showTable by remember { mutableStateOf(false) }
    Column(
        modifier
            .fillMaxWidth()
            .clip(MmShapes.lg)
            .background(c.surfaceRaised)
            .border(1.dp, c.outline, MmShapes.lg)
            .padding(MmSpacing.cardPadding),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MmType.current.titleS, color = c.textPrimary)
                if (!subtitle.isNullOrBlank()) {
                    Text(subtitle, style = MmType.current.caption, color = c.textTertiary)
                }
                if (!value.isNullOrBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(value, style = MmType.current.priceM, color = c.textPrimary)
                }
            }
            if (table != null) {
                MmSegmentedToggle(
                    left = stringResource(R.string.kit_chart),
                    right = stringResource(R.string.kit_table),
                    rightSelected = showTable,
                    onSelect = { showTable = it },
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Box(Modifier.fillMaxWidth().animateContentSize()) {
            if (showTable && table != null) MmDataTable(table) else chart(Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun MmSegmentedToggle(
    left: String,
    right: String,
    rightSelected: Boolean,
    onSelect: (Boolean) -> Unit,
) {
    val c = MmColors.current
    Row(
        Modifier
            .clip(MmShapes.pill)
            .background(c.surfaceHigh)
            .padding(2.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        listOf(left to false, right to true).forEach { (label, isRight) ->
            val active = isRight == rightSelected
            Box(
                Modifier
                    .clip(MmShapes.pill)
                    .background(if (active) c.surfaceRaised else Color.Transparent)
                    .clickable(role = Role.Tab) { onSelect(isRight) }
                    .semantics { selected = active }
                    .heightIn(min = 44.dp)
                    .padding(horizontal = 12.dp, vertical = 12.dp),
            ) {
                Text(
                    text = label,
                    style = MmType.current.labelS,
                    color = if (active) c.textPrimary else c.textSecondary,
                )
            }
        }
    }
}

/** The exact figures behind a chart, in the same order. */
@Composable
fun MmDataTable(table: MmTable, modifier: Modifier = Modifier) {
    val c = MmColors.current
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
            table.columns.forEachIndexed { index, header ->
                Text(
                    text = header,
                    style = MmType.current.overline,
                    color = c.textSecondary,
                    textAlign = if (index == 0) TextAlign.Start else TextAlign.End,
                    modifier = Modifier.weight(if (index == 0) 1.4f else 1f),
                )
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(c.outline))
        table.rows.forEach { row ->
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                row.forEachIndexed { index, cell ->
                    Text(
                        text = cell,
                        style = if (index == 0) MmType.current.bodyS else MmType.current.numeric,
                        color = if (index == 0) c.textPrimary else c.textSecondary,
                        textAlign = if (index == 0) TextAlign.Start else TextAlign.End,
                        modifier = Modifier.weight(if (index == 0) 1.4f else 1f),
                    )
                }
            }
        }
    }
}

/** One quiet action row used under evidence blocks. */
@Composable
fun MmInlineAction(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) = MmButton(
    text = text,
    onClick = onClick,
    style = MmButtonStyle.Ghost,
    size = MmButtonSize.Small,
    modifier = modifier,
)

/** A labelled figure on a row — used inside [MmSourceLedger] companions. */
@Composable
fun MmKeyValueRow(label: String, value: String, modifier: Modifier = Modifier, emphasis: Boolean = false) {
    val c = MmColors.current
    Row(modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            style = if (emphasis) MmType.current.label else MmType.current.bodyS,
            color = if (emphasis) c.textPrimary else c.textSecondary,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = if (emphasis) MmType.current.priceS else MmType.current.numeric,
            color = if (emphasis) c.textPrimary else c.textSecondary,
        )
    }
}
