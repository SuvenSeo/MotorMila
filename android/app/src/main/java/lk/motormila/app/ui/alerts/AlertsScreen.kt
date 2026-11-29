package lk.motormila.app.ui.alerts

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import lk.motormila.app.R
import lk.motormila.app.core.format.formatPct
import lk.motormila.app.core.ui.ErrorRetry
import lk.motormila.app.core.ui.SkeletonList
import lk.motormila.app.domain.model.Alert
import lk.motormila.app.domain.model.AlertMatch
import lk.motormila.app.ui.common.MmScreen
import lk.motormila.app.ui.components.MmButton
import lk.motormila.app.ui.components.MmButtonStyle
import lk.motormila.app.ui.components.MmPriceFormat
import lk.motormila.app.ui.components.OfflineBanner
import lk.motormila.app.ui.kit.MmCompactHero
import lk.motormila.app.ui.kit.MmHairline
import lk.motormila.app.ui.kit.MmHeroArt
import lk.motormila.app.ui.kit.MmPhotoEmptyPanel
import lk.motormila.app.ui.kit.MmSectionHeader
import lk.motormila.app.ui.theme.MmColors
import lk.motormila.app.ui.theme.MmMotion
import lk.motormila.app.ui.theme.MmShapes
import lk.motormila.app.ui.theme.MmSpacing
import lk.motormila.app.ui.theme.MmType
import lk.motormila.app.ui.theme.rememberHaptics

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlertsScreen(
    onOpenDetail: (id: Int) -> Unit,
    onUpgrade: () -> Unit,
    onSignIn: () -> Unit = {},
    viewModel: AlertsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snacks = remember { SnackbarHostState() }
    var sheetOpen by rememberSaveable { mutableStateOf(false) }
    val reduced = MmMotion.reduced
    val haptics = rememberHaptics()
    val filledFromListing = stringResource(R.string.v19_alerts_prefilled)
    val savedMessage = stringResource(R.string.alert_v3_saved)

    LaunchedEffect(state.error, sheetOpen) {
        state.error?.let {
            if (!reduced) haptics.reject()
            if (!sheetOpen && state.alerts.isNotEmpty()) {
                snacks.showSnackbar(it)
                viewModel.onEvent(AlertsUiEvent.DismissError)
            }
        }
    }
    lk.motormila.app.core.notifications.NotificationPermissionPrompt(
        trigger = state.justCreatedId != null,
    )
    LaunchedEffect(state.justCreatedId) {
        if (state.justCreatedId != null) {
            sheetOpen = false
            if (!reduced) haptics.confirm()
            snacks.showSnackbar(savedMessage)
            viewModel.onEvent(AlertsUiEvent.ConsumeCreated)
        }
    }
    LaunchedEffect(state.prefillFromListing) {
        if (state.prefillFromListing) sheetOpen = true
    }
    LaunchedEffect(state.justPrefill) {
        if (state.justPrefill) viewModel.onEvent(AlertsUiEvent.ConsumePrefill)
    }

    MmScreen(title = "", largeTitle = false, snackbarHostState = snacks) {
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = { viewModel.onEvent(AlertsUiEvent.Refresh) },
            modifier = Modifier.fillMaxSize(),
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = MmSpacing.xl),
                verticalArrangement = Arrangement.spacedBy(MmSpacing.lg),
            ) {
                item {
                    MmCompactHero(
                        title = if (state.unreadCount > 0) {
                            stringResource(R.string.v19_alerts_title_unread, state.unreadCount)
                        } else {
                            stringResource(R.string.v19_alerts_title)
                        },
                        eyebrow = stringResource(R.string.alert_v3_market_watch),
                        body = stringResource(R.string.alert_v3_hero_body),
                        slot = if (state.alerts.isNotEmpty()) {
                            {
                                MmButton(
                                    text = stringResource(R.string.v19_alerts_new),
                                    leadingIcon = Icons.Filled.Add,
                                    onClick = { sheetOpen = true },
                                )
                            }
                        } else null,
                    )
                }
                if (state.offline) item { OfflineBanner(visible = true) }
                if (!state.signedIn || state.signInRequired) {
                    item {
                        Column(Modifier.padding(horizontal = MmSpacing.gutter)) {
                            SignInRequired(emphasised = state.signInRequired, onSignIn = onSignIn)
                        }
                    }
                }
                when {
                    state.isLoading -> item { SkeletonList() }
                    state.error != null && state.alerts.isEmpty() && !state.prefillFromListing && !sheetOpen ->
                        item {
                            ErrorRetry(
                                state.error ?: stringResource(R.string.v19_error_generic_title),
                                onRetry = { viewModel.onEvent(AlertsUiEvent.Refresh) },
                            )
                        }
                    state.alerts.isEmpty() -> item {
                        MmPhotoEmptyPanel(
                            image = MmHeroArt.buy,
                            title = stringResource(R.string.v19_alerts_empty_title),
                            message = stringResource(R.string.alert_v3_empty),
                            actionLabel = stringResource(R.string.v19_alerts_new),
                            onAction = { sheetOpen = true },
                            modifier = Modifier.padding(horizontal = MmSpacing.gutter),
                        )
                    }
                    else -> {
                        item {
                            MmSectionHeader(
                                title = stringResource(R.string.alert_v3_saved_alerts),
                                eyebrow = stringResource(R.string.v19_alerts_active, state.alerts.count { it.active }),
                            )
                            Column(Modifier.padding(horizontal = MmSpacing.gutter)) {
                                if (state.matchesLoading) {
                                    Text(
                                        stringResource(R.string.v19_alerts_matching),
                                        style = MmType.current.bodyS,
                                        color = MmColors.current.textSecondary,
                                    )
                                } else {
                                    MmButton(
                                        text = stringResource(R.string.v19_alerts_refresh_matches),
                                        style = MmButtonStyle.Ghost,
                                        onClick = { viewModel.onEvent(AlertsUiEvent.RefreshMatches) },
                                    )
                                }
                                MmHairline()
                            }
                        }
                        items(state.alerts, key = { it.id }) { alert ->
                            AlertRow(
                                alert = alert,
                                toggling = alert.id in state.togglingIds,
                                channelUpdating = alert.id in state.channelUpdatingIds,
                                isPro = state.isPro,
                                matches = state.matches.filter { m -> m.alertId == alert.id },
                                onOpenDetail = { if (!reduced) haptics.tick(); onOpenDetail(it) },
                                onToggle = { viewModel.onEvent(AlertsUiEvent.ToggleActive(alert.id, it)) },
                                onEdit = {
                                    viewModel.onEvent(AlertsUiEvent.Prefill(alert.id))
                                    sheetOpen = true
                                },
                                onDelete = { viewModel.onEvent(AlertsUiEvent.Delete(alert.id)) },
                                onUpgrade = onUpgrade,
                                onToggleChannel = { viewModel.onEvent(AlertsUiEvent.ToggleAlertChannel(alert.id, it)) },
                                onToggleDelivery = { viewModel.onEvent(AlertsUiEvent.ToggleAlertDelivery(alert.id)) },
                            )
                        }
                    }
                }
            }
        }
    }

    if (sheetOpen && !state.isLoading) {
        val dismiss = {
            if (!state.creating && !state.updating) {
                sheetOpen = false
                if (state.editingId != null) viewModel.onEvent(AlertsUiEvent.CancelEdit)
                if (state.error != null) viewModel.onEvent(AlertsUiEvent.DismissError)
            }
        }
        val c = MmColors.current
        ModalBottomSheet(
            onDismissRequest = dismiss,
            sheetState = rememberModalBottomSheetState(
                skipPartiallyExpanded = true,
                confirmValueChange = { !state.creating && !state.updating },
            ),
            shape = MmShapes.sheet,
            containerColor = c.surfaceRaised,
            contentColor = c.textPrimary,
            scrimColor = c.scrim,
        ) {
            Column(
                Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(bottom = MmSpacing.xl),
            ) {
                MmCompactHero(
                    title = stringResource(if (state.editingId != null) R.string.v19_alerts_edit else R.string.v19_alerts_new),
                    eyebrow = stringResource(R.string.v19_alerts_title),
                    body = if (state.prefillFromListing && state.form.make.isNotBlank() && state.editingId == null) filledFromListing else null,
                )
                CreateForm(state, viewModel, onUpgrade, onSignIn, dismiss)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateForm(
    state: AlertsUiState,
    viewModel: AlertsViewModel,
    onUpgrade: () -> Unit,
    onSignIn: () -> Unit,
    onDismiss: () -> Unit,
) {
    val c = MmColors.current
    val t = MmType.current
    val f = state.form
    val editing = state.editingId != null
    val saving = state.creating || state.updating
    Column(
        Modifier.fillMaxWidth().padding(horizontal = MmSpacing.gutter),
        verticalArrangement = Arrangement.spacedBy(MmSpacing.md),
    ) {
        if (!state.signedIn || state.signInRequired) {
            SignInRequired(emphasised = true, onSignIn = onSignIn)
            MmHairline()
        }
        AlertField(R.string.v19_alerts_make, f.make) { viewModel.onEvent(AlertsUiEvent.FormChanged(f.copy(make = it))) }
        AlertField(R.string.v19_alerts_model_optional, f.model) { viewModel.onEvent(AlertsUiEvent.FormChanged(f.copy(model = it))) }
        AlertField(R.string.v19_alerts_district, f.district) { viewModel.onEvent(AlertsUiEvent.FormChanged(f.copy(district = it))) }
        AlertField(R.string.v19_alerts_max_price, f.maxPrice, R.string.ui_alerts_triggers_at_or_under_this) {
            viewModel.onEvent(AlertsUiEvent.FormChanged(f.copy(maxPrice = it)))
        }
        if (state.isPro) {
            AlertField(R.string.v19_alerts_whatsapp_phone, f.whatsappPhone, R.string.v19_alerts_whatsapp_hint) {
                viewModel.onEvent(AlertsUiEvent.FormChanged(f.copy(whatsappPhone = it)))
            }
            AlertField(R.string.v19_alerts_telegram_chat_id, f.telegramChatId, R.string.v19_alerts_telegram_hint) {
                viewModel.onEvent(AlertsUiEvent.FormChanged(f.copy(telegramChatId = it)))
            }
        }
        Text(stringResource(R.string.v19_alerts_notify_via), style = t.label, color = c.textPrimary)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(MmSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(MmSpacing.sm),
        ) {
            ChannelChoice(stringResource(R.string.v19_alerts_channel_inapp), f.inapp) {
                viewModel.onEvent(AlertsUiEvent.FormChanged(f.copy(inapp = !f.inapp)))
            }
            ChannelChoice(stringResource(R.string.v19_alerts_channel_email), f.email) {
                viewModel.onEvent(AlertsUiEvent.FormChanged(f.copy(email = !f.email)))
            }
            if (state.isPro) {
                ChannelChoice(stringResource(R.string.v19_alerts_channel_whatsapp), f.whatsapp) {
                    viewModel.onEvent(AlertsUiEvent.FormChanged(f.copy(whatsapp = !f.whatsapp)))
                }
                ChannelChoice(stringResource(R.string.v19_alerts_channel_telegram), f.telegram) {
                    viewModel.onEvent(AlertsUiEvent.FormChanged(f.copy(telegram = !f.telegram)))
                }
            }
            ChannelChoice(stringResource(R.string.v19_alerts_channel_push), f.push) {
                viewModel.onEvent(AlertsUiEvent.FormChanged(f.copy(push = !f.push)))
            }
        }
        if (state.isPro) {
            Text(stringResource(R.string.v19_alerts_delivery), style = t.label, color = c.textPrimary)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(MmSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(MmSpacing.sm),
            ) {
                ChannelChoice(stringResource(R.string.v19_alerts_instant), !f.digest) {
                    viewModel.onEvent(AlertsUiEvent.FormChanged(f.copy(digest = false)))
                }
                ChannelChoice(stringResource(R.string.v19_alerts_digest), f.digest) {
                    viewModel.onEvent(AlertsUiEvent.FormChanged(f.copy(digest = true)))
                }
            }
            Row(
                Modifier.fillMaxWidth().heightIn(min = MmSpacing.touch)
                    .toggleable(f.quietHours, role = Role.Switch) { enabled ->
                        viewModel.onEvent(AlertsUiEvent.FormChanged(f.copy(quietHours = enabled)))
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(MmSpacing.md),
            ) {
                Text(stringResource(R.string.v19_alerts_quiet_hours), style = t.bodyM, modifier = Modifier.weight(1f))
                Switch(checked = f.quietHours, onCheckedChange = null)
            }
            Text(stringResource(R.string.v19_alerts_digest_note), style = t.bodyS, color = c.textSecondary)
        }
        if (state.freeCapReached && !editing) {
            Text(stringResource(R.string.v19_alerts_cap), style = t.bodyS, color = c.textSecondary)
            MmButton(text = stringResource(R.string.scr_alerts_cap_cta), style = MmButtonStyle.Secondary, onClick = onUpgrade)
        }
        state.error?.let { Text(it, style = t.bodyS, color = c.danger) }
        MmButton(
            text = stringResource(if (editing) R.string.v19_alerts_save else R.string.v19_alerts_create),
            loading = saving,
            enabled = editing || !state.freeCapReached,
            onClick = { viewModel.onEvent(if (editing) AlertsUiEvent.Update else AlertsUiEvent.Create) },
            modifier = Modifier.fillMaxWidth(),
        )
        MmButton(
            text = stringResource(if (editing) R.string.v19_alerts_cancel_edit else R.string.cancel),
            enabled = !saving,
            onClick = onDismiss,
            style = MmButtonStyle.Ghost,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun AlertField(
    @androidx.annotation.StringRes labelRes: Int,
    value: String,
    @androidx.annotation.StringRes hintRes: Int? = null,
    onChange: (String) -> Unit,
) {
    val c = MmColors.current
    val t = MmType.current
    val label = stringResource(labelRes)
    Column(verticalArrangement = Arrangement.spacedBy(MmSpacing.xs)) {
        Text(label, style = t.label, color = c.textPrimary)
        OutlinedTextField(
            value = value,
            onValueChange = onChange,
            singleLine = true,
            textStyle = t.bodyM,
            shape = MmShapes.sm,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = c.brandText,
                unfocusedBorderColor = c.outlineStrong,
                focusedTextColor = c.textPrimary,
                unfocusedTextColor = c.textPrimary,
            ),
            modifier = Modifier.fillMaxWidth().heightIn(min = MmSpacing.touch).semantics { contentDescription = label },
        )
        hintRes?.let { Text(stringResource(it), style = t.caption, color = c.textSecondary) }
    }
}

@Composable
private fun ChannelChoice(
    label: String,
    selected: Boolean,
    enabled: Boolean = true,
    locked: Boolean = false,
    onToggle: () -> Unit,
) {
    MmButton(
        text = label,
        style = if (selected) MmButtonStyle.Tonal else MmButtonStyle.Secondary,
        leadingIcon = if (locked) Icons.Filled.Lock else null,
        enabled = enabled,
        onClick = onToggle,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AlertRow(
    alert: Alert,
    toggling: Boolean,
    channelUpdating: Boolean,
    isPro: Boolean,
    matches: List<AlertMatch>,
    onOpenDetail: (Int) -> Unit,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onUpgrade: () -> Unit,
    onToggleChannel: (String) -> Unit,
    onToggleDelivery: () -> Unit,
) {
    val c = MmColors.current
    val t = MmType.current
    val mention = alert.district?.takeIf(String::isNotBlank) ?: stringResource(R.string.v19_alerts_any_district)
    val condition = alert.maxPriceLkr?.let {
        stringResource(R.string.alert_v3_condition, MmPriceFormat.full(it), mention)
    } ?: stringResource(R.string.alert_v3_condition_no_limit, mention)
    val channels = parseNotifyChannels(alert.notifyChannels)
    val flat = matches.flatMap { it.listings }.take(5)
    var deliveryOpen by rememberSaveable(alert.id) { mutableStateOf(false) }
    Column(
        Modifier.fillMaxWidth().padding(horizontal = MmSpacing.gutter),
        verticalArrangement = Arrangement.spacedBy(MmSpacing.sm),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(MmSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(MmSpacing.xs)) {
                Text(alert.title, style = t.titleS, color = c.textPrimary)
                Text(condition, style = t.bodyM, color = c.textSecondary)
            }
            val toggleLabel = stringResource(if (alert.active) R.string.v19_alerts_deactivate else R.string.v19_alerts_activate)
            Switch(
                checked = alert.active,
                onCheckedChange = onToggle,
                enabled = !toggling,
                modifier = Modifier.heightIn(min = MmSpacing.touch).semantics { contentDescription = toggleLabel },
            )
        }

        if (!alert.active) {
            Text(stringResource(R.string.v19_alerts_paused), style = t.caption, color = c.textSecondary)
        }
        val channelLabels = channels.map { channelLabel(it) }
        if (channelLabels.isNotEmpty()) {
            Text(channelLabels.joinToString(" · "), style = t.caption, color = c.textSecondary)
        }
        FlowRow(verticalArrangement = Arrangement.spacedBy(MmSpacing.sm)) {
            IconButton(onClick = onEdit, modifier = Modifier.size(MmSpacing.touch)) {
                Icon(Icons.Filled.Edit, stringResource(R.string.v19_alerts_edit_desc), tint = c.textSecondary)
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(MmSpacing.touch)) {
                Icon(Icons.Filled.Delete, stringResource(R.string.v19_alerts_delete_desc), tint = c.textSecondary)
            }
            MmButton(
                text = stringResource(R.string.v19_alerts_delivery),
                onClick = { deliveryOpen = !deliveryOpen },
                style = MmButtonStyle.Ghost,
            )
        }
        if (deliveryOpen) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(MmSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(MmSpacing.sm),
            ) {
                ALERT_CHANNEL_ORDER.forEach { channel ->
                    ChannelChoice(
                        label = channelLabel(channel),
                        selected = channel in channels,
                        enabled = !isPro || !channelUpdating,
                        locked = !isPro && channel !in listOf("push", "email"),
                        onToggle = { if (isPro) onToggleChannel(channel) else onUpgrade() },
                    )
                }
                ChannelChoice(
                    label = stringResource(if (alert.deliveryMode == "digest") R.string.v19_alerts_digest else R.string.v19_alerts_instant),
                    selected = true,
                    enabled = !isPro || !channelUpdating,
                    locked = !isPro,
                    onToggle = { if (isPro) onToggleDelivery() else onUpgrade() },
                )
            }
        }
        if (flat.isNotEmpty()) {
            Text(stringResource(R.string.v19_alerts_matches, flat.size), style = t.label, color = c.textPrimary)
            flat.forEach { match ->
                val price = match.priceLkr
                val maxPrice = alert.maxPriceLkr
                val under = if (price != null && maxPrice != null && maxPrice > 0) (maxPrice - price) / maxPrice * 100 else null
                val metadata = listOfNotNull(
                    price?.let { MmPriceFormat.compact(it) } ?: stringResource(R.string.v19_alerts_price_on_request),
                    match.district?.takeIf(String::isNotBlank),
                    match.dealScore?.let { "★ %.1f".format(it) },
                    under?.takeIf { it >= 0 }?.let { stringResource(R.string.v19_alerts_under_max, formatPct(it, 0)) },
                )
                MmHairline()
                Column(
                    Modifier.fillMaxWidth().heightIn(min = MmSpacing.touch)
                        .clickable(role = Role.Button) { onOpenDetail(match.id) }
                        .padding(vertical = MmSpacing.sm),
                ) {
                    Text(match.title ?: "${match.make.orEmpty()} ${match.model.orEmpty()}".trim(), style = t.label, color = c.brandText)
                    Text(metadata.joinToString(" · "), style = t.caption, color = c.textSecondary)
                }
            }
        }
        MmHairline()
    }
}

@Composable
private fun channelLabel(channel: String): String = when (channel) {
    "inapp" -> stringResource(R.string.v19_alerts_channel_inapp)
    "email" -> stringResource(R.string.v19_alerts_channel_email)
    "whatsapp" -> stringResource(R.string.v19_alerts_channel_whatsapp)
    "telegram" -> stringResource(R.string.v19_alerts_channel_telegram)
    "push" -> stringResource(R.string.v19_alerts_channel_push)
    else -> channel
}

@Composable
private fun SignInRequired(emphasised: Boolean, onSignIn: () -> Unit) {
    val c = MmColors.current
    Column(verticalArrangement = Arrangement.spacedBy(MmSpacing.sm)) {
        Text(
            stringResource(if (emphasised) R.string.v19_alerts_signin_title_emph else R.string.v19_alerts_signin_title),
            style = MmType.current.titleS,
            color = c.textPrimary,
        )
        Text(stringResource(R.string.v19_alerts_signin_body), style = MmType.current.bodyS, color = c.textSecondary)
        MmButton(text = stringResource(R.string.v19_alerts_signin_cta), onClick = onSignIn, style = MmButtonStyle.Secondary)
    }
}
