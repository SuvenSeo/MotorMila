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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import lk.motormila.app.core.format.LkrFormat
import lk.motormila.app.domain.model.HubTopModel
import lk.motormila.app.ui.kit.MmHairline
import lk.motormila.app.ui.kit.MmPhotoHero
import lk.motormila.app.ui.kit.MmSection
import lk.motormila.app.ui.theme.MmType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MakeHubScreen(
    onBack: () -> Unit,
    onModelClick: (make: String, model: String) -> Unit,
    onListingClick: (Int) -> Unit,
    onSeeAllSearch: (make: String) -> Unit,
    viewModel: MakeHubViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snacks = remember { SnackbarHostState() }
    val reducedMotion = MmMotion.reduced
    val haptics = rememberHaptics()
    val refreshCd = stringResource(R.string.make_hub_cd_refresh)
    val title = state.displayMake.ifBlank { stringResource(R.string.make_hub_eyebrow) }
    val hasBody = state.insight != null || state.listings.isNotEmpty()
    val insight = state.insight
    val gutter = Modifier.padding(horizontal = MmSpacing.gutter)
    val refresh = { viewModel.onEvent(MakeHubUiEvent.Refresh) }
    val browse = {
        if (!reducedMotion) haptics.tick()
        onSeeAllSearch(state.searchMake)
    }

    LaunchedEffect(state.error) {
        val message = state.error
        if (message != null && hasBody) {
            snacks.showSnackbar(message)
            viewModel.onEvent(MakeHubUiEvent.DismissError)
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
                    MmPhotoHero(
                        image = MmHeroArt.prices,
                        eyebrow = stringResource(R.string.make_hub_eyebrow),
                        title = title,
                        accent = stringResource(R.string.discovery_asking_accent),
                        body = stringResource(R.string.make_hub_description, title),
                        stats = makeHubStats(insight?.listingCount, insight?.medianPriceLkr, insight?.avgPriceLkr),
                    )
                }
                if (state.offline) item { OfflineBanner(visible = true, modifier = gutter) }
                when {
                    state.isLoading -> items(4) { LoadingSkeletonCard(modifier = gutter) }
                    state.error != null && !hasBody -> item {
                        ErrorState(
                            message = state.error ?: stringResource(R.string.make_hub_error_title),
                            onRetry = refresh,
                            modifier = gutter,
                        )
                    }
                    !hasBody -> item {
                        MmPhotoEmptyPanel(
                            image = MmHeroArt.prices,
                            title = stringResource(R.string.make_hub_empty_title),
                            message = stringResource(R.string.make_hub_empty_body),
                            actionLabel = stringResource(R.string.make_hub_retry),
                            onAction = refresh,
                            modifier = gutter,
                        )
                    }
                    else -> {
                        val models = insight?.topModels.orEmpty()
                        if (models.isNotEmpty()) item {
                            MakeModelsSection(title, models) { model ->
                                if (!reducedMotion) haptics.tick()
                                onModelClick(model.make.ifBlank { state.searchMake }, model.model)
                            }
                        }
                        val trend = insight?.trend.orEmpty()
                        if (trend.isNotEmpty()) item { MakeHubTrendSection(points = trend) }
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
                                onWatchToggle = { viewModel.onEvent(MakeHubUiEvent.ToggleWatch(listing)) },
                                modifier = gutter,
                            )
                        }
                        item {
                            MmButton(
                                text = stringResource(R.string.make_hub_browse_all, title),
                                onClick = browse,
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
private fun MakeModelsSection(make: String, models: List<HubTopModel>, onModelClick: (HubTopModel) -> Unit) {
    val c = MmColors.current
    val t = MmType.current
    val na = stringResource(R.string.discovery_unavailable)
    val headers = listOf(
        stringResource(R.string.discovery_models_name),
        stringResource(R.string.discovery_ad_count),
        stringResource(R.string.discovery_average_asking),
        stringResource(R.string.discovery_models_movement),
    )
    MmSection(
        title = stringResource(R.string.make_hub_popular_models, make),
        eyebrow = stringResource(R.string.make_hub_models_eyebrow),
        description = stringResource(R.string.discovery_models_source),
    ) {
        MakeModelFigures(headers, heading = true)
        models.forEach { model ->
            MmHairline()
            MakeModelFigures(
                listOf(
                    model.model,
                    LkrFormat.count(model.listingCount),
                    model.avgPriceLkr.takeIf { it > 0 }?.let { mn(it) } ?: na,
                    na,
                ),
                modifier = Modifier.heightIn(min = MmSpacing.touch)
                    .clickable(role = Role.Button) { onModelClick(model) },
            )
        }
        MmHairline()
    }
}

@Composable
private fun MakeModelFigures(values: List<String>, modifier: Modifier = Modifier, heading: Boolean = false) {
    val c = MmColors.current
    val t = MmType.current
    Row(
        modifier.fillMaxWidth().padding(vertical = MmSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MmSpacing.sm),
    ) {
        values.forEachIndexed { column, text ->
            Text(
                text,
                style = if (heading) t.caption else if (column == 0) t.label else t.numeric,
                color = if (heading) c.textSecondary else if (column == 0) c.brandText else c.textPrimary,
                textAlign = if (column == 0) TextAlign.Start else TextAlign.End,
                modifier = Modifier.weight(when (column) {
                    0 -> 1.45f
                    2 -> 1.15f
                    else -> 0.8f
                }),
            )
        }
    }
}
