package lk.motormila.app.ui.district

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import lk.motormila.app.R
import lk.motormila.app.core.format.LkrFormat
import lk.motormila.app.core.format.formatPct
import lk.motormila.app.domain.model.DistrictVelocity
import lk.motormila.app.ui.common.MmScreen
import lk.motormila.app.ui.common.mn
import lk.motormila.app.ui.components.ErrorState
import lk.motormila.app.ui.components.ListingCard
import lk.motormila.app.ui.components.LoadingSkeletonCard
import lk.motormila.app.ui.components.MmButton
import lk.motormila.app.ui.components.OfflineBanner
import lk.motormila.app.ui.kit.MmChartCard
import lk.motormila.app.ui.kit.MmHairline
import lk.motormila.app.ui.kit.MmHeroArt
import lk.motormila.app.ui.kit.MmPhotoEmptyPanel
import lk.motormila.app.ui.kit.MmPhotoHero
import lk.motormila.app.ui.kit.MmSection
import lk.motormila.app.ui.kit.MmSectionHeader
import lk.motormila.app.ui.kit.MmStat
import lk.motormila.app.ui.kit.MmTable
import lk.motormila.app.ui.theme.MmColors
import lk.motormila.app.ui.theme.MmMotion
import lk.motormila.app.ui.theme.MmShapes
import lk.motormila.app.ui.theme.MmSpacing
import lk.motormila.app.ui.theme.MmType
import lk.motormila.app.ui.theme.rememberHaptics

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DistrictHubScreen(
    onBack: () -> Unit,
    onListingClick: (Int) -> Unit,
    onModelClick: (make: String, model: String) -> Unit,
    onSeeAllSearch: (district: String) -> Unit,
    onDistrictClick: (district: String) -> Unit = {},
    viewModel: DistrictHubViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snacks = remember { SnackbarHostState() }
    val reducedMotion = MmMotion.reduced
    val haptics = rememberHaptics()
    val refreshCd = stringResource(R.string.district_hub_cd_refresh)
    val displayName = state.displayName.ifBlank { stringResource(R.string.district_hub_eyebrow) }
    val gutter = Modifier.padding(horizontal = MmSpacing.gutter)
    val refresh = { viewModel.onEvent(DistrictHubUiEvent.Refresh) }
    val browse = {
        if (!reducedMotion) haptics.tick()
        onSeeAllSearch(state.searchDistrict)
    }
    val photoDistrict = districtMatchKey(state.searchDistrict)
        .takeIf { it in setOf("colombo", "kandy", "galle", "gampaha") }
    val photo = MmHeroArt.forDistrict(photoDistrict)

    LaunchedEffect(state.error) {
        val message = state.error
        if (message != null && state.hasContent) {
            snacks.showSnackbar(message)
            viewModel.onEvent(DistrictHubUiEvent.DismissError)
        }
    }

    MmScreen(
        title = displayName,
        onBack = {
            if (!reducedMotion) haptics.tick()
            onBack()
        },
        snackbarHostState = snacks,
        largeTitle = false,
    ) {
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = refresh,
            modifier = Modifier.fillMaxSize().background(MmColors.current.background)
                .semantics { contentDescription = refreshCd },
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(MmSpacing.lg),
            ) {
                item { DistrictHero(state, displayName, photo, hasOwnPhoto = MmHeroArt.hasOwnPhoto(photoDistrict)) }
                if (state.offline) item { OfflineBanner(visible = true, modifier = gutter) }
                when {
                    state.isLoading -> items(4) { LoadingSkeletonCard(modifier = gutter) }
                    state.error != null && !state.hasContent -> item {
                        ErrorState(
                            message = state.error ?: stringResource(R.string.district_hub_error_title),
                            onRetry = refresh,
                            modifier = gutter,
                        )
                    }
                    !state.hasContent -> item {
                        MmPhotoEmptyPanel(
                            image = photo,
                            title = stringResource(R.string.district_hub_empty_title),
                            message = stringResource(R.string.district_hub_empty_body),
                            actionLabel = stringResource(R.string.district_hub_retry),
                            onAction = refresh,
                            modifier = gutter,
                        )
                    }
                    else -> {
                        item {
                            MmSectionHeader(
                                title = stringResource(R.string.district_hub_recent),
                                eyebrow = stringResource(R.string.district_hub_live_inventory),
                            )
                        }
                        if (state.listings.isEmpty()) item {
                            MmPhotoEmptyPanel(
                                image = photo,
                                title = stringResource(R.string.district_hub_empty_title),
                                message = stringResource(R.string.district_hub_empty_body),
                                actionLabel = stringResource(R.string.district_hub_browse, displayName),
                                onAction = browse,
                                modifier = gutter,
                            )
                        }
                        items(state.listings, key = { it.id }) { listing ->
                            ListingCard(
                                listing = listing,
                                isWatched = listing.id in state.watchedIds,
                                onClick = {
                                    if (!reducedMotion) haptics.tick()
                                    onListingClick(listing.id)
                                },
                                onWatchToggle = { viewModel.onEvent(DistrictHubUiEvent.ToggleWatch(listing)) },
                                modifier = gutter,
                            )
                        }
                        if (state.listings.isNotEmpty()) item {
                            MmButton(
                                text = stringResource(R.string.district_hub_browse, displayName),
                                onClick = browse,
                                modifier = gutter.fillMaxWidth(),
                            )
                        }
                        val models = state.insight?.topModels.orEmpty()
                        if (models.isNotEmpty()) item {
                            MmSection(
                                title = stringResource(R.string.district_hub_popular, displayName),
                                eyebrow = stringResource(R.string.district_hub_models),
                            ) {
                                LedgerHeading(first = stringResource(R.string.discovery_models_name))
                                models.forEach { model ->
                                    LedgerRow(
                                        name = listOf(model.make, model.model).filter { it.isNotBlank() }.joinToString(" "),
                                        count = model.listingCount,
                                        average = model.avgPriceLkr,
                                    ) {
                                        if (!reducedMotion) haptics.tick()
                                        onModelClick(model.make, model.model)
                                    }
                                }
                                MmHairline()
                            }
                        }
                        if (state.nearby.isNotEmpty()) item {
                            MmSection(
                                title = stringResource(R.string.district_hub_nearby),
                                eyebrow = stringResource(R.string.district_hub_nearby_eyebrow),
                                description = stringResource(R.string.discovery_district_ledger_body),
                            ) {
                                LedgerHeading(first = stringResource(R.string.discovery_district_chart_area))
                                state.nearby.forEach { district ->
                                    LedgerRow(
                                        name = district.district,
                                        count = district.count,
                                        average = district.avgPriceLkr,
                                        hint = district.new7dCount?.takeIf { it > 0 }?.let {
                                            stringResource(R.string.district_hub_new_7d, it)
                                        },
                                    ) {
                                        if (!reducedMotion) haptics.tick()
                                        onDistrictClick(district.district)
                                    }
                                }
                                MmHairline()
                            }
                        }
                        if (state.velocityTop.isNotEmpty()) item { DistrictVelocitySection(state.velocityTop) }
                    }
                }
                item { Spacer(Modifier.height(MmSpacing.xxl)) }
            }
        }
    }
}

@Composable
private fun DistrictHero(state: DistrictHubUiState, displayName: String, photo: Int, hasOwnPhoto: Boolean) {
    val insight = state.insight
    val na = stringResource(R.string.discovery_unavailable)
    val median = insight?.medianPriceLkr?.takeIf { it > 0 }?.let { mn(it) }
    val count = insight?.listingCount?.let { LkrFormat.count(it) }
    val top = insight?.topModels?.maxByOrNull { it.listingCount }
    val topName = top?.let { listOf(it.make, it.model).filter(String::isNotBlank).joinToString(" ") }
    val caption = if (hasOwnPhoto && median != null && count != null) {
        if (topName != null) stringResource(R.string.discovery_district_photo_caption, median, count, topName)
        else stringResource(R.string.discovery_district_photo_caption_short, median, count)
    } else null

    MmPhotoHero(
        image = photo,
        title = displayName,
        accent = stringResource(R.string.discovery_asking_accent),
        eyebrow = stringResource(R.string.district_hub_eyebrow),
        body = stringResource(R.string.district_hub_description, displayName),
        caption = caption,
        stats = if (insight == null) emptyList() else listOf(
            MmStat(
                stringResource(R.string.discovery_median_asking), median ?: na, stringResource(R.string.discovery_middle_ad),
            ),
            MmStat(stringResource(R.string.discovery_ad_count), count ?: na, stringResource(R.string.discovery_public_ads)),
            MmStat(
                stringResource(R.string.discovery_district_top),
                topName ?: na,
                top?.let { stringResource(R.string.discovery_district_model_sample, it.listingCount) }
                    ?: stringResource(R.string.discovery_live_ads),
            ),
        ),
    )
    insight?.changePct30d?.let {
        Text(
            stringResource(R.string.district_hub_change_30d, formatPct(it)),
            style = MmType.current.bodyS,
            color = MmColors.current.textSecondary,
            modifier = Modifier.padding(horizontal = MmSpacing.gutter, vertical = MmSpacing.sm),
        )
    }
}

@Composable
private fun LedgerHeading(first: String) {
    val t = MmType.current.caption
    val c = MmColors.current.textSecondary
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(MmSpacing.sm)) {
        Text(first, style = t, color = c, modifier = Modifier.weight(1.45f))
        Text(stringResource(R.string.discovery_ad_count), style = t, color = c, textAlign = TextAlign.End, modifier = Modifier.weight(0.75f))
        Text(stringResource(R.string.discovery_average_asking), style = t, color = c, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun LedgerRow(name: String, count: Int, average: Double?, hint: String? = null, onClick: () -> Unit) {
    val c = MmColors.current
    val t = MmType.current
    MmHairline()
    Row(
        Modifier.fillMaxWidth().heightIn(min = MmSpacing.touch).clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = MmSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MmSpacing.sm),
    ) {
        Column(Modifier.weight(1.45f)) {
            Text(name, style = t.label, color = c.brandText)
            if (hint != null) Text(hint, style = t.caption, color = c.textSecondary)
        }
        Text(LkrFormat.count(count), style = t.numeric, color = c.textPrimary, textAlign = TextAlign.End, modifier = Modifier.weight(0.75f))
        Text(
            average?.takeIf { it > 0 }?.let { mn(it) } ?: stringResource(R.string.discovery_unavailable),
            style = t.numeric,
            color = c.textPrimary,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun DistrictVelocitySection(points: List<DistrictVelocity>) {
    val c = MmColors.current
    val t = MmType.current
    val scale = (points.maxOfOrNull { it.listingCount } ?: 0).coerceAtLeast(1)
    MmSection(
        title = stringResource(R.string.district_velocity_title),
        eyebrow = stringResource(R.string.district_velocity_eyebrow),
        description = stringResource(R.string.district_velocity_sub),
    ) {
        MmChartCard(
            title = stringResource(R.string.discovery_ad_count),
            subtitle = stringResource(R.string.discovery_live_ads),
            table = MmTable(
                columns = listOf(stringResource(R.string.discovery_district_chart_area), stringResource(R.string.discovery_ad_count)),
                rows = points.map { listOf(it.district, LkrFormat.count(it.listingCount)) },
            ),
        ) { modifier ->
            Column(modifier, verticalArrangement = Arrangement.spacedBy(MmSpacing.md)) {
                points.forEach { point ->
                    Column(verticalArrangement = Arrangement.spacedBy(MmSpacing.xs)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(MmSpacing.sm)) {
                            Text(point.district, style = t.bodyS, color = c.textPrimary, modifier = Modifier.weight(1f))
                            Text(LkrFormat.count(point.listingCount), style = t.numeric, color = c.textSecondary)
                        }
                        Box(Modifier.fillMaxWidth().height(MmSpacing.sm).clip(MmShapes.sm).background(c.surfaceHigh)) {
                            Box(
                                Modifier.fillMaxWidth((point.listingCount.toFloat() / scale).coerceIn(0f, 1f))
                                    .height(MmSpacing.sm).clip(MmShapes.sm).background(c.brand),
                            )
                        }
                    }
                }
            }
        }
    }
}
