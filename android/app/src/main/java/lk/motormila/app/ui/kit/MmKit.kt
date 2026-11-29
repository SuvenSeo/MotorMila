package lk.motormila.app.ui.kit

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import lk.motormila.app.R
import lk.motormila.app.ui.theme.MmColors
import lk.motormila.app.ui.theme.MmShapes
import lk.motormila.app.ui.theme.MmSpacing
import lk.motormila.app.ui.theme.MmType

/** One live number with the context that makes it trustworthy. */
@androidx.compose.runtime.Immutable
data class MmStat(
    val label: String,
    val value: String,
    /** Source, period or sample size. A number without context is not evidence. */
    val hint: String? = null,
)

/** Copy that sits on a photograph is always ivory, in both themes (web `.theme-photo`). */
/** Ivory type that sits on a photograph, in both themes. */
val HeroInk = Color(0xFFF8F5F2)
val HeroMuted = Color(0xB3F8F5F2)
val HeroFaint = Color(0x9EF8F5F2)

/**
 * Dot eyebrow — the site's one label style: a 6dp dot and a footnote-weight
 * line above a heading. Use it once per block; the dot is the rhythm marker
 * that replaces the old decorative counters.
 */
@Composable
fun MmDotEyebrow(
    text: String,
    modifier: Modifier = Modifier,
    onPhoto: Boolean = false,
    color: Color = if (onPhoto) HeroMuted else MmColors.current.brandText,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.width(6.dp).height(6.dp).clip(CircleShape).background(color))
        Text(
            text = text,
            style = MmType.current.labelS,
            color = color,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Two-tone headline: an ink lead and a muted continuation on its own line
 * (web `.pg-hero__title` / `.pg-hero__accent`). One face, no italic, no accent
 * word, no markers.
 */
@Composable
fun MmTwoToneHeading(
    lead: String,
    accent: String?,
    modifier: Modifier = Modifier,
    style: TextStyle = MmType.current.displayM,
    accentColor: Color = MmColors.current.textTertiary,
    align: TextAlign = TextAlign.Start,
) {
    Column(modifier) {
        Text(text = lead, style = style, color = MmColors.current.textPrimary, textAlign = align)
        if (!accent.isNullOrBlank()) {
            Text(text = accent, style = style, color = accentColor, textAlign = align)
        }
    }
}

enum class MmHeroSize { /** Hubs and marketing: the photo takes most of the first screen. */ Full,
    /** Tools, accounts and documents: a shorter band, so the work starts sooner. */ Short,
}

/**
 * Full-bleed photo hero — the page template every hub and marketing screen
 * opens on. Image under a two-stop scrim, then dot eyebrow, two-tone display
 * title, body copy, an optional slot (the search entry), actions and up to
 * three sourced figures, plus a live caption about what the photo shows.
 *
 * Type on the photo is ivory in both themes. [topInset] should be the height
 * of whatever chrome sits over the photo (the status bar plus a floating row),
 * so the copy never hides beneath it.
 */
@Composable
fun MmPhotoHero(
    @DrawableRes image: Int?,
    title: String,
    accent: String? = null,
    eyebrow: String? = null,
    body: String? = null,
    caption: String? = null,
    size: MmHeroSize = MmHeroSize.Full,
    imageDescription: String? = null,
    topInset: Dp = 0.dp,
    stats: List<MmStat> = emptyList(),
    modifier: Modifier = Modifier,
    slot: (@Composable () -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
) {
    val minHeight = if (size == MmHeroSize.Full) 460.dp else 300.dp
    Box(
        modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .background(MmColors.current.stage),
    ) {
        if (image != null) {
            val desc = imageDescription ?: stringResource(R.string.kit_hero_photo)
            Image(
                painter = painterResource(image),
                contentDescription = desc,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                alignment = Alignment.Center,
            )
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color(0xCC0A0908),
                            0.28f to Color(0x660A0908),
                            0.62f to Color(0x990A0908),
                            1f to Color(0xF20A0908),
                        ),
                    ),
            )
        } else {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF14110F), Color(0xFF0A0908)),
                        ),
                    ),
            )
        }
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = MmSpacing.gutter)
                .padding(top = topInset + 56.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.Bottom,
        ) {
            Column(Modifier.fillMaxWidth().weight(1f, fill = false), verticalArrangement = Arrangement.Bottom) {
                Spacer(Modifier.weight(1f, fill = size == MmHeroSize.Full))
                if (eyebrow != null) {
                    MmDotEyebrow(eyebrow, onPhoto = true, color = HeroFaint)
                    Spacer(Modifier.height(12.dp))
                }
                Text(
                    text = title,
                    style = if (size == MmHeroSize.Full) MmType.current.displayM else MmType.current.titleL,
                    color = HeroInk,
                    modifier = Modifier.semantics { heading() },
                )
                if (!accent.isNullOrBlank()) {
                    Text(
                        text = accent,
                        style = if (size == MmHeroSize.Full) MmType.current.displayM else MmType.current.titleL,
                        color = HeroMuted,
                    )
                }
                if (!body.isNullOrBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = body,
                        style = MmType.current.bodyM,
                        color = HeroMuted,
                        maxLines = if (size == MmHeroSize.Full) 4 else 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (slot != null) {
                Spacer(Modifier.height(18.dp))
                slot()
            }
            if (actions != null) {
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), content = actions)
            }
            if (stats.isNotEmpty()) {
                Spacer(Modifier.height(20.dp))
                MmStatStrip(items = stats, onPhoto = true)
            }
            if (!caption.isNullOrBlank()) {
                Spacer(Modifier.height(18.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0x33F8F5F2)))
                Spacer(Modifier.height(10.dp))
                Text(
                    text = caption,
                    style = MmType.current.caption,
                    color = HeroFaint,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Short paper band for tools, accounts and documents: eyebrow, two-tone
 * title, one paragraph. No photo, no scrim — the inputs start on the first
 * screen.
 */
@Composable
fun MmCompactHero(
    title: String,
    accent: String? = null,
    eyebrow: String? = null,
    body: String? = null,
    modifier: Modifier = Modifier,
    topInset: Dp = 0.dp,
    slot: (@Composable () -> Unit)? = null,
) {
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = MmSpacing.gutter)
            .padding(top = topInset + 12.dp, bottom = 16.dp),
    ) {
        if (eyebrow != null) {
            MmDotEyebrow(eyebrow)
            Spacer(Modifier.height(10.dp))
        }
        MmTwoToneHeading(lead = title, accent = accent, style = MmType.current.titleL)
        if (!body.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(body, style = MmType.current.bodyM, color = MmColors.current.textSecondary)
        }
        if (slot != null) {
            Spacer(Modifier.height(16.dp))
            slot()
        }
    }
}

/**
 * Two or three live figures with their sources — deliberately not a row of
 * four decorative cards. Pass no more than three; the fourth is where the
 * evidence turns into decoration.
 *
 * At large font scales (and for si/ta, whose labels run longer) the strip
 * lays out as stacked rows instead of columns, so a translated figure never
 * clips its own label.
 */
@Composable
fun MmStatStrip(
    items: List<MmStat>,
    modifier: Modifier = Modifier,
    onPhoto: Boolean = false,
) {
    val fontScale = androidx.compose.ui.platform.LocalDensity.current.fontScale
    val stacked = fontScale > 1.15f
    val shown = items.take(3)
    if (stacked) {
        Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            shown.forEach { item -> MmStatBlock(item, onPhoto) }
        }
    } else {
        Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            shown.forEach { item ->
                Box(Modifier.weight(1f)) { MmStatBlock(item, onPhoto) }
            }
        }
    }
}

@Composable
private fun MmStatBlock(item: MmStat, onPhoto: Boolean) {
    Column(Modifier.fillMaxWidth()) {
        Text(
            text = item.label.uppercase(),
            style = MmType.current.overline,
            color = if (onPhoto) HeroFaint else MmColors.current.textSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = item.value,
            style = MmType.current.title2,
            color = if (onPhoto) HeroInk else MmColors.current.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (!item.hint.isNullOrBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = item.hint,
                style = MmType.current.caption,
                color = if (onPhoto) HeroFaint else MmColors.current.textTertiary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * A page section: dot eyebrow, heading, one description, one optional action,
 * then its content. Sections are where the page's argument advances — keep
 * the header to one line of each.
 */
/**
 * Section head on its own: dot eyebrow, title and one text action. Sections
 * that own a full-bleed rail (a `LazyRow`) use this so the rail can keep the
 * screen's edge-to-edge scroll while the head stays inside the gutter.
 */
@Composable
fun MmSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    eyebrow: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = MmSpacing.gutter),
        verticalAlignment = Alignment.Bottom,
    ) {
        Column(Modifier.weight(1f)) {
            if (eyebrow != null) {
                MmDotEyebrow(eyebrow)
                Spacer(Modifier.height(8.dp))
            }
            Text(
                text = title,
                style = MmType.current.titleM,
                color = MmColors.current.textPrimary,
                modifier = Modifier.semantics { heading() },
            )
        }
        if (actionLabel != null && onAction != null) {
            lk.motormila.app.ui.components.MmButton(
                text = actionLabel,
                onClick = onAction,
                style = lk.motormila.app.ui.components.MmButtonStyle.Ghost,
                size = lk.motormila.app.ui.components.MmButtonSize.Small,
                modifier = Modifier.padding(start = 12.dp),
            )
        }
    }
}

@Composable
fun MmSection(
    title: String,
    modifier: Modifier = Modifier,
    eyebrow: String? = null,
    description: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    topPadding: Dp = MmSpacing.section,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = MmSpacing.gutter)
            .padding(top = topPadding),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                if (eyebrow != null) {
                    MmDotEyebrow(eyebrow)
                    Spacer(Modifier.height(8.dp))
                }
                Text(
                    text = title,
                    style = MmType.current.titleM,
                    color = MmColors.current.textPrimary,
                    modifier = Modifier.semantics { heading() },
                )
            }
            if (actionLabel != null && onAction != null) {
                lk.motormila.app.ui.components.MmButton(
                    text = actionLabel,
                    onClick = onAction,
                    style = lk.motormila.app.ui.components.MmButtonStyle.Ghost,
                    size = lk.motormila.app.ui.components.MmButtonSize.Small,
                    modifier = Modifier.padding(start = 12.dp),
                )
            }
        }
        if (!description.isNullOrBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(description, style = MmType.current.bodyS, color = MmColors.current.textSecondary)
        }
        Spacer(Modifier.height(14.dp))
        content()
    }
}

/** Quiet surface band behind a section (web `.pg-section--surface`). */
@Composable
fun MmSurfaceBand(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(MmShapes.lg)
            .background(MmColors.current.surfaceRaised)
            .padding(MmSpacing.cardPadding),
        content = content,
    )
}

/** Hairline rule at the page's own rhythm, for splitting sections without a card. */
@Composable
fun MmHairline(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(1.dp).background(MmColors.current.outline))
}

/** Screen gutters for a section column. */
@Composable
fun MmScreenPadding(): Modifier = Modifier.padding(horizontal = MmSpacing.gutter)

/** Accessibility label a photo hero uses when the caller supplies nothing better. */
@Composable
fun heroPhotoDescription(): String = stringResource(R.string.kit_hero_photo)

/** Photo pixels get no semantics of their own beyond the description passed in. */
@Composable
fun Modifier.heroPhotoSemantics(description: String?): Modifier =
    if (description == null) this.clearAndSetSemantics {}
    else this.semantics { contentDescription = description }

@Composable
fun MmTopBarSpacer() = Spacer(Modifier.statusBarsPadding().height(0.dp))
