package lk.motormila.app.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import lk.motormila.app.ui.theme.glassBackdrop as glassBackdropOfImpl
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import lk.motormila.app.R
import lk.motormila.app.ui.MotormilaTabs
import lk.motormila.app.ui.components.AnnouncementBanner
import lk.motormila.app.ui.components.EmptyState
import lk.motormila.app.ui.components.ErrorState
import lk.motormila.app.ui.components.MmPullToRefresh
import lk.motormila.app.ui.components.LoadingSkeletonCard
import lk.motormila.app.ui.components.OfflineBanner
import lk.motormila.app.ui.navigation.LocalTabReselect
import lk.motormila.app.ui.theme.MmSpacing

/**
 * Home, v1.9.0: brand lockup → display headline → one search entry → ONE
 * art-directed hero moment (the featured deal photo with its verdict) →
 * honest 3-stat market strip → four primary shortcuts + "More" overflow →
 * dot-eyebrow rails (best priced, price drops, most listed, districts) with
 * 32dp section rhythm. Rail cards share the ListingCard → Detail container
 * transform. No photography-free fold, no ticker, no legacy stat bento.
 *
 * Events: [onListingClick], [onSearchClick], [onAlertsClick], [onSeeAll]
 * (section key: "drops" | "deals" | "districts" | "trends").
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onListingClick: (Int) -> Unit,
    onSearchClick: () -> Unit,
    onAlertsClick: () -> Unit,
    onSeeAll: (String) -> Unit,
    onLoginClick: () -> Unit = {},
    onEvHubClick: () -> Unit = {},
    onBestPicksClick: () -> Unit = {},
    onPulseClick: () -> Unit = {},
    onMakeModelClick: (make: String, model: String) -> Unit = { _, _ -> },
    onDistrictClick: (district: String) -> Unit = {},
    onCalculatorClick: () -> Unit = {},
    onPriceIndexClick: () -> Unit = {},
    onPermitsClick: () -> Unit = {},
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    HomeContent(
        state = state,
        onRefresh = viewModel::refresh,
        onRetry = viewModel::retry,
        onDismissCached = viewModel::dismissCachedBadge,
        banner = { AnnouncementBanner(onViewDeals = onBestPicksClick) },
        onListingClick = onListingClick,
        onSearchClick = onSearchClick,
        onAlertsClick = onAlertsClick,
        onSeeAll = onSeeAll,
        onLoginClick = onLoginClick,
        onEvHubClick = onEvHubClick,
        onBestPicksClick = onBestPicksClick,
        onPulseClick = onPulseClick,
        onMakeModelClick = onMakeModelClick,
        onDistrictClick = onDistrictClick,
        onCalculatorClick = onCalculatorClick,
        onPriceIndexClick = onPriceIndexClick,
        onPermitsClick = onPermitsClick,
    )
}

/** Stateless Home body (previewable / Paparazzi-renderable). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeContent(
    state: HomeUiState,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onDismissCached: () -> Unit,
    banner: @Composable () -> Unit,
    onListingClick: (Int) -> Unit,
    onSearchClick: () -> Unit,
    onAlertsClick: () -> Unit,
    onSeeAll: (String) -> Unit,
    onLoginClick: () -> Unit = {},
    onEvHubClick: () -> Unit = {},
    onBestPicksClick: () -> Unit = {},
    onPulseClick: () -> Unit = {},
    onMakeModelClick: (make: String, model: String) -> Unit = { _, _ -> },
    onDistrictClick: (district: String) -> Unit = {},
    onCalculatorClick: () -> Unit = {},
    onPriceIndexClick: () -> Unit = {},
    onPermitsClick: () -> Unit = {},
) {

    // Full-bleed district photograph at the top, then the market as evidence.
    // The feed scrolls under the floating tab bar; the status-bar strip only
    // tints once the hero has left the screen.
    val chrome = lk.motormila.app.ui.LocalBottomChrome.current
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    val homeBackdrop = androidx.compose.runtime.remember { dev.chrisbanes.haze.HazeState() }
    val statusTop = androidx.compose.foundation.layout.WindowInsets.statusBars
        .asPaddingValues().calculateTopPadding()
    // Re-tapping the active Buy tab scrolls Home back to the top without firing on fresh composition.
    val reselectTick = LocalTabReselect.current.tickFor(MotormilaTabs.BUY)
    val lastHandledTick = androidx.compose.runtime.saveable.rememberSaveable {
        androidx.compose.runtime.mutableIntStateOf(reselectTick)
    }
    LaunchedEffect(reselectTick) {
        if (reselectTick > lastHandledTick.intValue) {
            lastHandledTick.intValue = reselectTick
            listState.animateScrollToItem(0)
        }
    }
    androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
        MmPullToRefresh(
            isRefreshing = state.isRefreshing,
            onRefresh = onRefresh,
            indicatorTop = statusTop,
            modifier = Modifier
                .fillMaxSize()
                .glassBackdropOfImpl(homeBackdrop),
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = chrome.contentPadding),
            ) {
                // 1. The hero: the live market, one district at a time.
                item(key = "hero") {
                    HomeHeroCarousel(
                        districts = state.districts,
                        totalListings = state.summary.totalListings,
                        sourceCount = state.summary.sourceCount,
                        new24h = state.insights.newListings24h,
                        onDistrictClick = onDistrictClick,
                        onSearchClick = onSearchClick,
                        onAlertsClick = onAlertsClick,
                    )
                }

                // 2. The three figures the product stands on, each with its source.
                item(key = "stats") {
                    HomeEvidenceStrip(
                        summary = state.summary,
                        new24h = state.insights.newListings24h,
                        modifier = Modifier.padding(top = 20.dp),
                    )
                }

                if (state.isOffline || state.showCachedBadge) {
                    item(key = "offline") {
                        OfflineBanner(
                            visible = true,
                            onDismiss = onDismissCached,
                            onRetry = onRetry,
                            modifier = Modifier.padding(horizontal = MmSpacing.gutter, vertical = 8.dp),
                        )
                    }
                }

                // 3. The one art-directed moment: a real underpriced listing.
                val featured = state.insights.hotDeals.firstOrNull()
                if (featured != null) {
                    item(key = "featured") {
                        HomeFeaturedDeal(
                            deal = featured,
                            onClick = onListingClick,
                            modifier = Modifier.padding(top = 24.dp),
                        )
                    }
                }

                // 4. Best priced (real deals — inventory before tools).
                val railDeals = state.insights.hotDeals.drop(1).take(10)
                if (railDeals.isNotEmpty()) {
                    item(key = "deals") {
                        HomeRailSection(
                            eyebrow = stringResource(R.string.mm_eyebrow_below_typical),
                            title = stringResource(R.string.mm_home_best_priced),
                            onSeeAll = { onSeeAll("deals") },
                        ) {
                            HomeDealRail(railDeals, onClick = onListingClick)
                        }
                    }
                }

                // 5. Recorded price cuts.
                if (state.priceDrops.isNotEmpty()) {
                    item(key = "drops") {
                        HomeRailSection(
                            eyebrow = stringResource(R.string.mm_eyebrow_price_cuts),
                            title = stringResource(R.string.mm_home_price_drops),
                            onSeeAll = { onSeeAll("drops") },
                        ) {
                            HomeDropRail(state.priceDrops.take(10), onClick = onListingClick)
                        }
                    }
                }

                // 6. Tools, one row, quiet.
                item(key = "shortcuts") {
                    HomeShortcutGrid(
                        onBestPicksClick = onBestPicksClick,
                        onPriceIndexClick = onPriceIndexClick,
                        onCalculatorClick = onCalculatorClick,
                        onEvHubClick = onEvHubClick,
                        onPulseClick = onPulseClick,
                        onPermitsClick = onPermitsClick,
                        modifier = Modifier.padding(top = 24.dp),
                    )
                }

                // 7. Most listed models — what the market actually is.
                if (state.insights.trendingModels.isNotEmpty()) {
                    item(key = "trending") {
                        HomeRailSection(
                            eyebrow = stringResource(R.string.mm_eyebrow_most_listed),
                            title = stringResource(R.string.mm_home_trending),
                            onSeeAll = { onSeeAll("trends") },
                        ) {
                            HomeTrendingList(state.insights.trendingModels.take(5)) {
                                onMakeModelClick(it.make, it.model)
                            }
                        }
                    }
                }

                // 8. Districts, as photographs with their own numbers.
                if (state.districts.isNotEmpty()) {
                    item(key = "districts") {
                        HomeRailSection(
                            eyebrow = stringResource(R.string.mm_eyebrow_by_place),
                            title = stringResource(R.string.mm_home_districts),
                            onSeeAll = { onSeeAll("districts") },
                        ) {
                            HomeDistrictRail(state.districts.take(12), onClick = onDistrictClick)
                        }
                    }
                }

                // 9. Where the stock is, and how the numbers are made.
                if (state.districts.isNotEmpty()) {
                    item(key = "ledger") {
                        HomeDistrictLedger(
                            districts = state.districts,
                            totalListings = state.summary.totalListings,
                            modifier = Modifier.padding(
                                start = MmSpacing.gutter,
                                end = MmSpacing.gutter,
                                top = 28.dp,
                            ),
                        )
                    }
                }
                item(key = "method") {
                    HomeMethodBlock(
                        sourceCount = state.summary.sourceCount,
                        districtCount = state.summary.districtsCovered,
                        modifier = Modifier.padding(
                            start = MmSpacing.gutter,
                            end = MmSpacing.gutter,
                            top = 12.dp,
                        ),
                    )
                }

                // 10. Market announcements, then the honest empty state.
                item(key = "banner") {
                    Column(Modifier.padding(top = 20.dp)) { banner() }
                }

                if (!state.isLoading && state.priceDrops.isEmpty() && state.insights.hotDeals.isEmpty()) {
                    item(key = "empty") {
                        EmptyState(
                            title = stringResource(R.string.home_empty_title),
                            body = stringResource(R.string.home_empty_body),
                            ctaLabel = stringResource(R.string.home_empty_cta),
                            onCta = onSearchClick,
                            modifier = Modifier.padding(horizontal = MmSpacing.gutter, vertical = 16.dp),
                        )
                    }
                }

                item(key = "tail") { Spacer(Modifier.height(24.dp)) }
            }
        }
        // Strip under the status bar once the hero scrolls beneath it.
        lk.motormila.app.ui.components.GlassStatusBarStrip(
            backdrop = homeBackdrop,
            alpha = {
                if (listState.firstVisibleItemIndex > 0) 1f
                else (listState.firstVisibleItemScrollOffset / 240f).coerceIn(0f, 1f)
            },
        )
    }
}
