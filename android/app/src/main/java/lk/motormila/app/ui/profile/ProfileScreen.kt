package lk.motormila.app.ui.profile

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ElectricCar
import androidx.compose.material.icons.filled.EvStation
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import lk.motormila.app.BuildConfig
import lk.motormila.app.R
import lk.motormila.app.ui.common.MmScreen
import lk.motormila.app.ui.common.ScreenError
import lk.motormila.app.ui.common.ScreenSkeleton
import lk.motormila.app.ui.components.MmButton
import lk.motormila.app.ui.common.LocalMmScreenInsets
import lk.motormila.app.ui.kit.MmCompactHero
import lk.motormila.app.ui.kit.MmStat
import lk.motormila.app.ui.kit.MmStatStrip
import lk.motormila.app.ui.settings.AccountRow
import lk.motormila.app.ui.settings.AccountSection
import lk.motormila.app.ui.theme.MmColors
import lk.motormila.app.ui.theme.MmMotion
import lk.motormila.app.ui.theme.MmSpacing
import lk.motormila.app.ui.theme.MmType
import lk.motormila.app.ui.updates.AppUpdateDialog
import lk.motormila.app.ui.updates.AppUpdateViewModel

/** Navigation targets reachable from the "You" tab. */
data class ProfileActions(
    val onLoginClick: () -> Unit = {},
    val onSettingsClick: () -> Unit = {},
    val onProClick: () -> Unit = {},
    val onDealerClick: () -> Unit = {},
    val onAlertsClick: () -> Unit = {},
    val onNotificationsClick: () -> Unit = {},
    val onEvHubClick: () -> Unit = {},
    val onPulseClick: () -> Unit = {},
    val onBestPicksClick: () -> Unit = {},
    val onCalculatorClick: () -> Unit = {},
    val onCompareClick: () -> Unit = {},
    val onTrendsClick: () -> Unit = {},
    val onPriceIndexClick: () -> Unit = {},
    val onDocsClick: () -> Unit = {},
    val onPricingClick: () -> Unit = {},
    val onPermitsClick: () -> Unit = {},
    val onSellClick: () -> Unit = {},
    val onAdminClick: () -> Unit = {},
    val onEvChargersClick: () -> Unit = {},
    val onPrivacyClick: () -> Unit = {},
    val onTermsClick: () -> Unit = {},
    val onCheckUpdates: (() -> Unit)? = null,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    onLoginClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onProClick: () -> Unit,
    onDealerClick: () -> Unit,
    onAlertsClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onEvHubClick: () -> Unit = {},
    onPulseClick: () -> Unit = {},
    onBestPicksClick: () -> Unit = {},
    onCalculatorClick: () -> Unit = {},
    onCompareClick: () -> Unit = {},
    onTrendsClick: () -> Unit = {},
    onPriceIndexClick: () -> Unit = {},
    onDocsClick: () -> Unit = {},
    onPricingClick: () -> Unit = {},
    onPermitsClick: () -> Unit = {},
    onSellClick: () -> Unit = {},
    onAdminClick: () -> Unit = {},
    onEvChargersClick: () -> Unit = {},
    onPrivacyClick: () -> Unit = {},
    onTermsClick: () -> Unit = {},
    viewModel: ProfileViewModel = hiltViewModel(),
    updateViewModel: AppUpdateViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val updateState by updateViewModel.state.collectAsStateWithLifecycle()
    val snacks = remember { SnackbarHostState() }

    LaunchedEffect(state.error) {
        state.error?.let {
            snacks.showSnackbar(it)
            viewModel.onEvent(ProfileUiEvent.DismissError)
        }
    }
    val upToDate = stringResource(R.string.update_up_to_date)
    val downloadFailed = stringResource(R.string.update_download_failed)
    LaunchedEffect(updateState.manuallyCheckedWithNoUpdate) {
        if (updateState.manuallyCheckedWithNoUpdate) {
            snacks.showSnackbar(upToDate)
            updateViewModel.consumeNoUpdateFeedback()
        }
    }
    LaunchedEffect(updateState.downloadFailedTick) {
        if (updateState.downloadFailedTick > 0) {
            snacks.showSnackbar(downloadFailed)
            updateViewModel.consumeDownloadFailure()
        }
    }

    val actions = ProfileActions(
        onLoginClick, onSettingsClick, onProClick, onDealerClick, onAlertsClick, onNotificationsClick,
        onEvHubClick, onPulseClick, onBestPicksClick, onCalculatorClick, onCompareClick, onTrendsClick,
        onPriceIndexClick, onDocsClick, onPricingClick, onPermitsClick, onSellClick, onAdminClick,
        onEvChargersClick, onPrivacyClick, onTermsClick,
        // The Play build updates through the Play Store; the self-updater row would always say "up to date".
        onCheckUpdates = if (BuildConfig.SELF_UPDATE_ENABLED) {
            { updateViewModel.manualCheck(BuildConfig.VERSION_CODE) }
        } else {
            null
        },
    )

    val reducedMotion = MmMotion.reduced
    MmScreen(title = stringResource(R.string.scr_profile_title), showBack = false, snackbarHostState = snacks, edgeToEdge = true, largeTitle = false) {
        lk.motormila.app.ui.components.MmPullToRefresh(
            isRefreshing = state.isRefreshing,
            onRefresh = { viewModel.onEvent(ProfileUiEvent.Refresh) },
            indicatorTop = lk.motormila.app.ui.common.LocalMmScreenInsets.current.top,
            modifier = Modifier.fillMaxSize(),
        ) {
            AnimatedContent(
                targetState = when {
                    state.isLoading -> 0
                    state.profile == null -> 1
                    else -> 2
                },
                transitionSpec = { MmMotion.crossfade(reducedMotion) },
                label = "profile-state",
            ) { phase ->
                when (phase) {
                    0 -> ScreenSkeleton(rows = 4)
                    1 -> ScreenError(state.error, onRetry = { viewModel.onEvent(ProfileUiEvent.Refresh) })
                    else -> state.profile?.let { ProfileContent(it, actions) }
                }
            }
        }
    }

    updateState.available?.let { update ->
        AppUpdateDialog(
            update = update,
            downloading = updateState.downloading,
            onUpdate = { updateViewModel.downloadAndInstall(update) },
            onDismiss = { updateViewModel.dismiss() },
        )
    }
}

@Composable
fun ProfileContent(p: UiProfile, a: ProfileActions) {
    val c = MmColors.current
    val insets = LocalMmScreenInsets.current
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = insets.top, bottom = insets.bottom + MmSpacing.section),
        verticalArrangement = Arrangement.spacedBy(MmSpacing.xxl),
    ) {
        item(key = "account") { AccountHeader(p, a) }
        item(key = "activity") {
            AccountSection(header = stringResource(R.string.scr_profile_activity)) {
                AccountRow(stringResource(R.string.scr_profile_alerts_row), icon = Icons.Filled.NotificationsActive, onClick = a.onAlertsClick)
                AccountRow(stringResource(R.string.scr_profile_inbox), icon = Icons.Filled.Inbox, onClick = a.onNotificationsClick)
            }
        }
        item(key = "market") {
            AccountSection(header = stringResource(R.string.scr_profile_market)) {
                AccountRow(stringResource(R.string.hub_picks_title), icon = Icons.Filled.Star, onClick = a.onBestPicksClick)
                AccountRow(stringResource(R.string.hub_trends_title), icon = Icons.AutoMirrored.Filled.TrendingUp, onClick = a.onTrendsClick)
                AccountRow(stringResource(R.string.hub_index_title), icon = Icons.Filled.ShowChart, onClick = a.onPriceIndexClick)
                AccountRow(stringResource(R.string.hub_pulse_title), icon = Icons.Filled.Campaign, onClick = a.onPulseClick)
                AccountRow(stringResource(R.string.hub_permits_title), icon = Icons.Filled.Gavel, onClick = a.onPermitsClick)
            }
        }
        item(key = "tools") {
            AccountSection(header = stringResource(R.string.scr_profile_tools)) {
                AccountRow(stringResource(R.string.hub_calc_title), icon = Icons.Filled.Calculate, onClick = a.onCalculatorClick)
                AccountRow(stringResource(R.string.hub_compare_title), icon = Icons.AutoMirrored.Filled.CompareArrows, onClick = a.onCompareClick)
                AccountRow(stringResource(R.string.hub_ev_title), icon = Icons.Filled.ElectricCar, iconTint = c.dealGreat, onClick = a.onEvHubClick)
                AccountRow(stringResource(R.string.scr_profile_chargers), icon = Icons.Filled.EvStation, iconTint = c.dealGreat, onClick = a.onEvChargersClick)
                AccountRow(stringResource(R.string.hub_docs_title), icon = Icons.AutoMirrored.Filled.MenuBook, onClick = a.onDocsClick)
            }
        }
        item(key = "sell") {
            AccountSection(header = stringResource(R.string.scr_profile_selling)) {
                AccountRow(stringResource(R.string.sell_title), icon = Icons.Filled.Sell, onClick = a.onSellClick)
                AccountRow(stringResource(R.string.scr_profile_dealer), icon = Icons.Filled.Storefront, onClick = a.onDealerClick)
            }
        }
        item(key = "app") {
            AccountSection(
                header = stringResource(R.string.scr_profile_app),
                footer = stringResource(R.string.scr_profile_version, BuildConfig.VERSION_NAME),
            ) {
                AccountRow(
                    if (p.isPro) stringResource(R.string.scr_profile_pro_dashboard) else stringResource(R.string.scr_price_title),
                    icon = Icons.Filled.WorkspacePremium,
                    iconTint = c.caution,
                    value = if (p.isPro) null else stringResource(R.string.scr_price_badge),
                    onClick = if (p.isPro) a.onProClick else a.onPricingClick,
                )
                AccountRow(stringResource(R.string.settings_title), icon = Icons.Filled.Settings, onClick = a.onSettingsClick)
                a.onCheckUpdates?.let {
                    AccountRow(stringResource(R.string.profile_check_updates), icon = Icons.Filled.SystemUpdate, onClick = it)
                }
                if (p.isAdmin) {
                    AccountRow(stringResource(R.string.scr_profile_admin), icon = Icons.Filled.AdminPanelSettings, iconTint = c.danger, onClick = a.onAdminClick)
                }
                AccountRow(stringResource(R.string.settings_privacy_title), icon = Icons.Filled.Policy, onClick = a.onPrivacyClick)
                AccountRow(stringResource(R.string.settings_terms_title), icon = Icons.Filled.Description, onClick = a.onTermsClick)
            }
        }
    }
}

@Composable
private fun AccountHeader(p: UiProfile, a: ProfileActions) {
    val account = stringResource(R.string.settings_account)
    if (p.loggedIn) {
        val plan = if (p.planName.equals("free", ignoreCase = true)) stringResource(R.string.scr_price_free) else p.planName
        MmCompactHero(
            eyebrow = account,
            title = p.displayName.ifBlank { account },
            body = p.email,
            slot = {
                Column(verticalArrangement = Arrangement.spacedBy(MmSpacing.sm)) {
                    if (p.isAdmin) {
                        Text(
                            stringResource(R.string.scr_profile_admin_tag),
                            style = MmType.current.label,
                            color = MmColors.current.textSecondary,
                        )
                    }
                    MmStatStrip(
                        listOf(
                            MmStat(stringResource(R.string.scr_profile_watched), p.watchlistCount.toString(), stringResource(R.string.account_v3_watch_source)),
                            MmStat(stringResource(R.string.scr_profile_alerts), p.alertCount.toString(), stringResource(R.string.account_v3_alert_source)),
                            MmStat(stringResource(R.string.account_v3_plan), plan, stringResource(R.string.account_v3_plan_source)),
                        ),
                    )
                }
            },
        )
    } else {
        MmCompactHero(
            eyebrow = account,
            title = stringResource(R.string.scr_profile_guest_title),
            body = stringResource(R.string.scr_profile_guest_body),
            slot = {
                MmButton(stringResource(R.string.scr_profile_sign_in), onClick = a.onLoginClick, modifier = Modifier.fillMaxWidth())
            },
        )
    }
}
