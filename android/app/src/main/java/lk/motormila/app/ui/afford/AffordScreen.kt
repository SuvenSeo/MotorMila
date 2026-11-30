package lk.motormila.app.ui.afford

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import lk.motormila.app.R
import lk.motormila.app.core.format.LkrFormat
import lk.motormila.app.domain.model.Listing
import lk.motormila.app.ui.common.MmScreen
import lk.motormila.app.ui.common.MmTextField
import lk.motormila.app.ui.components.ListingImage
import lk.motormila.app.ui.kit.MmCompactHero
import lk.motormila.app.ui.kit.MmMethodBlock
import lk.motormila.app.ui.kit.MmResultPanel
import lk.motormila.app.ui.kit.MmResultRow
import lk.motormila.app.ui.kit.MmSection
import lk.motormila.app.ui.kit.MmSectionHeader
import lk.motormila.app.ui.kit.MmToolLayout
import lk.motormila.app.ui.theme.MmColors
import lk.motormila.app.ui.theme.MmShapes
import lk.motormila.app.ui.theme.MmSpacing
import lk.motormila.app.ui.theme.MmType

/**
 * /afford — "What can I afford?": cash on hand and a monthly instalment
 * budget become the highest price that fits, under the CBSL loan-to-value
 * caps, then the live inventory inside that band. Web parity:
 * `src/pages/Afford.tsx` + `src/lib/affordability.ts`.
 */
@Composable
fun AffordScreen(
    onBack: () -> Unit,
    onOpenListing: (Int) -> Unit,
    viewModel: AffordViewModel = hiltViewModel(),
) {
    val rail by viewModel.state.collectAsStateWithLifecycle()

    var cashText by rememberSaveable { mutableStateOf("3000000") }
    var monthlyText by rememberSaveable { mutableStateOf("85000") }
    var ltvRegisteredText by rememberSaveable { mutableStateOf("60") }
    var ltvUnregisteredText by rememberSaveable { mutableStateOf("40") }
    var rateText by rememberSaveable { mutableStateOf("15") }
    var termText by rememberSaveable { mutableStateOf("5") }
    var stampText by rememberSaveable { mutableStateOf("2") }
    var transferFeeText by rememberSaveable { mutableStateOf("6500") }
    var includeInsurance by rememberSaveable { mutableStateOf(true) }

    val defaults = AffordAssumptions.DEFAULT
    val assumptions = AffordAssumptions(
        ltvRegistered = (ltvRegisteredText.decimal() ?: 60.0).coerceIn(0.0, 90.0) / 100.0,
        ltvUnregistered = (ltvUnregisteredText.decimal() ?: 40.0).coerceIn(0.0, 90.0) / 100.0,
        annualRatePct = (rateText.decimal() ?: defaults.annualRatePct).coerceAtLeast(0.0),
        termYears = (termText.decimal() ?: defaults.termYears).coerceIn(1.0, 10.0),
        stampDutyPct = (stampText.decimal() ?: defaults.stampDutyPct).coerceAtLeast(0.0),
        transferFeeLkr = (transferFeeText.decimal() ?: defaults.transferFeeLkr).coerceAtLeast(0.0),
        includeInsurance = includeInsurance,
    )
    val cash = cashText.whole() ?: 0.0
    val monthly = monthlyText.whole() ?: 0.0
    val result = remember(cash, monthly, assumptions) {
        computeAffordability(cash, monthly, assumptions)
    }

    LaunchedEffect(result.registered.maxPriceLkr) {
        viewModel.loadFor(result.registered.maxPriceLkr)
    }

    MmScreen(
        title = stringResource(R.string.afford_title),
        onBack = onBack,
        largeTitle = false,
    ) {
        MmToolLayout(
            summaryLabel = stringResource(R.string.afford_max_price),
            summaryValue = if (result.registered.maxPriceLkr > 0) {
                LkrFormat.compact(result.registered.maxPriceLkr.toDouble())
            } else {
                stringResource(R.string.afford_no_answer)
            },
            inputs = {
                MmCompactHero(
                    title = stringResource(R.string.afford_lead),
                    accent = stringResource(R.string.afford_accent),
                    eyebrow = stringResource(R.string.afford_title),
                    body = stringResource(R.string.afford_body),
                )
                MmSection(
                    title = stringResource(R.string.afford_budget_title),
                    topPadding = MmSpacing.lg,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(MmSpacing.md)) {
                        MmTextField(
                            label = stringResource(R.string.afford_cash),
                            value = cashText,
                            onValueChange = { cashText = it.filter(Char::isDigit) },
                            numeric = true,
                            supporting = if (cash > 0) {
                                stringResource(R.string.afford_cash_hint, LkrFormat.full(cash))
                            } else {
                                null
                            },
                        )
                        MmTextField(
                            label = stringResource(R.string.afford_monthly_budget),
                            value = monthlyText,
                            onValueChange = { monthlyText = it.filter(Char::isDigit) },
                            numeric = true,
                            supporting = stringResource(R.string.afford_monthly_hint),
                        )
                    }
                }
                MmSection(
                    title = stringResource(R.string.afford_assumptions_title),
                    description = stringResource(R.string.afford_assumptions_body),
                    actionLabel = stringResource(R.string.afford_reset),
                    onAction = {
                        ltvRegisteredText = "60"
                        ltvUnregisteredText = "40"
                        rateText = defaults.annualRatePct.plain()
                        termText = defaults.termYears.plain()
                        stampText = defaults.stampDutyPct.plain()
                        transferFeeText = defaults.transferFeeLkr.plain()
                        includeInsurance = defaults.includeInsurance
                    },
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(MmSpacing.md)) {
                        MmTextField(
                            label = stringResource(R.string.afford_ltv_reg),
                            value = ltvRegisteredText,
                            onValueChange = { ltvRegisteredText = it.decimalInput() },
                            numeric = true,
                        )
                        MmTextField(
                            label = stringResource(R.string.afford_ltv_unreg),
                            value = ltvUnregisteredText,
                            onValueChange = { ltvUnregisteredText = it.decimalInput() },
                            numeric = true,
                        )
                        MmTextField(
                            label = stringResource(R.string.afford_rate),
                            value = rateText,
                            onValueChange = { rateText = it.decimalInput() },
                            numeric = true,
                        )
                        MmTextField(
                            label = stringResource(R.string.afford_term),
                            value = termText,
                            onValueChange = { termText = it.decimalInput() },
                            numeric = true,
                            supporting = stringResource(R.string.afford_years),
                        )
                        MmTextField(
                            label = stringResource(R.string.afford_stamp),
                            value = stampText,
                            onValueChange = { stampText = it.decimalInput() },
                            numeric = true,
                        )
                        MmTextField(
                            label = stringResource(R.string.afford_transfer),
                            value = transferFeeText,
                            onValueChange = { transferFeeText = it.filter(Char::isDigit) },
                            numeric = true,
                        )
                    }
                    Spacer(Modifier.height(MmSpacing.sm))
                    AffordCheckRow(
                        checked = includeInsurance,
                        onCheckedChange = { includeInsurance = it },
                        text = stringResource(R.string.afford_insurance),
                    )
                }
                Text(
                    text = stringResource(R.string.afford_disclaimer),
                    style = MmType.current.caption,
                    color = MmColors.current.textTertiary,
                    modifier = Modifier
                        .padding(horizontal = MmSpacing.gutter)
                        .padding(top = MmSpacing.lg),
                )
            },
            result = {
                MmSection(
                    title = stringResource(R.string.afford_results),
                    topPadding = MmSpacing.section,
                ) {
                    AffordResultPanel(
                        title = stringResource(R.string.afford_registered),
                        subtitle = stringResource(
                            R.string.afford_registered_sub,
                            (assumptions.ltvRegistered * 100).roundToInt(),
                        ),
                        breakdown = result.registered,
                    )
                    Spacer(Modifier.height(MmSpacing.cardGap))
                    AffordResultPanel(
                        title = stringResource(R.string.afford_unregistered),
                        subtitle = stringResource(
                            R.string.afford_unregistered_sub,
                            (assumptions.ltvUnregistered * 100).roundToInt(),
                        ),
                        breakdown = result.unregistered,
                    )
                }
                AffordRail(state = rail, onOpenListing = onOpenListing)
                MmMethodBlock(
                    title = stringResource(R.string.afford_method_title),
                    steps = listOf(
                        stringResource(R.string.afford_method_1),
                        stringResource(R.string.afford_method_2),
                        stringResource(R.string.afford_method_3),
                        stringResource(R.string.afford_method_4),
                        stringResource(R.string.afford_method_5),
                    ),
                    footnote = stringResource(R.string.afford_method_note),
                    modifier = Modifier
                        .padding(horizontal = MmSpacing.gutter)
                        .padding(top = MmSpacing.section),
                )
            },
        )
    }
}

@Composable
private fun AffordResultPanel(
    title: String,
    subtitle: String,
    breakdown: AffordBreakdown,
) {
    val fits = breakdown.maxPriceLkr > 0
    val limitText = stringResource(
        when (breakdown.limitedBy) {
            AffordLimitedBy.MONTHLY -> R.string.afford_limit_monthly
            AffordLimitedBy.LTV -> R.string.afford_limit_ltv
            AffordLimitedBy.CASH -> R.string.afford_limit_cash
        },
    )
    MmResultPanel(
        value = if (fits) LkrFormat.compact(breakdown.maxPriceLkr.toDouble()) else stringResource(R.string.afford_no_answer),
        label = title,
        caption = stringResource(if (fits) R.string.afford_max_price else R.string.afford_nothing_fits),
        rows = listOf(
            MmResultRow(
                label = stringResource(R.string.afford_down),
                value = LkrFormat.compact(breakdown.downPaymentLkr.toDouble()),
            ),
            MmResultRow(
                label = stringResource(R.string.afford_upfront),
                value = LkrFormat.compact(breakdown.upfrontCostsLkr.toDouble()),
            ),
            MmResultRow(
                label = stringResource(R.string.afford_loan_line),
                value = LkrFormat.compact(breakdown.loanLkr.toDouble()),
            ),
            MmResultRow(
                label = stringResource(R.string.afford_monthly_line),
                value = LkrFormat.monthly(breakdown.monthlyLkr.toDouble()),
            ),
        ),
        footnote = "$subtitle. $limitText",
    )
}

/** The live "cars that fit" rail: real ads at or under the ceiling. */
@Composable
private fun AffordRail(state: AffordRailState, onOpenListing: (Int) -> Unit) {
    if (state.ceilingLkr <= 0L) return
    val price = LkrFormat.compact(state.ceilingLkr.toDouble())
    val title = if (state.loading && state.listings.isEmpty()) {
        stringResource(R.string.afford_rail_loading, price)
    } else {
        stringResource(R.string.afford_rail_title, state.total, price)
    }
    Column(Modifier.padding(top = MmSpacing.section)) {
        MmSectionHeader(
            title = title,
            eyebrow = stringResource(R.string.afford_rail_eyebrow),
        )
        Spacer(Modifier.height(MmSpacing.md))
        if (state.listings.isEmpty()) {
            Text(
                text = stringResource(R.string.afford_rail_none),
                style = MmType.current.bodyS,
                color = MmColors.current.textSecondary,
                modifier = Modifier.padding(horizontal = MmSpacing.gutter),
            )
        } else {
            BoxWithConstraints {
                val cardWidth = if (maxWidth <= 480.dp) 212.dp else (maxWidth * 0.42f).coerceAtMost(320.dp)
                LazyRow(
                    contentPadding = PaddingValues(horizontal = MmSpacing.gutter),
                    horizontalArrangement = Arrangement.spacedBy(MmSpacing.cardGap),
                ) {
                    items(state.listings, key = { it.id }) { listing ->
                        AffordListingCard(
                            listing = listing,
                            width = cardWidth,
                            onClick = { onOpenListing(listing.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AffordListingCard(listing: Listing, width: Dp, onClick: () -> Unit) {
    val c = MmColors.current
    val label = stringResource(
        R.string.afford_cd,
        listing.displayName,
        LkrFormat.price(listing.priceLkr),
    )
    val meta = listOfNotNull(listing.year?.toString(), listing.district).joinToString(" · ")
    Column(
        modifier = Modifier
            .width(width)
            .clip(MmShapes.lg)
            .background(c.surfaceRaised)
            .border(1.dp, c.outline, MmShapes.lg)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = label },
    ) {
        ListingImage(
            model = listing.thumbnailUrl ?: listing.images.firstOrNull(),
            contentDescription = null,
            modifier = Modifier.fillMaxWidth().height(112.dp),
        )
        Column(Modifier.padding(MmSpacing.md)) {
            Text(
                text = listing.displayName,
                style = MmType.current.labelS,
                color = c.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(MmSpacing.xs))
            Text(
                text = LkrFormat.price(listing.priceLkr),
                style = MmType.current.priceS,
                color = c.textPrimary,
            )
            if (meta.isNotBlank()) {
                Text(
                    text = meta,
                    style = MmType.current.caption,
                    color = c.textTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun AffordCheckRow(checked: Boolean, onCheckedChange: (Boolean) -> Unit, text: String) {
    val c = MmColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = onCheckedChange),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = null,
            colors = CheckboxDefaults.colors(
                checkedColor = c.brand,
                uncheckedColor = c.outlineStrong,
                checkmarkColor = c.textOnBrand,
            ),
        )
        Text(
            text = text,
            style = MmType.current.bodyS,
            color = c.textSecondary,
            modifier = Modifier.weight(1f).padding(start = MmSpacing.xs, end = MmSpacing.sm),
        )
    }
}

private fun String.whole(): Double? = filter(Char::isDigit).takeIf { it.isNotEmpty() }?.toDoubleOrNull()

private fun String.decimal(): Double? =
    filter { it.isDigit() || it == '.' }
        .let { if (it.count { ch -> ch == '.' } > 1) null else it }
        ?.toDoubleOrNull()

private fun String.decimalInput(): String {
    val cleaned = filter { it.isDigit() || it == '.' }
    return if (cleaned.count { it == '.' } > 1) cleaned.dropLast(1) else cleaned
}

private fun Double.plain(): String =
    if (this % 1.0 == 0.0) toLong().toString() else toString()
