package lk.motormila.app.ui.bestpicks

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import lk.motormila.app.core.price.PriceVerdict
import lk.motormila.app.core.price.VerdictBand
import lk.motormila.app.ui.components.MmButton
import lk.motormila.app.ui.components.MmChip
import lk.motormila.app.ui.kit.MmDotEyebrow
import lk.motormila.app.ui.kit.MmHairline
import lk.motormila.app.ui.kit.MmHeroArt
import lk.motormila.app.ui.kit.MmPhotoEmptyPanel
import lk.motormila.app.ui.kit.MmPhotoHero
import lk.motormila.app.ui.kit.MmSection
import lk.motormila.app.ui.kit.MmSectionHeader
import lk.motormila.app.ui.kit.MmStat
import lk.motormila.app.ui.kit.MmSurfaceBand
import lk.motormila.app.ui.search.PriceComparisonMethod
import lk.motormila.app.ui.theme.MmColors
import lk.motormila.app.ui.theme.MmMotion
import lk.motormila.app.ui.theme.MmSpacing
import lk.motormila.app.ui.theme.MmType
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import kotlinx.coroutines.launch
import lk.motormila.app.R
import lk.motormila.app.core.format.LkrFormat
import lk.motormila.app.core.format.formatPct
import lk.motormila.app.domain.model.Listing
import lk.motormila.app.domain.model.PriceDrop
import lk.motormila.app.ui.components.ErrorState
import lk.motormila.app.ui.components.ListingCard
import lk.motormila.app.ui.components.LoadingSkeletonCard
import lk.motormila.app.ui.components.OfflineBanner
import lk.motormila.app.ui.theme.rememberHaptics

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BestPicksScreen(
    onBack: () -> Unit,
    onListingClick: (Int) -> Unit,
    onSeeAllSearch: () -> Unit,
    viewModel: BestPicksViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val pagingItems = viewModel.paging.collectAsLazyPagingItems()
    val fromSnapshot by viewModel.fromSnapshot.collectAsStateWithLifecycle()
    val snacks = remember { SnackbarHostState() }
    val reducedMotion = MmMotion.reduced
    val haptics = rememberHaptics()
    val scope = rememberCoroutineScope()
    val refreshCd = stringResource(R.string.hub_picks_cd_refresh)
    val lockedSort = stringResource(R.string.hub_picks_sort_locked)

    val pagingRefresh = pagingItems.loadState.refresh
    val pagingError = (pagingRefresh as? LoadState.Error)?.error?.message
    val pagingLoading = state.unlocked && pagingRefresh is LoadState.Loading && pagingItems.itemCount == 0
    val showInitialLoading = state.isLoading || pagingLoading
    val hasPicks = if (state.unlocked) pagingItems.itemCount > 0 else state.freePicks.isNotEmpty()
    val hasAny = hasPicks || state.priceDrops.isNotEmpty()
    val fatalError = state.error.takeIf { !hasAny && !showInitialLoading }
        ?: pagingError.takeIf { state.unlocked && pagingItems.itemCount == 0 && pagingRefresh is LoadState.Error }

    LaunchedEffect(state.error) {
        val message = state.error
        if (message != null && hasAny) {
            snacks.showSnackbar(message)
            viewModel.onEvent(BestPicksUiEvent.DismissError)
        }
    }

    val loaded = if (state.unlocked) pagingItems.itemSnapshotList.items else state.freePicks
    val gutter = Modifier.padding(horizontal = MmSpacing.gutter)

    lk.motormila.app.ui.common.MmScreen(
        title = stringResource(R.string.hub_picks_title),
        onBack = {
            if (!reducedMotion) haptics.tick()
            onBack()
        },
        snackbarHostState = snacks,
        largeTitle = false,
    ) {
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = {
                viewModel.onEvent(BestPicksUiEvent.Refresh)
                pagingItems.refresh()
            },
            modifier = Modifier
                .fillMaxSize()
                .background(MmColors.current.background)
                .semantics { contentDescription = refreshCd },
        ) {
            LazyColumn(
                Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(MmSpacing.lg),
            ) {
                item { PicksHero(state, loaded, showStats = !showInitialLoading && fatalError == null) }
                if (state.offline) item { OfflineBanner(visible = true, modifier = gutter) }
                if (!state.offline && fromSnapshot && state.unlocked) {
                    item {
                        OfflineBanner(
                            visible = true,
                            text = stringResource(R.string.offline_snapshot_banner),
                            onRetry = { pagingItems.refresh() },
                            modifier = gutter,
                        )
                    }
                }
                when {
                    showInitialLoading -> items(4) { LoadingSkeletonCard(modifier = gutter) }
                    fatalError != null -> item {
                        ErrorState(
                            message = fatalError,
                            onRetry = {
                                viewModel.onEvent(BestPicksUiEvent.Refresh)
                                pagingItems.retry()
                            },
                            modifier = gutter,
                        )
                    }
                    else -> {
                    item {
                        SortRow(
                            unlocked = state.unlocked,
                            sort = state.sort,
                            modifier = gutter,
                            onSort = { next ->
                                if (!reducedMotion) haptics.tick()
                                if (next == BestPicksSort.DEAL_SCORE && !state.unlocked) {
                                    scope.launch { snacks.showSnackbar(lockedSort) }
                                } else {
                                    viewModel.onEvent(BestPicksUiEvent.SortChanged(next))
                                }
                            },
                        )
                    }
                    item {
                        CutsSection(
                            drops = state.priceDrops,
                            onListingClick = onListingClick,
                            onBrowse = onSeeAllSearch,
                            onHaptic = { if (!reducedMotion) haptics.tick() },
                        )
                    }
                    item {
                        MmSectionHeader(
                            eyebrow = stringResource(R.string.discovery_market),
                            title = stringResource(when {
                                !state.unlocked -> R.string.hub_picks_free_teasers
                                state.sort == BestPicksSort.RECENCY -> R.string.discovery_picks_recent
                                else -> R.string.hub_picks_ranked
                            }),
                        )
                    }
                    if (!hasPicks) {
                        item {
                            MmPhotoEmptyPanel(
                                image = MmHeroArt.buy,
                                title = stringResource(R.string.hub_picks_empty_title),
                                message = stringResource(R.string.hub_picks_empty_body),
                                actionLabel = stringResource(R.string.hub_picks_see_all),
                                onAction = onSeeAllSearch,
                                modifier = gutter,
                            )
                        }
                    } else if (state.unlocked) {
                        items(
                            count = pagingItems.itemCount,
                            key = { index -> pagingItems.peek(index)?.id ?: -index - 1 },
                            contentType = { "pick" },
                        ) { index ->
                            val listing = pagingItems[index]
                            if (listing != null) {
                                PickCard(
                                    listing = listing,
                                    watched = state.watchedIds.contains(listing.id),
                                    onClick = {
                                        if (!reducedMotion) haptics.tick()
                                        onListingClick(listing.id)
                                    },
                                    onWatch = {
                                        viewModel.onEvent(BestPicksUiEvent.ToggleWatch(listing))
                                    },
                                    modifier = gutter,
                                )
                            }
                        }
                        if (pagingItems.loadState.append is LoadState.Loading) {
                            item { LoadingSkeletonCard(modifier = gutter) }
                        }
                    } else {
                        items(state.freePicks, key = { it.id }) { listing ->
                            PickCard(
                                listing = listing,
                                watched = state.watchedIds.contains(listing.id),
                                onClick = {
                                    if (!reducedMotion) haptics.tick()
                                    onListingClick(listing.id)
                                },
                                onWatch = {
                                    viewModel.onEvent(BestPicksUiEvent.ToggleWatch(listing))
                                },
                                modifier = gutter,
                            )
                        }
                    }
                    if (!state.unlocked) item { PicksUpgradeStrip(gutter) }
                    item { PriceComparisonMethod(gutter) }
                    if (hasPicks) item {
                        MmButton(
                            text = stringResource(R.string.hub_picks_see_all),
                            onClick = onSeeAllSearch,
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
private fun PicksHero(state: BestPicksUiState, loaded: List<Listing>, showStats: Boolean) {
    val savings = remember(loaded, state.unlocked) {
        if (!state.unlocked) emptyList()
        else loaded.mapNotNull { listing ->
            (listing.rowVerdict() as? PriceVerdict.Ok)
                ?.takeIf { it.band == VerdictBand.BELOW && !it.verifyFirst }
                ?.gapLkr
        }.sorted()
    }
    val median = if (savings.isEmpty()) null else {
        (savings[(savings.size - 1) / 2] + savings[savings.size / 2]) / 2
    }
    MmPhotoHero(
        image = MmHeroArt.buy,
        eyebrow = stringResource(R.string.hub_picks_eyebrow),
        title = stringResource(R.string.hub_picks_title),
        accent = stringResource(R.string.discovery_picks_accent),
        body = stringResource(when {
            !state.unlocked -> R.string.hub_picks_description_free
            state.sort == BestPicksSort.DEAL_SCORE -> R.string.hub_picks_description_pro
            else -> R.string.discovery_picks_recent_body
        }),
        stats = if (!showStats) emptyList() else listOf(
            MmStat(
                stringResource(if (state.unlocked && state.sort == BestPicksSort.RECENCY) R.string.discovery_ad_count else R.string.discovery_picks_count),
                LkrFormat.count(loaded.size),
                stringResource(R.string.discovery_loaded_ads),
            ),
            MmStat(
                stringResource(R.string.discovery_picks_median),
                median?.let { lk.motormila.app.ui.common.mn(it) } ?: stringResource(R.string.discovery_unavailable),
                when {
                    !state.unlocked -> stringResource(R.string.discovery_picks_median_locked)
                    savings.isEmpty() -> stringResource(R.string.discovery_picks_median_unavailable)
                    else -> stringResource(R.string.discovery_picks_sample, savings.size)
                },
            ),
            MmStat(
                stringResource(R.string.discovery_picks_window),
                stringResource(R.string.discovery_week),
                stringResource(R.string.discovery_picks_window_source),
            ),
        ),
    )
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun SortRow(
    unlocked: Boolean,
    sort: BestPicksSort,
    onSort: (BestPicksSort) -> Unit,
    modifier: Modifier,
) {
    val aria = stringResource(R.string.hub_picks_sort_aria)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.semantics { contentDescription = aria },
    ) {
        SortChip(
            label = stringResource(R.string.hub_picks_sort_deal),
            selected = sort == BestPicksSort.DEAL_SCORE,
            locked = !unlocked,
            onClick = { onSort(BestPicksSort.DEAL_SCORE) },
        )
        SortChip(
            label = stringResource(R.string.hub_picks_sort_recency),
            selected = sort == BestPicksSort.RECENCY,
            locked = false,
            onClick = { onSort(BestPicksSort.RECENCY) },
        )
    }
}

@Composable
private fun SortChip(
    label: String,
    selected: Boolean,
    locked: Boolean,
    onClick: () -> Unit,
) {
    MmChip(
        label = label,
        selected = selected,
        onClick = onClick,
        leadingIcon = if (locked) Icons.Filled.Lock else null,
    )
}

@Composable
private fun CutsSection(
    drops: List<PriceDrop>,
    onListingClick: (Int) -> Unit,
    onHaptic: () -> Unit,
    onBrowse: () -> Unit,
) {
    val c = MmColors.current
    val t = MmType.current
    MmSection(
        eyebrow = stringResource(R.string.discovery_picks_window),
        title = stringResource(R.string.hub_picks_cuts_title),
        description = stringResource(R.string.hub_picks_cuts_subtitle),
        topPadding = MmSpacing.sm,
    ) {
        if (drops.isEmpty()) {
            MmPhotoEmptyPanel(
                image = MmHeroArt.buy,
                message = stringResource(R.string.hub_picks_cuts_empty),
                actionLabel = stringResource(R.string.hub_picks_see_all),
                onAction = onBrowse,
            )
        } else {
            drops.forEach { drop ->
                MmHairline()
                Row(
                    Modifier.fillMaxWidth().heightIn(min = MmSpacing.touch)
                        .clickable(role = Role.Button) {
                            onHaptic()
                            onListingClick(drop.listing.id)
                        }
                        .padding(vertical = MmSpacing.md),
                    horizontalArrangement = Arrangement.spacedBy(MmSpacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(MmSpacing.xs)) {
                        Text(drop.listing.displayName, style = t.label, color = c.textPrimary)
                        Text(
                            lk.motormila.app.ui.common.mn(drop.previousPriceLkr),
                            style = t.numeric.copy(textDecoration = TextDecoration.LineThrough),
                            color = c.textSecondary,
                        )
                    }
                    Column(Modifier.weight(0.55f), horizontalAlignment = Alignment.End) {
                        Text(
                            lk.motormila.app.ui.common.mn(drop.newPriceLkr),
                            style = t.priceS,
                            color = c.textPrimary,
                            textAlign = TextAlign.End,
                        )
                        Text(
                            stringResource(R.string.hub_picks_cuts_drop, formatPct(drop.dropPct, 0).trimStart('+')),
                            style = t.numeric,
                            color = c.dealGood,
                            textAlign = TextAlign.End,
                        )
                    }
                }
            }
            MmHairline()
        }
    }
}

@Composable
private fun PickCard(
    listing: Listing,
    watched: Boolean,
    onClick: () -> Unit,
    onWatch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ListingCard(
        listing = listing,
        isWatched = watched,
        onClick = onClick,
        onWatchToggle = onWatch,
        modifier = modifier,
    )
}

@Composable
private fun PicksUpgradeStrip(modifier: Modifier) {
    MmSurfaceBand(modifier) {
        MmDotEyebrow(stringResource(R.string.hub_picks_eyebrow))
        Spacer(Modifier.height(MmSpacing.sm))
        Text(
            stringResource(R.string.hub_picks_upgrade_title),
            style = MmType.current.titleS,
            color = MmColors.current.textPrimary,
        )
        Text(
            stringResource(R.string.hub_picks_upgrade_body),
            style = MmType.current.bodyS,
            color = MmColors.current.textSecondary,
        )
    }
}

