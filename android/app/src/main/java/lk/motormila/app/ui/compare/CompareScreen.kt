package lk.motormila.app.ui.compare

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import lk.motormila.app.R
import lk.motormila.app.domain.model.Listing
import lk.motormila.app.ui.common.MmScreen
import lk.motormila.app.ui.common.ScreenError
import lk.motormila.app.ui.common.ScreenSkeleton
import lk.motormila.app.ui.components.MmButton
import lk.motormila.app.ui.components.MmDealVerdict
import lk.motormila.app.ui.components.MmImage
import lk.motormila.app.ui.components.MmPriceFormat
import lk.motormila.app.ui.components.label
import lk.motormila.app.ui.kit.MmHairline
import lk.motormila.app.ui.kit.MmHeroArt
import lk.motormila.app.ui.kit.MmHeroSize
import lk.motormila.app.ui.kit.MmPhotoEmptyPanel
import lk.motormila.app.ui.kit.MmPhotoHero
import lk.motormila.app.ui.kit.MmSectionHeader
import lk.motormila.app.ui.theme.MmColors
import lk.motormila.app.ui.theme.MmShapes
import lk.motormila.app.ui.theme.MmSpacing
import lk.motormila.app.ui.theme.MmType
import lk.motormila.app.ui.theme.deal

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompareScreen(
    ids: List<Int>,
    onOpenDetail: (id: Int) -> Unit,
    onAddListing: () -> Unit,
    onBrowse: () -> Unit,
    viewModel: CompareViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snacks = remember { SnackbarHostState() }
    LaunchedEffect(ids) { viewModel.syncIds(ids) }
    LaunchedEffect(state.error) {
        state.error?.let {
            if (state.items.isNotEmpty()) {
                snacks.showSnackbar(it)
                viewModel.onEvent(CompareUiEvent.DismissError)
            }
        }
    }
    MmScreen(title = "", largeTitle = false, snackbarHostState = snacks) {
        PullToRefreshBox(
            isRefreshing = state.isLoading && state.items.isNotEmpty(),
            onRefresh = { viewModel.onEvent(CompareUiEvent.Refresh) },
            modifier = Modifier.fillMaxSize(),
        ) {
            when {
                state.isLoading && state.items.isEmpty() -> ScreenSkeleton(rows = 3)
                state.error != null && state.items.isEmpty() ->
                    ScreenError(state.error, onRetry = { viewModel.onEvent(CompareUiEvent.Refresh) })
                state.items.isEmpty() -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(MmSpacing.lg),
                    contentPadding = PaddingValues(bottom = MmSpacing.xl),
                ) {
                    item { CompareHero() }
                    item {
                        MmPhotoEmptyPanel(
                            image = null,
                            title = stringResource(R.string.scr_cmp_empty_title),
                            message = stringResource(R.string.scr_cmp_empty_body),
                            actionLabel = stringResource(R.string.scr_cmp_browse),
                            onAction = onBrowse,
                            modifier = Modifier.padding(horizontal = MmSpacing.gutter),
                        )
                    }
                }
                else -> CompareMatrix(
                    items = state.items,
                    onlyDifferences = state.onlyDifferences,
                    onToggleDifferences = { viewModel.onEvent(CompareUiEvent.OnlyDifferences(it)) },
                    onOpenDetail = onOpenDetail,
                    onRemove = { viewModel.onEvent(CompareUiEvent.Remove(it)) },
                    onAdd = onAddListing,
                )
            }
        }
    }
}

@Composable
private fun CompareHero() {
    MmPhotoHero(
        image = MmHeroArt.buy,
        title = stringResource(R.string.scr_cmp_title),
        accent = stringResource(R.string.compare_v3_side_by_side),
        eyebrow = stringResource(R.string.compare_v3_market_listings),
        size = MmHeroSize.Short,
    )
}

@Composable
private fun rememberCompareFormat(): CompareFormat {
    val below = stringResource(R.string.scr_cmp_below_market)
    val above = stringResource(R.string.scr_cmp_above_market)
    val at = stringResource(R.string.scr_cmp_at_market)
    val mileage = stringResource(R.string.mm_spec_km)
    return remember(below, above, at, mileage) {
        object : CompareFormat {
            override fun price(lkr: Double?) = lkr?.takeIf { it > 0 }?.let { MmPriceFormat.compact(it) }
            override fun km(km: Double?) = km?.takeIf { it > 0 }?.let { mileage.format("%,d".format(it.toLong())) }
            override fun vsMarket(pct: Double?) = pct?.let {
                when {
                    it <= -1 -> below.format("%.0f".format(-it))
                    it >= 1 -> above.format("%.0f".format(it))
                    else -> at
                }
            }
        }
    }
}

@Composable
private fun rowLabel(key: String): String = stringResource(
    when (key) {
        "price" -> R.string.mm_detail_asking
        "vsMarket" -> R.string.compare_v3_vs_typical
        "year" -> R.string.scr_cmp_year
        "mileage" -> R.string.scr_cmp_mileage
        "fuel" -> R.string.scr_cmp_fuel
        "transmission" -> R.string.scr_cmp_transmission
        "engine" -> R.string.scr_cmp_engine
        "body" -> R.string.scr_cmp_body
        "condition" -> R.string.scr_cmp_condition
        "district" -> R.string.scr_cmp_district
        else -> R.string.scr_cmp_source
    },
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CompareMatrix(
    items: List<Listing>,
    onlyDifferences: Boolean,
    onToggleDifferences: (Boolean) -> Unit,
    onOpenDetail: (Int) -> Unit,
    onRemove: (Int) -> Unit,
    onAdd: () -> Unit,
) {
    val c = MmColors.current
    val t = MmType.current
    val format = rememberCompareFormat()
    val (filledRows, emptyRows) = remember(items, format) {
        CompareLogic.rows(items, format).partition { r -> r.values.any { it.isNotBlank() && it != "—" } }
    }
    val rows = if (onlyDifferences && items.size > 1) filledRows.filter { it.differs || it.best != null } else filledRows
    val scroll = rememberScrollState()
    BoxWithConstraints(Modifier.fillMaxSize().background(c.background)) {
        val growth = LocalDensity.current.fontScale.coerceIn(1f, 1.5f)
        val labelWidth = (if (maxWidth < 380.dp) 94.dp else 112.dp) * growth
        val columnWidth = ((maxWidth - labelWidth) / if (items.size > 2) 2.3f else 2f)
            .coerceIn(116.dp * growth, 220.dp * growth)
        LazyColumn(contentPadding = PaddingValues(bottom = MmSpacing.xl)) {
            item { CompareHero() }
            item {
                MmSectionHeader(
                    title = stringResource(R.string.compare_v3_specifications),
                    eyebrow = stringResource(R.string.scr_cmp_count, items.size, CompareUiState.MAX_IDS),
                    modifier = Modifier.padding(top = MmSpacing.xl),
                )
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = MmSpacing.gutter, vertical = MmSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(MmSpacing.sm),
                ) {
                    if (items.size < CompareUiState.MAX_IDS) {
                        MmButton(
                            text = stringResource(R.string.scr_cmp_add),
                            onClick = onAdd,
                            leadingIcon = Icons.Filled.Add,
                        )
                    }
                    if (items.size > 1) {
                        Row(
                            Modifier.fillMaxWidth()
                                .heightIn(min = MmSpacing.touch)
                                .toggleable(onlyDifferences, role = Role.Switch, onValueChange = onToggleDifferences),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(MmSpacing.md),
                        ) {
                            Text(stringResource(R.string.scr_cmp_only_diff), style = t.label, color = c.textPrimary, modifier = Modifier.weight(1f))
                            Switch(checked = onlyDifferences, onCheckedChange = null)
                        }
                    }
                }
            }
            stickyHeader {
                Column(Modifier.fillMaxWidth().background(c.surfaceRaised)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                        Spacer(Modifier.width(labelWidth))
                        Row(Modifier.horizontalScroll(scroll)) {
                            items.forEach { car ->
                                Column(Modifier.width(columnWidth).padding(horizontal = MmSpacing.sm)) {
                                    Box {
                                        Column(
                                            Modifier.fillMaxWidth()
                                                .clickable(role = Role.Button) { onOpenDetail(car.id) },
                                        ) {
                                            MmImage(
                                                url = car.heroImageUrl,
                                                contentDescription = null,
                                                modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(MmShapes.sm),
                                            )
                                            Text(
                                                car.displayName,
                                                style = t.label,
                                                color = c.textPrimary,
                                                modifier = Modifier.padding(vertical = MmSpacing.sm),
                                            )
                                        }
                                        IconButton(
                                            onClick = { onRemove(car.id) },
                                            modifier = Modifier.align(Alignment.TopEnd).size(MmSpacing.touch)
                                                .clip(MmShapes.sm).background(c.surfaceRaised),
                                        ) {
                                            Icon(Icons.Filled.Close, stringResource(R.string.scr_cmp_remove, car.displayName), tint = c.textPrimary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    MmHairline()
                }
            }
            item {
                Row(Modifier.fillMaxWidth().background(c.surface)) {
                    Text(
                        stringResource(R.string.scr_cmp_deal), style = t.labelS, color = c.textSecondary,
                        modifier = Modifier.width(labelWidth).padding(MmSpacing.md),
                    )
                    Row(Modifier.horizontalScroll(scroll)) {
                        items.forEach { car ->
                            val verdict = MmDealVerdict.from(car.rowVerdict())
                            Text(
                                verdict.label() ?: "—", style = t.labelS, color = c.deal(verdict.tone).content,
                                modifier = Modifier.width(columnWidth).padding(MmSpacing.md),
                            )
                        }
                    }
                }
                MmHairline()
            }
            items(rows, key = { it.key }) { row ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                    Text(
                        rowLabel(row.key), style = t.labelS, color = c.textSecondary,
                        modifier = Modifier.width(labelWidth).padding(MmSpacing.md),
                    )
                    Row(Modifier.horizontalScroll(scroll)) {
                        row.values.forEachIndexed { index, value ->
                            Text(
                                value,
                                style = if (row.key == "price") t.priceS else if (row.differs) t.label else t.bodyM,
                                color = if (row.best == index) c.onDealGreat else c.textPrimary,
                                modifier = Modifier.width(columnWidth)
                                    .then(if (row.best == index) Modifier.background(c.dealGreatContainer) else Modifier)
                                    .padding(MmSpacing.md),
                            )
                        }
                    }
                }
                MmHairline()
            }
            item {
                Column(
                    Modifier.padding(horizontal = MmSpacing.gutter, vertical = MmSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(MmSpacing.sm),
                ) {
                    if (emptyRows.isNotEmpty()) {
                        val names = emptyRows.map { rowLabel(it.key) }.joinToString(" · ")
                        Text(stringResource(R.string.scr_cmp_no_data, names), style = t.bodyS, color = c.textSecondary)
                    }
                    Text(stringResource(R.string.scr_cmp_note), style = t.caption, color = c.textSecondary)
                }
            }
        }
    }
}
