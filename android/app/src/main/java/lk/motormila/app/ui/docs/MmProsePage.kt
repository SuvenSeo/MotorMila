package lk.motormila.app.ui.docs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import lk.motormila.app.R
import lk.motormila.app.ui.common.MmScreen
import lk.motormila.app.ui.kit.MmCompactHero
import lk.motormila.app.ui.kit.MmDocumentToc
import lk.motormila.app.ui.kit.MmHairline
import lk.motormila.app.ui.kit.MmTocEntry
import lk.motormila.app.ui.theme.MmColors
import lk.motormila.app.ui.theme.MmMotion
import lk.motormila.app.ui.theme.MmShapes
import lk.motormila.app.ui.theme.MmSpacing
import lk.motormila.app.ui.theme.MmType

/**
 * A content document: compact hero, a collapsible "On this page" list, prose
 * at a readable measure (about 68 characters), then the last-updated line.
 *
 * The [content] block supplies the sections. When [toc] is non-empty it must
 * add exactly one list item per TOC entry, in the same order: the hero and
 * the TOC take the first two items, so entry *n* scrolls to item *n + 2*.
 */
@Composable
internal fun MmProsePage(
    screenTitle: String,
    title: String,
    eyebrow: String,
    body: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    accent: String? = null,
    toc: List<String> = emptyList(),
    updated: String? = null,
    content: LazyListScope.() -> Unit,
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val reduced = MmMotion.reduced
    val measure = rememberTextMeasurer()
        .measure(AnnotatedString("0".repeat(68)), style = MmType.current.bodyM, softWrap = false)
        .size.width
    val maxColumnWidth = with(LocalDensity.current) { measure.toDp() } + MmSpacing.gutter * 2

    MmScreen(title = screenTitle, onBack = onBack, largeTitle = false, modifier = modifier) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier.widthIn(max = maxColumnWidth).fillMaxSize(),
                state = listState,
                contentPadding = PaddingValues(bottom = MmSpacing.section),
                verticalArrangement = Arrangement.spacedBy(MmSpacing.lg),
            ) {
                item(key = "prose-hero") {
                    MmCompactHero(title = title, accent = accent, eyebrow = eyebrow, body = body)
                }
                if (toc.isNotEmpty()) {
                    item(key = "prose-toc") {
                        MmDocumentToc(
                            entries = toc.mapIndexed { index, label ->
                                MmTocEntry(label) {
                                    scope.launch {
                                        if (reduced) listState.scrollToItem(index + 2)
                                        else listState.animateScrollToItem(index + 2)
                                    }
                                }
                            },
                            modifier = Modifier.padding(horizontal = MmSpacing.gutter),
                            title = stringResource(R.string.document_v3_toc),
                        )
                    }
                }
                content()
                if (updated != null) {
                    item(key = "prose-updated") {
                        Column(Modifier.fillMaxWidth().padding(horizontal = MmSpacing.gutter)) {
                            MmHairline()
                            Spacer(Modifier.height(MmSpacing.md))
                            Text(updated, style = MmType.current.caption, color = MmColors.current.textSecondary)
                        }
                    }
                }
            }
        }
    }
}

/** Body paragraphs at the document's measure. */
@Composable
internal fun MmProse(paragraphs: List<String>, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(MmSpacing.md)) {
        paragraphs.forEach { paragraph ->
            Text(paragraph, style = MmType.current.bodyM, color = MmColors.current.textPrimary)
        }
    }
}

enum class MmBulletMarker { Dot, Index, Caution }

/**
 * A hairline list — the web's `HairlineList`: dot markers, two-digit indices,
 * or the amber caution triangle for "check this first" lines.
 */
@Composable
internal fun MmBulletList(
    items: List<String>,
    modifier: Modifier = Modifier,
    marker: MmBulletMarker = MmBulletMarker.Dot,
) {
    val c = MmColors.current
    Column(modifier.fillMaxWidth()) {
        MmHairline()
        items.forEachIndexed { index, item ->
            Row(
                Modifier.fillMaxWidth().padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(MmSpacing.md),
            ) {
                when (marker) {
                    MmBulletMarker.Dot -> Box(
                        Modifier.padding(top = 8.dp).size(6.dp).clip(CircleShape).background(c.brandText),
                    )
                    MmBulletMarker.Index -> Text(
                        text = (index + 1).toString().padStart(2, '0'),
                        style = MmType.current.numeric,
                        color = c.textTertiary,
                    )
                    MmBulletMarker.Caution -> androidx.compose.material3.Icon(
                        imageVector = Icons.Filled.WarningAmber,
                        contentDescription = null,
                        tint = c.caution,
                        modifier = Modifier.padding(top = 2.dp).size(16.dp),
                    )
                }
                Text(item, style = MmType.current.bodyM, color = c.textPrimary, modifier = Modifier.weight(1f))
            }
            MmHairline()
        }
    }
}

/** The web's pull-quote: a brand rule on the left and one sentence at heading size. */
@Composable
internal fun MmCallout(text: String, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .padding(vertical = MmSpacing.sm),
        horizontalArrangement = Arrangement.spacedBy(MmSpacing.lg),
    ) {
        Box(Modifier.width(2.dp).fillMaxHeight().background(MmColors.current.brandText))
        Text(text, style = MmType.current.titleS, color = MmColors.current.textPrimary)
    }
}

/** A tappable link line that keeps a 48dp target and shows where it goes. */
@Composable
internal fun MmLinkRow(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: String? = "→",
) {
    val c = MmColors.current
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = MmSpacing.touch)
            .clip(MmShapes.sm)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MmSpacing.sm),
    ) {
        Text(label, style = MmType.current.label, color = c.brandText, modifier = Modifier.weight(1f))
        if (trailing != null) Text(trailing, style = MmType.current.label, color = c.brandText)
    }
}

/** A monospace block that can be selected and copied (a user agent, a reference). */
@Composable
internal fun MmCodeBox(text: String, modifier: Modifier = Modifier) {
    val c = MmColors.current
    SelectionContainer {
        Text(
            text = text,
            style = MmType.current.bodyS.copy(fontFamily = FontFamily.Monospace),
            color = c.textPrimary,
            modifier = modifier
                .fillMaxWidth()
                .clip(MmShapes.sm)
                .background(c.surfaceHigh)
                .border(1.dp, c.outline, MmShapes.sm)
                .padding(horizontal = 12.dp, vertical = 10.dp),
        )
    }
}

private val BoldRun = Regex("""\*\*([^*]+)\*\*""")

/**
 * The site's inline **bold** runs, as an annotated string, so emphasis keeps
 * its place inside a translated sentence.
 */
@Composable
internal fun mmBoldMarkup(text: String): AnnotatedString {
    val c = MmColors.current
    val accent = SpanStyle(fontWeight = FontWeight.SemiBold, color = c.textPrimary)
    return buildAnnotatedString {
        var cursor = 0
        BoldRun.findAll(text).forEach { match ->
            append(text.substring(cursor, match.range.first))
            pushStyle(accent)
            append(match.groupValues[1])
            popStyle()
            cursor = match.range.last + 1
        }
        append(text.substring(cursor))
    }
}

/** A paragraph that supports the site's `**bold**` runs. */
@Composable
internal fun MmBoldParagraph(text: String) {
    Text(mmBoldMarkup(text), style = MmType.current.bodyM, color = MmColors.current.textPrimary)
}
