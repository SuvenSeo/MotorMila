package lk.motormila.app.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import lk.motormila.app.ui.kit.MmHairline
import lk.motormila.app.ui.kit.MmSectionHeader
import lk.motormila.app.ui.theme.MmColors
import lk.motormila.app.ui.theme.MmHaptics
import lk.motormila.app.ui.theme.MmSpacing
import lk.motormila.app.ui.theme.MmType

@Composable
internal fun AccountSection(
    header: String,
    footer: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(MmSpacing.sm)) {
        MmSectionHeader(title = header)
        Column(Modifier.padding(horizontal = MmSpacing.gutter)) {
            MmHairline()
            content()
        }
        if (footer != null) {
            Text(
                footer,
                style = MmType.current.bodyS,
                color = MmColors.current.textSecondary,
                modifier = Modifier.padding(horizontal = MmSpacing.gutter),
            )
        }
    }
}

@Composable
internal fun AccountRow(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    iconTint: Color = MmColors.current.textSecondary,
    value: String? = null,
    titleColor: Color = MmColors.current.textPrimary,
    onClick: (() -> Unit)? = null,
    selected: Boolean? = null,
    checked: Boolean? = null,
    onCheckedChange: ((Boolean) -> Unit)? = null,
) {
    val colors = MmColors.current
    val haptics = MmHaptics.current
    Row(
        Modifier.fillMaxWidth().heightIn(min = MmSpacing.touch)
            .then(
                when {
                    checked != null && onCheckedChange != null ->
                        Modifier.toggleable(checked, role = Role.Switch) {
                            haptics.toggle()
                            onCheckedChange(it)
                        }
                    selected != null && onClick != null ->
                        Modifier.selectable(selected, role = Role.RadioButton, onClick = onClick)
                    onClick != null -> Modifier.clickable(role = Role.Button, onClick = onClick)
                    else -> Modifier
                },
            )
            .padding(vertical = MmSpacing.md),
        horizontalArrangement = Arrangement.spacedBy(MmSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(MmSpacing.xl))
        }
        Column(Modifier.weight(if (value == null) 1f else 2f)) {
            Text(title, style = MmType.current.bodyM, color = titleColor)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = MmType.current.bodyS, color = colors.textSecondary)
            }
        }
        if (value != null) {
            Text(
                value, style = MmType.current.bodyS, color = colors.textSecondary,
                modifier = Modifier.weight(1f), textAlign = TextAlign.End,
            )
        }
        when {
            checked != null -> Switch(
                checked = checked,
                onCheckedChange = null,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = colors.textOnBrand,
                    checkedTrackColor = colors.brand,
                    uncheckedThumbColor = colors.textSecondary,
                    uncheckedTrackColor = colors.surfaceHigh,
                    uncheckedBorderColor = colors.outlineStrong,
                ),
            )
            selected == true -> Icon(
                Icons.Filled.Check, contentDescription = null, tint = colors.brandText,
                modifier = Modifier.size(MmSpacing.xl),
            )
            selected == null && onClick != null -> Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = colors.textSecondary,
                modifier = Modifier.size(MmSpacing.xl),
            )
        }
    }
    MmHairline()
}
