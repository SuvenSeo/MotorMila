package lk.motormila.app.ui.sell

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import lk.motormila.app.R
import lk.motormila.app.ui.common.MmScreen
import lk.motormila.app.ui.common.MmTextField
import lk.motormila.app.ui.components.MmButton
import lk.motormila.app.ui.components.MmButtonStyle
import lk.motormila.app.ui.kit.MmCompactHero
import lk.motormila.app.ui.kit.MmHairline
import lk.motormila.app.ui.kit.MmSection
import lk.motormila.app.ui.theme.MmColors
import lk.motormila.app.ui.theme.MmShapes
import lk.motormila.app.ui.theme.MmSpacing
import lk.motormila.app.ui.theme.MmType

@Composable
fun SellScreen(
    onBack: () -> Unit,
    onLoginClick: () -> Unit,
    viewModel: SellViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val loggedIn by viewModel.loggedIn.collectAsStateWithLifecycle()
    val title = stringResource(R.string.sell_title)
    val form = state.form
    val created = state.created
    MmScreen(title = title, onBack = onBack, largeTitle = false) {
        Column(
            Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState())
                .padding(bottom = MmSpacing.section),
        ) {
            when {
                !loggedIn -> MmCompactHero(
                    title = stringResource(R.string.sell_signed_out_title),
                    body = stringResource(R.string.sell_login_required),
                    slot = {
                        MmButton(stringResource(R.string.sell_login_cta), onLoginClick, Modifier.fillMaxWidth())
                    },
                )
                created != null -> {
                    val vehicle = listOf(created.make, created.model).filter { it.isNotBlank() }.joinToString(" ")
                    MmCompactHero(
                        title = vehicle.ifBlank { title },
                        eyebrow = stringResource(R.string.sell_success_title),
                        body = stringResource(R.string.sell_success_body, vehicle),
                        slot = {
                            MmButton(stringResource(R.string.scr_back), onBack, style = MmButtonStyle.Secondary)
                        },
                    )
                }
                else -> {
                    val vehicle = listOf(form.year.trim(), form.make.trim(), form.model.trim())
                        .filter { it.isNotBlank() }.joinToString(" ")
                    MmCompactHero(
                        title = vehicle.ifBlank { title },
                        eyebrow = if (vehicle.isNotBlank()) title else null,
                        body = stringResource(R.string.sell_v3_start),
                    )
                    MmSection(title = stringResource(R.string.sell_v3_vehicle), topPadding = MmSpacing.sm) {
                        Column(verticalArrangement = Arrangement.spacedBy(MmSpacing.md)) {
                            MmTextField(
                                value = form.make,
                                onValueChange = { viewModel.updateForm(form.copy(make = it)) },
                                label = stringResource(R.string.sell_make),
                            )
                            MmTextField(
                                value = form.model,
                                onValueChange = { viewModel.updateForm(form.copy(model = it)) },
                                label = stringResource(R.string.sell_model),
                            )
                            MmTextField(
                                value = form.year,
                                onValueChange = { viewModel.updateForm(form.copy(year = it.filter { c -> c.isDigit() }.take(4))) },
                                label = stringResource(R.string.sell_year),
                                keyboardType = KeyboardType.Number,
                            )
                            MmTextField(
                                value = form.mileage,
                                onValueChange = { viewModel.updateForm(form.copy(mileage = it.filter { c -> c.isDigit() })) },
                                label = stringResource(R.string.sell_mileage_km),
                                keyboardType = KeyboardType.Number,
                            )
                            ChipPicker(
                                label = stringResource(R.string.sell_fuel),
                                options = listOf(
                                    "Petrol" to R.string.filter_fuel_petrol,
                                    "Diesel" to R.string.filter_fuel_diesel,
                                    "Hybrid" to R.string.filter_fuel_hybrid,
                                    "Electric" to R.string.filter_fuel_electric,
                                ),
                                selected = form.fuelType,
                                onSelect = { viewModel.updateForm(form.copy(fuelType = it)) },
                            )
                            ChipPicker(
                                label = stringResource(R.string.sell_transmission),
                                options = listOf(
                                    "Automatic" to R.string.filter_trans_automatic,
                                    "Manual" to R.string.filter_trans_manual,
                                    "CVT" to R.string.filter_trans_cvt,
                                ),
                                selected = form.transmission,
                                onSelect = { viewModel.updateForm(form.copy(transmission = it)) },
                            )
                            ChipPicker(
                                label = stringResource(R.string.sell_condition),
                                options = listOf(
                                    "Used" to R.string.filter_cond_used,
                                    "Reconditioned" to R.string.filter_cond_recon,
                                    "Brand New" to R.string.filter_cond_new,
                                ),
                                selected = form.condition,
                                onSelect = { viewModel.updateForm(form.copy(condition = it)) },
                            )
                        }
                    }
                    MmSection(title = stringResource(R.string.sell_v3_listing)) {
                        Column(verticalArrangement = Arrangement.spacedBy(MmSpacing.md)) {
                            MmTextField(
                                label = stringResource(R.string.sell_price_lkr),
                                value = form.priceLkr,
                                onValueChange = { viewModel.updateForm(form.copy(priceLkr = it.filter(Char::isDigit))) },
                                keyboardType = KeyboardType.Number,
                            )
                            MmTextField(
                                label = stringResource(R.string.sell_description),
                                value = form.description,
                                onValueChange = { viewModel.updateForm(form.copy(description = it)) },
                                singleLine = false,
                                minLines = 3,
                            )
                        }
                    }
                    MmSection(title = stringResource(R.string.sell_v3_contact)) {
                        Column(verticalArrangement = Arrangement.spacedBy(MmSpacing.md)) {
                            MmTextField(
                                value = form.district,
                                onValueChange = { viewModel.updateForm(form.copy(district = it)) },
                                label = stringResource(R.string.sell_district),
                            )
                            MmTextField(
                                value = form.city,
                                onValueChange = { viewModel.updateForm(form.copy(city = it)) },
                                label = stringResource(R.string.sell_city),
                            )
                            MmTextField(
                                value = form.contactName,
                                onValueChange = { viewModel.updateForm(form.copy(contactName = it)) },
                                label = stringResource(R.string.sell_contact_name),
                            )
                            MmTextField(
                                value = form.contactPhone,
                                onValueChange = { viewModel.updateForm(form.copy(contactPhone = it)) },
                                label = stringResource(R.string.sell_contact_phone),
                                keyboardType = KeyboardType.Phone,
                            )
                            MmHairline()
                            Text(
                                stringResource(R.string.sell_benefit_reviewed),
                                style = MmType.current.bodyS,
                                color = MmColors.current.textSecondary,
                            )
                            state.error?.let { error ->
                                Text(
                                    if (form.make.isBlank() || form.model.isBlank()) stringResource(R.string.sell_v3_vehicle_required) else error,
                                    style = MmType.current.bodyS,
                                    color = MmColors.current.danger,
                                )
                            }
                            if (state.needsLogin) {
                                Text(
                                    stringResource(R.string.sell_login_required),
                                    style = MmType.current.bodyS,
                                    color = MmColors.current.textSecondary,
                                )
                                MmButton(
                                    stringResource(R.string.sell_login_cta), onLoginClick,
                                    modifier = Modifier.fillMaxWidth(), style = MmButtonStyle.Secondary,
                                )
                            }
                            MmButton(
                                stringResource(R.string.sell_submit), viewModel::submit,
                                modifier = Modifier.fillMaxWidth(), loading = state.submitting,
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChipPicker(
    label: String,
    options: List<Pair<String, Int>>,
    selected: String,
    onSelect: (String) -> Unit,
) {
    val colors = MmColors.current
    Column(verticalArrangement = Arrangement.spacedBy(MmSpacing.xs)) {
        Text(label, style = MmType.current.label, color = colors.textSecondary)
        FlowRow(
            modifier = Modifier.selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(MmSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(MmSpacing.sm),
        ) {
            options.forEach { (value, labelId) ->
                val active = selected == value
                Box(
                    Modifier.clip(MmShapes.sm)
                        .background(if (active) colors.surfaceHigh else colors.surfaceRaised)
                        .border(Dp.Hairline, if (active) colors.brandText else colors.outlineStrong, MmShapes.sm)
                        .selectable(selected = active, role = Role.RadioButton) { onSelect(value) }
                        .heightIn(min = MmSpacing.touch)
                        .padding(horizontal = MmSpacing.md, vertical = MmSpacing.sm),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(stringResource(labelId), style = MmType.current.label, color = colors.textPrimary)
                }
            }
        }
    }
}
