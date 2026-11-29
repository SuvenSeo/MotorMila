package lk.motormila.app.ui.notifications

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import lk.motormila.app.R
import lk.motormila.app.domain.model.AppNotification
import lk.motormila.app.ui.common.MmScreen
import lk.motormila.app.ui.common.ScreenError
import lk.motormila.app.ui.common.ScreenSkeleton
import lk.motormila.app.ui.components.MmButton
import lk.motormila.app.ui.components.MmButtonStyle
import lk.motormila.app.ui.components.MmPullToRefresh
import lk.motormila.app.ui.components.OfflineBanner
import lk.motormila.app.ui.kit.MmCompactHero
import lk.motormila.app.ui.kit.MmHairline
import lk.motormila.app.ui.kit.MmHeroArt
import lk.motormila.app.ui.kit.MmPhotoEmptyPanel
import lk.motormila.app.ui.kit.MmSectionHeader
import lk.motormila.app.ui.theme.MmColors
import lk.motormila.app.ui.theme.MmHaptics
import lk.motormila.app.ui.theme.MmMotion
import lk.motormila.app.ui.theme.MmSpacing
import lk.motormila.app.ui.theme.MmType

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    onOpenNotification: (id: String) -> Unit,
    viewModel: NotificationsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snacks = remember { SnackbarHostState() }
    val reducedMotion = MmMotion.reduced
    val haptics = MmHaptics.current
    val refresh = { viewModel.onEvent(NotificationsUiEvent.Refresh) }
    val title = stringResource(R.string.v19_notif_title)
    val inboxTitle = if (state.unreadCount > 0) stringResource(R.string.v19_notif_title_unread, state.unreadCount) else title
    val locale = LocalConfiguration.current.locales[0]
    val dateTime = remember(locale) {
        DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
            .withLocale(locale).withZone(ZoneId.systemDefault())
    }

    LaunchedEffect(state.error) {
        state.error?.let {
            if (!reducedMotion) haptics.reject()
            snacks.showSnackbar(it)
            viewModel.onEvent(NotificationsUiEvent.DismissError)
        }
    }

    MmScreen(title = title, snackbarHostState = snacks, largeTitle = false) {
        MmPullToRefresh(isRefreshing = state.isRefreshing, onRefresh = refresh, modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = MmSpacing.section),
            ) {
                item(key = "inbox-hero") {
                    MmCompactHero(
                        title = inboxTitle,
                        eyebrow = stringResource(R.string.scr_profile_inbox),
                    )
                }
                if (state.unreadCount > 0) {
                    item(key = "mark-all-read") {
                        MmButton(
                            text = stringResource(R.string.v19_notif_mark_all),
                            onClick = { viewModel.onEvent(NotificationsUiEvent.MarkAllRead) },
                            style = MmButtonStyle.Secondary,
                            modifier = Modifier.padding(horizontal = MmSpacing.gutter).padding(bottom = MmSpacing.lg),
                        )
                    }
                }
                if (state.offline) {
                    item(key = "offline") {
                        Box(Modifier.padding(horizontal = MmSpacing.gutter)) { OfflineBanner(visible = true) }
                    }
                }
                when {
                    state.isLoading -> item(key = "loading") { ScreenSkeleton(rows = 4) }
                    state.error != null && state.items.isEmpty() ->
                        item(key = "error") { ScreenError(state.error, onRetry = refresh) }
                    state.items.isEmpty() -> item(key = "empty") {
                        MmPhotoEmptyPanel(
                            image = MmHeroArt.buy,
                            title = stringResource(R.string.v19_notif_empty_title),
                            message = stringResource(R.string.v19_notif_empty_body),
                            actionLabel = stringResource(R.string.inbox_v3_refresh),
                            onAction = refresh,
                            modifier = Modifier.padding(horizontal = MmSpacing.gutter),
                        )
                    }
                    else -> {
                        item(key = "messages-title") {
                            MmSectionHeader(
                                title = stringResource(R.string.inbox_v3_messages),
                                modifier = Modifier.padding(bottom = MmSpacing.md),
                            )
                            MmHairline(Modifier.padding(horizontal = MmSpacing.gutter))
                        }
                        items(state.items, key = { it.id }) { notification ->
                            val timestamp = remember(notification.createdAt, dateTime) {
                                runCatching { dateTime.format(Instant.parse(notification.createdAt)) }
                                    .getOrDefault(notification.createdAt)
                            }
                            NotificationRow(notification, timestamp) {
                                if (!reducedMotion) haptics.press()
                                viewModel.onEvent(NotificationsUiEvent.MarkRead(notification.id.toString()))
                                onOpenNotification(notification.id.toString())
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationRow(notification: AppNotification, timestamp: String, onOpen: () -> Unit) {
    val colors = MmColors.current
    val type = MmType.current
    val kindLabel = stringResource(
        if (notification.kind == "listing") R.string.v19_notif_kind_listing else R.string.v19_notif_kind_alert,
    )
    val stateLabel = stringResource(
        if (notification.isRead) R.string.v19_notif_read else R.string.v19_notif_unread,
    )
    Column(Modifier.padding(horizontal = MmSpacing.gutter)) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = MmSpacing.touch)
                .clickable(role = Role.Button, onClick = onOpen)
                .semantics { stateDescription = stateLabel }
                .padding(vertical = MmSpacing.md),
            horizontalArrangement = Arrangement.spacedBy(MmSpacing.sm),
        ) {
            Box(Modifier.size(MmSpacing.sm)) {
                if (!notification.isRead) {
                    Box(Modifier.size(MmSpacing.xs).align(Alignment.Center).background(colors.brandText, CircleShape))
                }
            }
            Column(Modifier.weight(2f), verticalArrangement = Arrangement.spacedBy(MmSpacing.xs)) {
                Text(kindLabel, style = type.labelS, color = colors.textSecondary)
                Text(notification.title, style = type.titleS, color = colors.textPrimary)
                Text(notification.body, style = type.bodyS, color = colors.textSecondary)
            }
            Text(
                timestamp, style = type.caption, color = colors.textSecondary,
                modifier = Modifier.weight(1f), textAlign = TextAlign.End,
            )
        }
        MmHairline()
    }
}
