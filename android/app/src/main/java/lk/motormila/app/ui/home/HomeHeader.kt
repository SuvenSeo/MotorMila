package lk.motormila.app.ui.home

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.Image
import kotlinx.coroutines.delay
import lk.motormila.app.R
import lk.motormila.app.core.format.LkrFormat
import lk.motormila.app.ui.components.MmPriceFormat
import lk.motormila.app.domain.model.DistrictStat
import lk.motormila.app.ui.components.BrandLogo
import lk.motormila.app.ui.components.BrandLogoSize
import lk.motormila.app.ui.components.MmIconButton
import lk.motormila.app.ui.components.MmIconButtonStyle
import lk.motormila.app.ui.theme.mmPress
import lk.motormila.app.ui.kit.HeroInk
import lk.motormila.app.ui.kit.HeroMuted
import lk.motormila.app.ui.kit.MmDotEyebrow
import lk.motormila.app.ui.kit.MmHeroArt
import lk.motormila.app.ui.theme.MmMotion
import lk.motormila.app.ui.theme.MmShapes
import lk.motormila.app.ui.theme.MmSpacing
import lk.motormila.app.ui.theme.MmType

private const val HERO_HEIGHT_DP = 520

/**
 * Home top row: brand lockup plus the price-alerts entry. [onPhoto] renders
 * the ivory lockup and a hairline icon button, because on Home this row sits
 * on the district photograph.
 */
@Composable
fun HomeTopRow(
    onAlertsClick: () -> Unit,
    modifier: Modifier = Modifier,
    onPhoto: Boolean = false,
) {
    Row(
        modifier
            .fillMaxWidth()
            .padding(start = MmSpacing.gutter, end = 8.dp, top = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BrandLogo(size = BrandLogoSize.NAV, onDark = onPhoto, modifier = Modifier.weight(1f))
        MmIconButton(
            icon = Icons.Outlined.NotificationsNone,
            contentDescription = stringResource(R.string.mm_tools_alerts),
            onClick = onAlertsClick,
            style = if (onPhoto) MmIconButtonStyle.Glass else MmIconButtonStyle.Filled,
        )
    }
}

/**
 * Search entry over the photograph: one field, whole width, 52dp, translucent
 * ink with a hairline edge. It opens the search screen rather than typing
 * inline, so the hero stays a photograph rather than a form.
 */
@Composable
fun HomeSearchEntry(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(MmShapes.md)
            .background(Color(0x33F8F5F2))
            .border(1.dp, Color(0x3DF8F5F2), MmShapes.md)
            .mmPress(interaction)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = Icons.Outlined.Search,
            contentDescription = null,
            tint = HeroMuted,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = stringResource(R.string.mm_home_search_hint),
            style = MmType.current.bodyM,
            color = HeroMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Home hero: the live market as evidence, one district at a time.
 *
 * A full-bleed pager over the districts we hold photographs for. Every slide
 * is captioned with that district's own numbers — ad count, median asking,
 * most-listed model — and opens its district page, so the photograph always
 * leads somewhere real. Brand row, search entry and page dots sit in fixed
 * overlays so they never move between slides.
 */
@Composable
fun HomeHeroCarousel(
    districts: List<DistrictStat>,
    totalListings: Int,
    sourceCount: Int,
    new24h: Int,
    onDistrictClick: (String) -> Unit,
    onSearchClick: () -> Unit,
    onAlertsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Only districts we hold a real photograph for: a slide never captions
    // one town with another town's picture.
    val slides = remember(districts) {
        districts
            .filter { it.count > 0 && MmHeroArt.hasOwnPhoto(it.district) }
            .sortedByDescending { it.count }
            .take(4)
    }
    val pages = if (slides.isEmpty()) 1 else slides.size
    val pagerState = rememberPagerState(pageCount = { pages })
    val reducedMotion = MmMotion.reduced
    val statusTop = androidx.compose.foundation.layout.WindowInsets.statusBars
        .asPaddingValues().calculateTopPadding()

    LaunchedEffect(pages, reducedMotion) {
        if (pages <= 1 || reducedMotion) return@LaunchedEffect
        while (true) {
            delay(7000)
            val next = (pagerState.currentPage + 1) % pages
            pagerState.animateScrollToPage(next)
        }
    }

    Box(
        modifier
            .fillMaxWidth()
            .height(HERO_HEIGHT_DP.dp)
            .background(Color(0xFF0A0908)),
    ) {
        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
            val district = slides.getOrNull(page)
            HeroSlide(
                district = district,
                totalListings = totalListings,
                sourceCount = sourceCount,
                new24h = new24h,
                onDistrictClick = onDistrictClick,
            )
        }

        Column(
            Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(top = statusTop),
        ) {
            HomeTopRow(onAlertsClick = onAlertsClick, onPhoto = true)
        }

        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = MmSpacing.gutter)
                .padding(bottom = 16.dp),
        ) {
            HomeSearchEntry(onClick = onSearchClick)
            Spacer(Modifier.height(12.dp))
            PagerDots(count = pages, current = pagerState.currentPage)
        }
    }
}

@Composable
private fun HeroSlide(
    district: DistrictStat?,
    totalListings: Int,
    sourceCount: Int,
    new24h: Int,
    onDistrictClick: (String) -> Unit,
) {
    val hasOwn = district != null && MmHeroArt.hasOwnPhoto(district.district)
    val photo: Int? = if (hasOwn) MmHeroArt.forDistrict(district?.district) else null
    Box(Modifier.fillMaxSize()) {
        if (photo != null) {
            Image(
                painter = painterResource(photo),
                contentDescription = null,
                modifier = Modifier.fillMaxSize().clearAndSetSemantics {},
                contentScale = ContentScale.Crop,
            )
        } else {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(Color(0xFF16110D), Color(0xFF0A0908)))),
            )
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color(0xA6000000),
                        0.30f to Color(0x3D000000),
                        0.62f to Color(0x99000000),
                        1f to Color(0xF2000000),
                    ),
                ),
        )
        Column(
            Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = MmSpacing.gutter)
                .padding(bottom = 92.dp)
                .then(
                    if (district != null) {
                        Modifier.clickable(role = Role.Button) { onDistrictClick(district.district) }
                    } else {
                        Modifier
                    },
                ),
        ) {
            if (district != null) {
                MmDotEyebrow(
                    text = stringResource(R.string.mm_hero_live_district),
                    onPhoto = true,
                    color = HeroMuted,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = district.district,
                    style = MmType.current.displayL,
                    color = HeroInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = stringResource(R.string.mm_hero_accent),
                    style = MmType.current.titleL,
                    color = HeroMuted,
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = districtCaption(district),
                    style = MmType.current.caption,
                    color = HeroMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            } else {
                MmDotEyebrow(
                    text = stringResource(R.string.mm_hero_eyebrow_fallback),
                    onPhoto = true,
                    color = HeroMuted,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.mm_home_title),
                    style = MmType.current.displayL,
                    color = HeroInk,
                    modifier = Modifier.semantics { heading() },
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.mm_home_sub),
                    style = MmType.current.bodyM,
                    color = HeroMuted,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = stringResource(
                        R.string.mm_hero_caption_fallback,
                        LkrFormat.count(totalListings),
                        sourceCount,
                        LkrFormat.count(new24h),
                    ),
                    style = MmType.current.caption,
                    color = HeroMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private fun districtCaption(d: DistrictStat): String {
    val parts = mutableListOf<String>()
    parts += LkrFormat.count(d.count) + " ads"
    d.medianPriceLkr?.let { parts += "median " + MmPriceFormat.compact(it) }
    val model = listOfNotNull(d.topMake, d.topModel).joinToString(" ").trim()
    if (model.isNotBlank()) parts += "most listed " + model
    return parts.joinToString(" · ")
}

/** Page dots: the active slide is an ivory pill, the rest are small dots. */
@Composable
private fun PagerDots(count: Int, current: Int) {
    if (count <= 1) {
        Spacer(Modifier.height(12.dp))
        return
    }
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(count) { index ->
            val active = index == current
            val width by animateDpAsState(
                if (active) 20.dp else 6.dp,
                label = "dot",
            )
            Box(
                Modifier
                    .padding(horizontal = 3.dp)
                    .width(width)
                    .height(6.dp)
                    .clip(RoundedCornerShape(percent = 50))
                    .background(if (active) HeroInk else Color(0x66F8F5F2)),
            )
        }
    }
}
