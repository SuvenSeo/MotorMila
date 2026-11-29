package lk.motormila.app.ui.ev

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import lk.motormila.app.R
import lk.motormila.app.domain.model.ChargingStation
import lk.motormila.app.ui.components.MmButton
import lk.motormila.app.ui.components.MmButtonStyle
import lk.motormila.app.ui.components.MmIconButton
import lk.motormila.app.ui.kit.MmHairline
import lk.motormila.app.ui.kit.MmSurfaceBand
import lk.motormila.app.ui.theme.MmColors
import lk.motormila.app.ui.theme.MmMotion
import lk.motormila.app.ui.theme.MmShapes
import lk.motormila.app.ui.theme.MmSpacing
import lk.motormila.app.ui.theme.MmType

internal val EvRadiusOptionsKm = listOf(10, 25, 50, 100)

@Composable
internal fun EvScreenFrame(
    title: String,
    onBack: () -> Unit,
    onRefresh: (() -> Unit)? = null,
    refreshing: Boolean = false,
    content: @Composable () -> Unit,
) {
    val c = MmColors.current
    Column(Modifier.fillMaxSize().background(c.background).safeDrawingPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(start = MmSpacing.xs, end = MmSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(MmSpacing.sm),
        ) {
            MmIconButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.scr_back),
                onClick = onBack,
            )
            Text(
                text = title,
                modifier = Modifier.weight(1f).padding(vertical = MmSpacing.xs),
                style = MmType.current.titleS,
                color = c.textPrimary,
            )
            if (onRefresh != null) {
                MmIconButton(
                    icon = Icons.Filled.Refresh,
                    contentDescription = stringResource(R.string.hub_ev_cd_refresh),
                    onClick = onRefresh,
                    enabled = !refreshing,
                )
            }
        }
        MmHairline()
        Box(Modifier.weight(1f).fillMaxWidth()) { content() }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun EvRadiusChoices(selectedKm: Int, onSelect: (Int) -> Unit) {
    val c = MmColors.current
    Column(verticalArrangement = Arrangement.spacedBy(MmSpacing.sm)) {
        Text(stringResource(R.string.ui_ev_radius), style = MmType.current.label, color = c.textPrimary)
        FlowRow(
            modifier = Modifier.fillMaxWidth().selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(MmSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(MmSpacing.sm),
        ) {
            EvRadiusOptionsKm.forEach { km ->
                EvFilterChoice(
                    label = stringResource(R.string.hub_ev_radius_km, km),
                    selected = selectedKm == km,
                    onClick = { onSelect(km) },
                )
            }
        }
    }
}

@Composable
internal fun EvFilterChoice(label: String, selected: Boolean, onClick: () -> Unit) {
    val c = MmColors.current
    Box(
        modifier = Modifier
            .widthIn(min = MmSpacing.touch)
            .heightIn(min = MmSpacing.touch)
            .clip(MmShapes.sm)
            .background(if (selected) c.brandContainer else c.surfaceRaised)
            .border(1.dp, if (selected) c.brandText else c.outline, MmShapes.sm)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = MmSpacing.md, vertical = MmSpacing.sm),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = MmType.current.labelS, color = if (selected) c.onBrandContainer else c.textPrimary)
    }
}

@Composable
internal fun EvStationRow(station: ChargingStation, onOpenUrl: ((String) -> Unit)? = null) {
    val c = MmColors.current
    val distance = station.distanceKm?.takeIf { it.isFinite() && it >= 0 }?.let {
        stringResource(R.string.hub_ev_charger_distance, it)
    } ?: stringResource(R.string.market_ev_distance_unlisted)
    val name = station.name.ifBlank { stringResource(R.string.market_ev_station_unnamed) }
    val place = listOfNotNull(station.town, station.address).filter { it.isNotBlank() }.distinct().joinToString(" · ")
    val connectors = station.connectors.filter { it.isNotBlank() }.joinToString(" · ").ifBlank {
        stringResource(R.string.market_ev_connector_unlisted)
    }
    Column(
        Modifier.fillMaxWidth().padding(vertical = MmSpacing.md),
        verticalArrangement = Arrangement.spacedBy(MmSpacing.xs),
    ) {
        Text(distance, style = MmType.current.numeric, color = c.textSecondary)
        Text(name, style = MmType.current.titleS, color = c.textPrimary)
        if (place.isNotBlank()) {
            Text(place, style = MmType.current.bodyS, color = c.textSecondary)
        }
        Text(connectors, style = MmType.current.bodyS, color = c.textPrimary)
        if (onOpenUrl != null) {
            Text(
                text = station.status?.takeIf { it.isNotBlank() }
                    ?: stringResource(R.string.market_ev_status_unlisted),
                style = MmType.current.caption,
                color = c.textSecondary,
            )
            val lat = station.lat
            val lng = station.lng
            if (lat != null && lng != null) {
                MmButton(
                    text = stringResource(R.string.market_ev_open_map),
                    onClick = { onOpenUrl("https://www.openstreetmap.org/?mlat=$lat&mlon=$lng#map=16/$lat/$lng") },
                    style = MmButtonStyle.Ghost,
                    trailingIcon = Icons.AutoMirrored.Filled.OpenInNew,
                    haptic = !MmMotion.reduced,
                )
            }
        }
    }
}

@Composable
internal fun EvStatus(
    title: String,
    description: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    onDismiss: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val c = MmColors.current
    MmSurfaceBand(modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
        Column(verticalArrangement = Arrangement.spacedBy(MmSpacing.sm)) {
            Text(title, style = MmType.current.titleS, color = c.textPrimary)
            if (!description.isNullOrBlank()) {
                Text(description, style = MmType.current.bodyS, color = c.textSecondary)
            }
            if (onAction != null && actionLabel != null) {
                MmButton(text = actionLabel, onClick = onAction, style = MmButtonStyle.Secondary, haptic = !MmMotion.reduced)
            }
            if (onDismiss != null) {
                MmButton(
                    text = stringResource(R.string.market_ev_dismiss),
                    onClick = onDismiss,
                    style = MmButtonStyle.Ghost,
                    haptic = !MmMotion.reduced,
                )
            }
        }
    }
}
