package lk.motormila.app.ui.pro

import android.app.Activity
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.io.File
import lk.motormila.app.BuildConfig
import lk.motormila.app.R
import lk.motormila.app.billing.BillingState
import lk.motormila.app.ui.common.MmScreen
import lk.motormila.app.ui.common.PRO_COMING_SOON
import lk.motormila.app.ui.common.mmScreenPadding
import lk.motormila.app.ui.components.MmButton
import lk.motormila.app.ui.kit.MmCompactHero
import lk.motormila.app.ui.theme.MmColors
import lk.motormila.app.ui.theme.MmMotion
import lk.motormila.app.ui.theme.MmShapes
import lk.motormila.app.ui.theme.MmSpacing
import lk.motormila.app.ui.theme.MmType
import lk.motormila.app.ui.theme.rememberHaptics

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProScreen(
    onOpenCheckout: (url: String) -> Unit,
    onOpenDistrict: (district: String) -> Unit,
    viewModel: ProViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val billingState by viewModel.billingState.collectAsStateWithLifecycle()
    val snacks = remember { SnackbarHostState() }
    val reducedMotion = MmMotion.reduced
    val haptics = rememberHaptics()
    val context = LocalContext.current
    val activity = context as? Activity
    var paywallOpen by remember { mutableStateOf(false) }

    fun tapConfirm() {
        if (!reducedMotion) haptics.tick()
    }

    LaunchedEffect(state.error, state.billingError, state.checkoutMessage) {
        (state.error ?: state.billingError ?: state.checkoutMessage)?.let {
            if (state.billingError != null && !reducedMotion) haptics.reject()
            snacks.showSnackbar(it)
            viewModel.onEvent(ProUiEvent.DismissError)
        }
    }
    LaunchedEffect(state.checkoutUrl) {
        state.checkoutUrl?.let {
            if (!reducedMotion) haptics.confirm()
            onOpenCheckout(it)
            viewModel.onEvent(ProUiEvent.ConsumeCheckout)
        }
    }
    LaunchedEffect(state.billingMessageRes) {
        state.billingMessageRes?.let { res ->
            snacks.showSnackbar(context.getString(res))
            viewModel.onEvent(ProUiEvent.DismissError)
        }
    }
    LaunchedEffect(billingState) {
        when (billingState) {
            is BillingState.Purchased -> {
                if (!reducedMotion) haptics.confirm()
                snacks.showSnackbar(context.getString(R.string.billing_pro_unlocked))
                viewModel.onEvent(ProUiEvent.Refresh)
            }
            BillingState.Pending -> snacks.showSnackbar(context.getString(R.string.billing_pending))
            BillingState.VerificationFailed ->
                snacks.showSnackbar(context.getString(R.string.billing_verification_failed))
            else -> Unit
        }
    }
    LaunchedEffect(state.isPro, state.isLoading) {
        if (!PRO_COMING_SOON && !state.isLoading && !state.isPro) paywallOpen = true
    }

    MmScreen(
        title = stringResource(R.string.scr_pro_title),
        snackbarHostState = snacks,
        largeTitle = false,
    ) {
        if (PRO_COMING_SOON && !state.isLoading && !state.isPro) {
            ProPreview(comingSoon = true)
        } else {
            PullToRefreshBox(
                isRefreshing = false,
                onRefresh = { viewModel.onEvent(ProUiEvent.Refresh) },
                modifier = Modifier.fillMaxSize(),
            ) {
                val error = state.error
                when {
                    state.isLoading -> ProDeskNotice(stringResource(R.string.pp3_pro_loading))
                    !state.isPro -> ProPreview(
                        comingSoon = false,
                        onUpgrade = { paywallOpen = true },
                        onOpenDistrict = { tapConfirm(); onOpenDistrict(it) },
                    )
                    error != null && state.snapshot == null -> ProDeskNotice(error) {
                        viewModel.onEvent(ProUiEvent.Refresh)
                    }
                    else -> ProWorkspace(
                        state = state,
                        onOpenDistrict = { tapConfirm(); onOpenDistrict(it) },
                        onSelectLane = { make, model ->
                            tapConfirm()
                            viewModel.onEvent(ProUiEvent.SelectLane(make, model))
                        },
                        onToggleDistrict = { district ->
                            tapConfirm()
                            viewModel.onEvent(ProUiEvent.ToggleDistrictDetail(district))
                        },
                        onThreshold = { pct ->
                            tapConfirm()
                            viewModel.onEvent(ProUiEvent.ThresholdChanged(pct))
                        },
                        onExportCsv = {
                            tapConfirm()
                            shareProCsv(context, state)
                        },
                    )
                }
            }
        }

        if (!PRO_COMING_SOON && paywallOpen && !state.isPro) {
            ModalBottomSheet(
                onDismissRequest = { paywallOpen = false },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                shape = MmShapes.sheet,
                containerColor = MmColors.current.surfaceRaised,
                contentColor = MmColors.current.textPrimary,
            ) {
                Column(
                    Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                        .padding(horizontal = MmSpacing.gutter)
                        .padding(bottom = MmSpacing.xxl),
                    verticalArrangement = Arrangement.spacedBy(MmSpacing.md),
                ) {
                    Text(
                        stringResource(R.string.pp3_pro_unlock),
                        style = MmType.current.titleL,
                        color = MmColors.current.textPrimary,
                    )
                    Text(
                        stringResource(R.string.pp3_pro_paywall_body),
                        style = MmType.current.bodyM,
                        color = MmColors.current.textSecondary,
                    )
                    if (billingState is BillingState.Purchased) {
                        Text(
                            stringResource(R.string.billing_pro_unlocked),
                            style = MmType.current.bodyM,
                            color = MmColors.current.brandText,
                        )
                    }
                    MmButton(
                        text = stringResource(
                            if (BuildConfig.PLAY_BILLING_ENABLED) R.string.billing_subscribe_play
                            else R.string.billing_continue_checkout,
                        ),
                        onClick = {
                            tapConfirm()
                            if (activity != null) viewModel.onCheckout(activity)
                            else viewModel.onEvent(ProUiEvent.CheckoutIntent)
                        },
                        loading = state.billingLoading,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun ProDeskNotice(message: String, onRetry: (() -> Unit)? = null) {
    val c = MmColors.current
    LazyColumn(
        Modifier.fillMaxSize().background(c.background),
        contentPadding = mmScreenPadding(bottom = MmSpacing.xl),
    ) {
        item {
            MmCompactHero(
                title = stringResource(R.string.pp3_pro_desk_title),
                eyebrow = stringResource(R.string.scr_pro_title),
            )
            Column(
                Modifier.fillMaxWidth().padding(horizontal = MmSpacing.gutter),
                verticalArrangement = Arrangement.spacedBy(MmSpacing.md),
            ) {
                Text(message, style = MmType.current.bodyM, color = c.textSecondary)
                if (onRetry != null) {
                    MmButton(text = stringResource(R.string.pp3_pro_retry), onClick = onRetry)
                }
            }
        }
    }
}

private fun shareProCsv(context: Context, state: ProUiState) {
    val csv = ProCsvExport.build(
        snapshot = state.snapshot,
        lanes = state.lanes,
        districts = state.districts,
        arbitrage = state.arbitrage,
    )
    val dir = File(context.cacheDir, "share").apply { mkdirs() }
    val file = File(dir, "motormila-pro-report.csv")
    file.writeText(csv)
    val uri = FileProvider.getUriForFile(
        context,
        context.packageName + ".fileprovider",
        file,
    )
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/csv"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.pp3_pro_share_title))
        putExtra(Intent.EXTRA_TEXT, context.getString(R.string.pp3_pro_share_body))
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, context.getString(R.string.pp3_pro_share_chooser)))
}
