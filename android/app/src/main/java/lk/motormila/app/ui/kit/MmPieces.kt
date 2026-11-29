package lk.motormila.app.ui.kit

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import lk.motormila.app.ui.theme.MmColors
import lk.motormila.app.ui.theme.MmMotion
import lk.motormila.app.ui.theme.MmShapes
import lk.motormila.app.ui.theme.MmSpacing
import lk.motormila.app.ui.theme.MmType

private val PhotoInk = Color(0xFFF8F5F2)
private val PhotoMuted = Color(0xCCF8F5F2)

/**
 * Photo card: a real photograph with a scrim and a caption on it, for makes,
 * districts, categories and tools. The photo is the card; nothing sits in a
 * separate tile behind it.
 */
@Composable
fun MmPhotoCard(
    @DrawableRes image: Int?,
    title: String,
    modifier: Modifier = Modifier,
    eyebrow: String? = null,
    meta: String? = null,
    ratio: Float = 4f / 3f,
    onClick: (() -> Unit)? = null,
) {
    val c = MmColors.current
    Box(
        modifier
            .fillMaxWidth()
            .aspectRatio(ratio)
            .clip(MmShapes.lg)
            .background(c.stage)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button) { onClick() } else Modifier),
    ) {
        if (image != null) {
            Image(
                painter = painterResource(image),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color(0x33000000),
                        0.45f to Color(0x1A000000),
                        1f to Color(0xD9000000),
                    ),
                ),
        )
        Column(
            Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(14.dp),
        ) {
            if (eyebrow != null) {
                Text(
                    text = eyebrow.uppercase(),
                    style = MmType.current.overline,
                    color = PhotoMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
            }
            Text(
                text = title,
                style = MmType.current.titleS,
                color = PhotoInk,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (meta != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = meta,
                    style = MmType.current.caption,
                    color = PhotoMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** One question and its answer, as a native disclosure row. */
@androidx.compose.runtime.Immutable
data class MmFaq(val question: String, val answer: String)

/**
 * FAQ list: native disclosure rows, one open at a time. The site emits
 * FAQPage structured data for these; the app keeps the same words, in the
 * same order, above the same link.
 */
@Composable
fun MmFaqList(
    items: List<MmFaq>,
    modifier: Modifier = Modifier,
) {
    val c = MmColors.current
    var open by remember { mutableStateOf<Int?>(null) }
    Column(modifier.fillMaxWidth()) {
        items.forEachIndexed { index, item ->
            val expanded = open == index
            Column(
                Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button) { open = if (expanded) null else index }
                    .heightIn(min = 48.dp)
                    .padding(vertical = 14.dp),
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = item.question,
                        style = MmType.current.label,
                        color = c.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        imageVector = Icons.Filled.ExpandMore,
                        contentDescription = null,
                        tint = c.textTertiary,
                        modifier = Modifier.rotate(if (expanded) 180f else 0f).width(20.dp).height(20.dp),
                    )
                }
                AnimatedVisibility(
                    visible = expanded,
                    enter = fadeIn(tween(if (MmMotion.reduced) 0 else 160)),
                    exit = fadeOut(tween(if (MmMotion.reduced) 0 else 120)),
                ) {
                    Text(
                        text = item.answer,
                        style = MmType.current.bodyS,
                        color = c.textSecondary,
                        modifier = Modifier.padding(top = 8.dp, end = 24.dp),
                    )
                }
            }
            if (index != items.lastIndex) {
                Box(Modifier.fillMaxWidth().height(1.dp).background(c.outline))
            }
        }
    }
}

/**
 * Report tabs: a scrollable pill row that sticks under the top bar on long
 * report pages and marks the section in view with an ink underline (web
 * `ReportLayout` pill tabs).
 */
@Composable
fun MmReportTabs(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = MmColors.current
    val scroll = rememberScrollState()
    Row(
        modifier
            .fillMaxWidth()
            .horizontalScroll(scroll)
            .padding(horizontal = MmSpacing.gutter, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        tabs.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            val bg by animateColorAsState(
                if (selected) c.textPrimary else Color.Transparent,
                tween(if (MmMotion.reduced) 0 else MmMotion.Fast),
                label = "report-tab",
            )
            Box(
                Modifier
                    .clip(MmShapes.pill)
                    .background(bg)
                    .border(
                        1.dp,
                        if (selected) Color.Transparent else c.outline,
                        MmShapes.pill,
                    )
                    .clickable(role = Role.Tab) { onSelect(index) }
                    .semantics { role = Role.Tab }
                    .heightIn(min = 44.dp)
                    .padding(horizontal = 14.dp, vertical = 11.dp),
            ) {
                Text(
                    text = label,
                    style = MmType.current.labelS,
                    color = if (selected) c.background else c.textSecondary,
                    maxLines = 1,
                )
            }
        }
    }
}

/** One entry in a document's table of contents. */
@androidx.compose.runtime.Immutable
data class MmTocEntry(val title: String, val onClick: () -> Unit)

/**
 * "On this page" list for documents and legal pages: a collapsible list on
 * phones, so a long document stays navigable without a permanent rail.
 */
@Composable
fun MmDocumentToc(
    entries: List<MmTocEntry>,
    modifier: Modifier = Modifier,
    title: String = "On this page",
) {
    val c = MmColors.current
    var expanded by remember { mutableStateOf(false) }
    Column(
        modifier
            .fillMaxWidth()
            .clip(MmShapes.md)
            .border(1.dp, c.outline, MmShapes.md)
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable(role = Role.Button) { expanded = !expanded },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MmType.current.labelS,
                color = c.textPrimary,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            Icon(
                imageVector = Icons.Filled.ExpandMore,
                contentDescription = null,
                tint = c.textTertiary,
                modifier = Modifier.rotate(if (expanded) 180f else 0f).width(20.dp).height(20.dp),
            )
        }
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn(tween(if (MmMotion.reduced) 0 else 160)),
            exit = fadeOut(tween(if (MmMotion.reduced) 0 else 120)),
        ) {
            Column(Modifier.fillMaxWidth().padding(top = 6.dp)) {
                entries.forEach { entry ->
                    Text(
                        text = entry.title,
                        style = MmType.current.bodyS,
                        color = c.brandText,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable(role = Role.Button) { entry.onClick() }
                            .padding(vertical = 14.dp),
                    )
                }
            }
        }
    }
}

/**
 * Tool layout: the inputs first, the result underneath them, and one floating
 * summary bar that jumps to the result — the phone translation of the web
 * `ToolLayout` (inputs left, sticky result right).
 */
@Composable
fun MmToolLayout(
    summaryLabel: String,
    summaryValue: String,
    modifier: Modifier = Modifier,
    inputs: @Composable () -> Unit,
    result: @Composable () -> Unit,
) {
    val c = MmColors.current
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    val reduced = MmMotion.reduced
    var resultTop by remember { mutableStateOf(0) }
    Box(modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
            inputs()
            Box(
                Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { resultTop = it.positionInParent().y.roundToInt() },
            ) {
                result()
            }
            Spacer(Modifier.height(96.dp))
        }
        Row(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = MmSpacing.gutter, vertical = 12.dp)
                .clip(MmShapes.pill)
                .background(c.textPrimary)
                .clickable(role = Role.Button) {
                    scope.launch {
                        if (reduced) scroll.scrollTo(resultTop) else scroll.animateScrollTo(resultTop)
                    }
                }
                .semantics { contentDescription = summaryLabel }
                .padding(horizontal = 18.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = summaryLabel,
                style = MmType.current.labelS,
                color = c.background,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(summaryValue, style = MmType.current.priceS, color = c.background)
        }
    }
}

/** Empty panel: a photo, one sentence, one action (web `EmptyPanel`). */
@Composable
fun MmPhotoEmptyPanel(
    @DrawableRes image: Int?,
    message: String,
    actionLabel: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
) {
    val c = MmColors.current
    Column(
        modifier
            .fillMaxWidth()
            .clip(MmShapes.lg)
            .background(c.surfaceRaised)
            .border(1.dp, c.outline, MmShapes.lg),
    ) {
        if (image != null) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 160.dp)
                    .aspectRatio(16f / 9f)
                    .background(c.surfaceHigh),
            ) {
                Image(
                    painter = painterResource(image),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    alpha = 0.9f,
                )
            }
        }
        Column(Modifier.padding(MmSpacing.cardPadding)) {
            if (title != null) {
                Text(title, style = MmType.current.titleS, color = c.textPrimary)
                Spacer(Modifier.height(4.dp))
            }
            Text(message, style = MmType.current.bodyS, color = c.textSecondary)
            Spacer(Modifier.height(14.dp))
            lk.motormila.app.ui.components.MmButton(
                text = actionLabel,
                onClick = onAction,
                style = lk.motormila.app.ui.components.MmButtonStyle.Secondary,
                size = lk.motormila.app.ui.components.MmButtonSize.Small,
            )
        }
    }
}

/** Rounded scrubber for cards that lead with a photo and one line under it. */
@Composable
fun MmRatingPill(text: String, positive: Boolean, modifier: Modifier = Modifier) {
    val c = MmColors.current
    val container = if (positive) c.dealGoodContainer else c.dealHighContainer
    val content = if (positive) c.onDealGood else c.onDealHigh
    Box(
        modifier
            .clip(RoundedCornerShape(6.dp))
            .background(container)
            .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        Text(text, style = MmType.current.caption, color = content, maxLines = 1)
    }
}
