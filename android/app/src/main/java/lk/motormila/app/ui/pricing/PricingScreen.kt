package lk.motormila.app.ui.pricing

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import lk.motormila.app.BuildConfig
import lk.motormila.app.R
import lk.motormila.app.ui.common.MmScreen
import lk.motormila.app.ui.common.PRO_COMING_SOON
import lk.motormila.app.ui.common.ProNotifyBlock
import lk.motormila.app.ui.common.mmScreenPadding
import lk.motormila.app.ui.components.MmButton
import lk.motormila.app.ui.components.MmButtonStyle
import lk.motormila.app.ui.kit.MmFaq
import lk.motormila.app.ui.kit.MmFaqList
import lk.motormila.app.ui.kit.MmHairline
import lk.motormila.app.ui.kit.MmHeroArt
import lk.motormila.app.ui.kit.MmMethodBlock
import lk.motormila.app.ui.kit.MmPhotoHero
import lk.motormila.app.ui.kit.MmSection
import lk.motormila.app.ui.theme.MmColors
import lk.motormila.app.ui.theme.MmShapes
import lk.motormila.app.ui.theme.MmSpacing
import lk.motormila.app.ui.theme.MmType

@Composable
fun PricingScreen(
    onBack: () -> Unit,
    onSignUp: () -> Unit,
    onOpenPro: () -> Unit,
    onOpenDealer: () -> Unit,
    onOpenHome: () -> Unit,
    onOpenUrl: (String) -> Unit,
    viewModel: PricingViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snacks = remember { SnackbarHostState() }
    LaunchedEffect(state.message) {
        state.message?.let {
            snacks.showSnackbar(it)
            viewModel.consumeMessage()
        }
    }
    MmScreen(
        title = stringResource(R.string.scr_price_title),
        onBack = onBack,
        snackbarHostState = snacks,
        largeTitle = false,
    ) {
        PricingContent(
            isPro = state.isPro,
            externalCheckout = BuildConfig.EXTERNAL_CHECKOUT_ENABLED,
            dealerBusy = state.busyDealer,
            onOpenHome = onOpenHome,
            onOpenPro = onOpenPro,
            onDealer = {
                if (!state.loggedIn) onSignUp()
                else viewModel.dealerCheckout(onOpenUrl, onOpenDealer)
            },
            onOpenDealer = onOpenDealer,
            notify = { ProNotifyBlock() },
        )
    }
}

@Composable
fun PricingContent(
    isPro: Boolean,
    externalCheckout: Boolean,
    dealerBusy: Boolean,
    onOpenHome: () -> Unit,
    onOpenPro: () -> Unit,
    onDealer: () -> Unit,
    onOpenDealer: () -> Unit,
    notify: @Composable () -> Unit,
) {
    val c = MmColors.current
    val type = MmType.current
    LazyColumn(
        Modifier.fillMaxSize().background(c.background),
        contentPadding = mmScreenPadding(bottom = MmSpacing.xl),
    ) {
        item(key = "hero") {
            MmPhotoHero(
                image = MmHeroArt.colombo,
                title = stringResource(if (PRO_COMING_SOON) R.string.pp3_price_hero_title else R.string.scr_price_title),
                accent = if (PRO_COMING_SOON) stringResource(R.string.pp3_price_hero_accent) else null,
                eyebrow = stringResource(R.string.pp3_price_plans),
            )
        }
        item(key = "compare") {
            MmSection(
                title = stringResource(R.string.scr_price_compare),
                eyebrow = stringResource(R.string.pp3_price_plans),
                description = if (PRO_COMING_SOON) stringResource(R.string.scr_price_hero_body) else null,
            ) {
                ComparePlans()
                Spacer(Modifier.height(MmSpacing.md))
                Text(
                    stringResource(R.string.scr_price_free_note),
                    style = type.bodyS,
                    color = c.textSecondary,
                )
                if (PRO_COMING_SOON) {
                    Text(
                        stringResource(R.string.pp3_no_charge),
                        color = c.textSecondary,
                        style = type.bodyS,
                        modifier = Modifier.padding(top = MmSpacing.xs),
                    )
                }
                Spacer(Modifier.height(MmSpacing.lg))
                if (isPro || !PRO_COMING_SOON) {
                    MmButton(
                        text = stringResource(R.string.scr_price_open_pro),
                        onClick = onOpenPro,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    notify()
                }
                MmButton(
                    text = stringResource(R.string.scr_price_free_cta),
                    onClick = onOpenHome,
                    style = MmButtonStyle.Ghost,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        item(key = "dealer") {
            MmSection(
                title = stringResource(R.string.scr_price_dealer_title),
                eyebrow = stringResource(R.string.pp3_price_dealer_eyebrow),
                description = stringResource(
                    if (externalCheckout) R.string.scr_price_dealer_body_web else R.string.scr_price_dealer_body_play,
                ),
            ) {
                MmButton(
                    text = stringResource(
                        if (externalCheckout) R.string.scr_price_dealer_cta else R.string.scr_price_dealer_open,
                    ),
                    onClick = if (externalCheckout) onDealer else onOpenDealer,
                    loading = externalCheckout && dealerBusy,
                    style = MmButtonStyle.Secondary,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        item(key = "method") {
            MmMethodBlock(
                title = stringResource(R.string.pp3_method_title),
                steps = listOf(
                    stringResource(R.string.pp3_method_public_ads),
                    stringResource(R.string.pp3_method_asking),
                ),
                modifier = Modifier.padding(horizontal = MmSpacing.gutter).padding(top = MmSpacing.section),
            )
        }
        item(key = "faq") {
            MmSection(
                title = stringResource(R.string.scr_price_faq),
                eyebrow = stringResource(R.string.pp3_price_faq_eyebrow),
            ) {
                MmFaqList(
                    items = PricingCatalog.faqsFor(externalCheckout).map { faq ->
                        MmFaq(stringResource(faq.question), stringResource(faq.answer))
                    },
                )
            }
        }
    }
}

@Composable
private fun ComparePlans() {
    val c = MmColors.current
    val type = MmType.current
    val free = stringResource(R.string.scr_price_free)
    val pro = stringResource(R.string.scr_price_pro)
    Column(
        Modifier
            .fillMaxWidth()
            .background(c.surfaceRaised, MmShapes.lg)
            .border(1.dp, c.outline, MmShapes.lg)
            .padding(horizontal = MmSpacing.md),
    ) {
        PlanRow {
            Text(
                stringResource(R.string.pp3_price_capability),
                style = type.label,
                color = c.textSecondary,
                modifier = Modifier.weight(1.35f),
            )
            Text(free, style = type.titleS, color = c.textPrimary, modifier = Modifier.weight(1f))
            Text(pro, style = type.titleS, color = c.textPrimary, modifier = Modifier.weight(1f))
        }
        MmHairline()
        PlanRow {
            Text(
                stringResource(R.string.pp3_price_per_month),
                style = type.label,
                color = c.textPrimary,
                modifier = Modifier.weight(1.35f),
            )
            val freePrice = stringResource(R.string.pp3_price_free_monthly)
            val proPrice = stringResource(R.string.pp3_price_pro_monthly)
            val planned = if (PRO_COMING_SOON) stringResource(R.string.pp3_price_planned) else null
            PlanPrice(free, freePrice, Modifier.weight(1f))
            PlanPrice(pro, proPrice, Modifier.weight(1f), planned)
        }
        PricingCatalog.rows.forEach { row ->
            MmHairline()
            PlanRow {
                Text(
                    stringResource(row.label),
                    style = type.bodyS,
                    color = c.textPrimary,
                    modifier = Modifier.weight(1.35f),
                )
                PlanCapability(free, row.free, Modifier.weight(1f))
                PlanCapability(pro, row.pro, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun PlanRow(content: @Composable RowScope.() -> Unit) {
    Row(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}.padding(vertical = MmSpacing.md),
        horizontalArrangement = Arrangement.spacedBy(MmSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
private fun PlanPrice(plan: String, price: String, modifier: Modifier, note: String? = null) {
    val a11y = stringResource(R.string.pp3_labeled_value, plan, listOfNotNull(price, note).joinToString(", "))
    Column(modifier.clearAndSetSemantics { contentDescription = a11y }) {
        Text(price, style = MmType.current.priceM, color = MmColors.current.textPrimary)
        if (note != null) {
            Text(note, style = MmType.current.caption, color = MmColors.current.textSecondary)
        }
    }
}

@Composable
private fun PlanCapability(plan: String, valueRes: Int, modifier: Modifier) {
    val value = stringResource(valueRes)
    val spokenValue = if (valueRes == R.string.scr_price_val_dash) stringResource(R.string.pp3_price_not_included) else value
    val label = stringResource(R.string.pp3_labeled_value, plan, spokenValue)
    Text(
        value,
        color = MmColors.current.textSecondary,
        style = MmType.current.bodyS,
        modifier = modifier.clearAndSetSemantics { contentDescription = label },
    )
}
