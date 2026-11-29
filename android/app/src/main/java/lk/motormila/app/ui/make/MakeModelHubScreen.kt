package lk.motormila.app.ui.make

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import lk.motormila.app.R
import lk.motormila.app.ui.common.MmScreen
import lk.motormila.app.ui.common.mn
import lk.motormila.app.ui.components.ErrorState
import lk.motormila.app.ui.components.ListingCard
import lk.motormila.app.ui.components.LoadingSkeletonCard
import lk.motormila.app.ui.components.MmButton
import lk.motormila.app.ui.components.OfflineBanner
import lk.motormila.app.ui.kit.MmHeroArt
import lk.motormila.app.ui.kit.MmPhotoEmptyPanel
import lk.motormila.app.ui.kit.MmSectionHeader
import lk.motormila.app.ui.theme.MmColors
import lk.motormila.app.ui.theme.MmMotion
import lk.motormila.app.ui.theme.MmSpacing
import lk.motormila.app.ui.theme.rememberHaptics
import androidx.compose.material3.Text
import lk.motormila.app.core.format.LkrFormat
import lk.motormila.app.domain.model.MakeModelInsight
import lk.motormila.app.ui.components.MmButtonStyle
import lk.motormila.app.ui.kit.MmCompactHero
import lk.motormila.app.ui.kit.MmResultPanel
import lk.motormila.app.ui.kit.MmResultRow
import lk.motormila.app.ui.kit.MmStatStrip
import lk.motormila.app.ui.theme.MmType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MakeModelHubScreen(
    onBack: () -> Unit,
    onMakeClick: (make: String) -> Unit,
    onListingClick: (Int) -> Unit,
    onSeeAllSearch: (make: String, model: String) -> Unit,
    onEstimate: (make: String, model: String) -> Unit,
    viewModel: MakeModelHubViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snacks = remember { SnackbarHostState() }
    val reducedMotion = MmMotion.reduced
    val haptics = rememberHaptics()
    val refreshCd = stringResource(R.string.make_model_hub_cd_refresh)
    val title = state.vehicleLabel.ifBlank { stringResource(R.string.make_model_hub_eyebrow) }
    val hasBody = state.insight != null || state.listings.isNotEmpty()
    val insight = state.insight
    val gutter = Modifier.padding(horizontal = MmSpacing.gutter)
    val refresh = { viewModel.onEvent(MakeModelHubUiEvent.Refresh) }

    LaunchedEffect(state.error) {
        val message = state.error
        if (message != null && hasBody) {
            snacks.showSnackbar(message)
            viewModel.onEvent(MakeModelHubUiEvent.DismissError)
        }
    }

    MmScreen(
        title = title,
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
                item {
                    MmCompactHero(
                        eyebrow = stringResource(R.string.make_model_hub_eyebrow),
                        title = title,
                        accent = stringResource(R.string.discovery_asking_accent),
                        body = stringResource(R.string.make_model_hub_description, title),
                    ) {
                        if (state.searchMake.isNotBlank()) {
                            MmButton(
                                text = stringResource(R.string.make_model_hub_all_make, state.displayMake),
                                style = MmButtonStyle.Ghost,
                                onClick = {
                                    if (!reducedMotion) haptics.tick()
                                    onMakeClick(state.searchMake)
                                },
                                modifier = Modifier.semantics {
                                    contentDescription = state.displayMake
                                },
                            )
                        }
                    }
                }
                if (state.offline) item { OfflineBanner(visible = true, modifier = gutter) }
                when {
                    state.isLoading -> items(4) { LoadingSkeletonCard(modifier = gutter) }
                    state.error != null && !hasBody -> item {
                        ErrorState(
                            message = state.error ?: stringResource(R.string.make_model_hub_error_title),
                            onRetry = refresh,
                            modifier = gutter,
                        )
                    }
                    !hasBody -> item {
                        MmPhotoEmptyPanel(
                            image = MmHeroArt.prices,
                            title = stringResource(R.string.make_model_hub_empty_title),
                            message = stringResource(R.string.make_model_hub_empty_body),
                            actionLabel = stringResource(R.string.make_hub_retry),
                            onAction = refresh,
                            modifier = gutter,
                        )
                    }
                    else -> {
                        if (insight != null) {
                            item {
                                MmStatStrip(
                                    items = makeHubStats(insight.listingCount, insight.medianPriceLkr, insight.avgPriceLkr),
                                    modifier = gutter,
                                )
                            }
                            item { MakeModelPriceRange(insight, gutter) }
                        }
                        item {
                            MmButton(
                                text = stringResource(R.string.make_model_hub_estimate),
                                onClick = {
                                    if (!reducedMotion) haptics.tick()
                                    onEstimate(state.searchMake, state.searchModel)
                                },
                                style = MmButtonStyle.Secondary,
                                modifier = gutter.fillMaxWidth(),
                            )
                        }
                        item {
                            Text(
                                text = stringResource(R.string.make_model_hub_estimate_desc, title),
                                style = MmType.current.bodyS,
                                color = MmColors.current.textSecondary,
                                modifier = gutter,
                            )
                        }
                        val trend = insight?.trend.orEmpty()
                        if (trend.isNotEmpty()) item { MakeHubTrendSection(trend, insight?.coverageNote) }
                        if (state.listings.isNotEmpty()) item {
                            MmSectionHeader(
                                eyebrow = stringResource(R.string.make_hub_live_inventory),
                                title = stringResource(R.string.make_hub_recent),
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
                                onWatchToggle = { viewModel.onEvent(MakeModelHubUiEvent.ToggleWatch(listing)) },
                                modifier = gutter,
                            )
                        }
                        item {
                            MmButton(
                                text = stringResource(R.string.make_model_hub_browse_all, title),
                                onClick = {
                                    if (!reducedMotion) haptics.tick()
                                    onSeeAllSearch(state.searchMake, state.searchModel)
                                },
                                modifier = gutter.fillMaxWidth(),
                            )
                        }
                    }
                }
                item { Spacer(Modifier.height(MmSpacing.xxl)) }
            }
        }
    }
}

@Composable
private fun MakeModelPriceRange(insight: MakeModelInsight, modifier: Modifier) {
    val low = insight.minPriceLkr?.takeIf { it > 0 }?.let { mn(it) }
    val high = insight.maxPriceLkr?.takeIf { it > 0 }?.let { mn(it) }
    if (low == null && high == null) return
    MmResultPanel(
        label = stringResource(R.string.discovery_range_label),
        value = if (low != null && high != null) stringResource(R.string.discovery_range_value, low, high)
            else stringResource(R.string.discovery_unavailable),
        caption = stringResource(R.string.discovery_range_source, LkrFormat.count(insight.listingCount)),
        rows = buildList {
            if (low != null) add(MmResultRow(stringResource(R.string.make_model_hub_min_price), low))
            insight.medianPriceLkr?.takeIf { it > 0 }?.let {
                add(MmResultRow(stringResource(R.string.discovery_median_asking), mn(it), emphasis = true))
            }
            if (high != null) add(MmResultRow(stringResource(R.string.make_model_hub_max_price), high))
        },
        footnote = stringResource(R.string.discovery_range_note),
        modifier = modifier,
    )
}
