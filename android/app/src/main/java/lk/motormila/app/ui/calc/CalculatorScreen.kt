package lk.motormila.app.ui.calc

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import lk.motormila.app.R
import lk.motormila.app.ui.common.MmScreen
import lk.motormila.app.ui.common.MmTextField
import lk.motormila.app.ui.components.MmButton
import lk.motormila.app.ui.components.MmPriceFormat
import lk.motormila.app.ui.components.OfflineBanner
import lk.motormila.app.ui.kit.MmCompactHero
import lk.motormila.app.ui.kit.MmHeroArt
import lk.motormila.app.ui.kit.MmPhotoEmptyPanel
import lk.motormila.app.ui.kit.MmReportTabs
import lk.motormila.app.ui.kit.MmResultPanel
import lk.motormila.app.ui.kit.MmResultRow
import lk.motormila.app.ui.kit.MmSection
import lk.motormila.app.ui.kit.MmSlice
import lk.motormila.app.ui.kit.MmToolLayout
import lk.motormila.app.ui.theme.MmColors
import lk.motormila.app.ui.theme.MmShapes
import lk.motormila.app.ui.theme.MmSpacing
import lk.motormila.app.ui.theme.MmType

@Composable
fun CalculatorScreen(
    onBack: () -> Unit,
    onUpgrade: () -> Unit,
    viewModel: CalculatorViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snacks = remember { SnackbarHostState() }
    val tabs = calculatorTabsFor(state.unlocked)
    val tab = state.tab.takeIf { it in tabs } ?: CalculatorTab.LANDED
    val onEvent = viewModel::onEvent

    LaunchedEffect(state.error) {
        state.error?.let {
            snacks.showSnackbar(it)
            onEvent(CalculatorUiEvent.DismissError)
        }
    }

    MmScreen(title = stringResource(R.string.calc_title), onBack = onBack, snackbarHostState = snacks, largeTitle = false) {
        val label = stringResource(
            when (tab) {
                CalculatorTab.LEASE -> R.string.calc_lease_monthly
                CalculatorTab.TCO -> R.string.calc_tco_monthly
                CalculatorTab.OWNERSHIP -> R.string.calc_ownership_total
                else -> R.string.calc_est_landed
            },
        )
        val value = when (tab) {
            CalculatorTab.LEASE -> MmPriceFormat.full(state.lease?.monthlyLkr)
            CalculatorTab.TCO -> MmPriceFormat.full(state.tco?.monthlyLkr)
            CalculatorTab.OWNERSHIP -> MmPriceFormat.full(state.ownership?.firstYearTotalLkr)
            else -> MmPriceFormat.compact(state.landed?.totalLkr)
        }
        val action = when (tab) {
            CalculatorTab.LEASE -> CalculatorUiEvent.CalculateLease
            CalculatorTab.TCO -> CalculatorUiEvent.CalculateTco
            CalculatorTab.OWNERSHIP -> CalculatorUiEvent.CalculateOwnership
            else -> CalculatorUiEvent.CalculateLanded
        }
        val calculating = when (tab) {
            CalculatorTab.LANDED -> state.calculatingLanded
            CalculatorTab.TCO -> state.calculatingTco
            CalculatorTab.OWNERSHIP -> state.calculatingOwnership
            else -> false
        }
        val hasResult = when (tab) {
            CalculatorTab.LEASE -> state.lease != null
            CalculatorTab.TCO -> state.tco != null
            CalculatorTab.OWNERSHIP -> state.ownership != null
            else -> state.landed != null
        }
        key(tab) {
            MmToolLayout(
                summaryLabel = label,
                summaryValue = value,
                inputs = {
                    MmCompactHero(
                        title = stringResource(R.string.calc_v3_lead),
                        accent = stringResource(R.string.calc_v3_accent),
                        eyebrow = stringResource(R.string.calc_title),
                        body = stringResource(R.string.calc_description),
                    )
                    OfflineBanner(visible = state.offline)
                    if (tabs.size > 1) {
                        MmReportTabs(
                            tabs = tabs.map { stringResource(tabLabel(it)) },
                            selectedIndex = tabs.indexOf(tab),
                            onSelect = { onEvent(CalculatorUiEvent.TabSelected(tabs[it])) },
                        )
                    }
                    CalculatorInputsSection(tab, state, onEvent, calculating, action)
                },
                result = {
                    MmSection(
                        title = label,
                        eyebrow = stringResource(R.string.calc_v3_result),
                        modifier = Modifier.padding(bottom = MmSpacing.lg),
                    ) {
                        when {
                            hasResult -> CalculatorResult(tab, state, label, value)
                            calculating -> Text(
                                stringResource(R.string.calc_calculating),
                                color = MmColors.current.textSecondary,
                                style = MmType.current.bodyM,
                            )
                            else -> MmPhotoEmptyPanel(
                                image = MmHeroArt.tools,
                                message = stringResource(R.string.calc_empty_result),
                                actionLabel = stringResource(R.string.calc_v3_calculate),
                                onAction = { onEvent(action) },
                            )
                        }
                    }
                },
            )
        }
    }
}

internal fun calculatorTabsFor(unlocked: Boolean): List<CalculatorTab> =
    if (unlocked) listOf(CalculatorTab.LANDED, CalculatorTab.LEASE, CalculatorTab.TCO, CalculatorTab.OWNERSHIP)
    else listOf(CalculatorTab.LANDED)

@StringRes
private fun tabLabel(tab: CalculatorTab): Int = when (tab) {
    CalculatorTab.LANDED -> R.string.calc_tab_landed
    CalculatorTab.LEASE -> R.string.calc_tab_lease
    CalculatorTab.TCO -> R.string.calc_tab_tco
    CalculatorTab.OWNERSHIP -> R.string.calc_tab_ownership
    CalculatorTab.PERMITS -> R.string.calc_tab_permits
    CalculatorTab.DEPRECIATION -> R.string.calc_tab_depreciation
}

@Composable
private fun CalculatorInputsSection(
    tab: CalculatorTab,
    state: CalculatorUiState,
    onEvent: (CalculatorUiEvent) -> Unit,
    calculating: Boolean,
    action: CalculatorUiEvent,
) {
    val (title, hint, submit) = when (tab) {
        CalculatorTab.LEASE -> Triple(R.string.calc_lease_title, R.string.calc_lease_hint, R.string.calc_calculate_lease)
        CalculatorTab.TCO -> Triple(R.string.calc_tco_assumptions, R.string.calc_tco_assumptions_hint, R.string.calc_calculate_tco)
        CalculatorTab.OWNERSHIP -> Triple(R.string.calc_ownership_title, R.string.calc_ownership_hint, R.string.calc_calculate_ownership)
        else -> Triple(R.string.calc_import_config, R.string.calc_import_config_hint, R.string.calc_calculate_landed)
    }
    MmSection(
        title = stringResource(title),
        eyebrow = stringResource(R.string.calc_v3_inputs),
        description = stringResource(hint),
        topPadding = MmSpacing.lg,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(MmSpacing.md)) {
            when (tab) {
                CalculatorTab.LEASE -> {
                    val form = state.leaseForm
                    CalcField(R.string.calc_purchase_price, form.priceLkr, money = true) {
                        onEvent(CalculatorUiEvent.LeaseFormChanged(form.copy(priceLkr = it)))
                    }
                    CalcField(R.string.calc_lease_down_pct, form.downPct, decimal = true) {
                        onEvent(CalculatorUiEvent.LeaseFormChanged(form.copy(downPct = it)))
                    }
                    CalcField(R.string.calc_lease_rate_pct, form.ratePct, decimal = true) {
                        onEvent(CalculatorUiEvent.LeaseFormChanged(form.copy(ratePct = it)))
                    }
                    CalcField(R.string.calc_years, form.years) {
                        onEvent(CalculatorUiEvent.LeaseFormChanged(form.copy(years = it)))
                    }
                }
                CalculatorTab.TCO -> {
                    val form = state.tcoForm
                    CalcField(R.string.calc_purchase_price, form.priceLkr, money = true) {
                        onEvent(CalculatorUiEvent.TcoFormChanged(form.copy(priceLkr = it)))
                    }
                    CalcField(R.string.calc_monthly_km, form.monthlyKm) {
                        onEvent(CalculatorUiEvent.TcoFormChanged(form.copy(monthlyKm = it)))
                    }
                    CalcField(R.string.calc_km_per_litre, form.kmPerLitre, decimal = true) {
                        onEvent(CalculatorUiEvent.TcoFormChanged(form.copy(kmPerLitre = it)))
                    }
                    CalcField(R.string.calc_years, form.years) {
                        onEvent(CalculatorUiEvent.TcoFormChanged(form.copy(years = it)))
                    }
                }
                CalculatorTab.OWNERSHIP -> {
                    val form = state.ownershipForm
                    CalcField(R.string.calc_engine_cc, form.engineCc) {
                        onEvent(CalculatorUiEvent.OwnershipFormChanged(form.copy(engineCc = it)))
                    }
                    FuelChoices(form.fuelType) {
                        onEvent(CalculatorUiEvent.OwnershipFormChanged(form.copy(fuelType = it)))
                    }
                    CalcField(R.string.calc_ownership_consideration, form.considerationLkr) {
                        onEvent(CalculatorUiEvent.OwnershipFormChanged(form.copy(considerationLkr = it)))
                    }
                    CalcChoice(
                        stringResource(R.string.calc_ownership_include_transfer),
                        form.includeTransfer,
                        role = Role.Checkbox,
                    ) { onEvent(CalculatorUiEvent.OwnershipFormChanged(form.copy(includeTransfer = !form.includeTransfer))) }
                }
                else -> {
                    val form = state.landedForm
                    CalcField(R.string.calc_cif_lkr, form.cifLkr, money = true) {
                        onEvent(CalculatorUiEvent.LandedFormChanged(form.copy(cifLkr = it)))
                    }
                    CalcField(R.string.calc_engine_cc, form.engineCc) {
                        onEvent(CalculatorUiEvent.LandedFormChanged(form.copy(engineCc = it)))
                    }
                    if (CalculatorInputs.showHybridCliff(form)) {
                        Text(
                            stringResource(R.string.calc_hybrid_cliff),
                            style = MmType.current.bodyS,
                            color = MmColors.current.onCaution,
                            modifier = Modifier
                                .clip(MmShapes.sm)
                                .background(MmColors.current.cautionContainer)
                                .padding(MmSpacing.md),
                        )
                    }
                    FuelChoices(form.fuelType) {
                        onEvent(CalculatorUiEvent.LandedFormChanged(form.copy(fuelType = it)))
                    }
                    CalcField(R.string.calc_year_optional, form.year) {
                        onEvent(CalculatorUiEvent.LandedFormChanged(form.copy(year = it)))
                    }
                    Text(
                        stringResource(R.string.calc_fx_hint),
                        style = MmType.current.bodyS,
                        color = MmColors.current.textSecondary,
                    )
                }
            }
            state.validation?.let {
                Text(
                    stringResource(validationLabel(it)),
                    style = MmType.current.bodyS,
                    color = MmColors.current.onDealHigh,
                    modifier = Modifier
                        .clip(MmShapes.sm)
                        .background(MmColors.current.dealHighContainer)
                        .padding(MmSpacing.md),
                )
            }
            MmButton(
                text = stringResource(if (calculating) R.string.calc_calculating else submit),
                onClick = { onEvent(action) },
                modifier = Modifier.fillMaxWidth(),
                enabled = !calculating,
                loading = calculating,
            )
        }
    }
}

@Composable
private fun CalculatorResult(tab: CalculatorTab, state: CalculatorUiState, label: String, value: String) {
    val c = MmColors.current
    when (tab) {
        CalculatorTab.LEASE -> {
            val result = state.lease ?: return
            MmResultPanel(
                value = value,
                label = label,
                caption = stringResource(R.string.calc_lease_hint),
                rows = listOf(
                    amountRow(R.string.calc_lease_principal, result.principalLkr),
                    amountRow(R.string.calc_lease_interest, result.totalInterestLkr),
                    amountRow(R.string.calc_lease_total_paid, result.totalPaidLkr, emphasis = true),
                ),
                footnote = if (result.ltvBreached) stringResource(R.string.calc_lease_ltv_warn) else null,
            )
        }
        CalculatorTab.TCO -> {
            val result = state.tco ?: return
            val monthlyShare = if (result.totalLkr > 0.0) result.monthlyLkr / result.totalLkr else 0.0
            val purchase = result.purchaseLkr * monthlyShare
            val fuel = result.fuelLkr * monthlyShare
            val overhead = result.serviceLkr * monthlyShare
            val insurance = result.insuranceLkr * monthlyShare
            val remaining = result.monthlyLkr - purchase - fuel - overhead - insurance
            MmResultPanel(
                value = value,
                label = label,
                caption = stringResource(R.string.calc_tco_breakdown_hint),
                slices = listOf(
                    MmSlice(stringResource(R.string.calc_tco_purchase), purchase, c.brand),
                    MmSlice(stringResource(R.string.calc_v3_monthly_fuel), fuel, c.textSecondary),
                    MmSlice(stringResource(R.string.calc_tco_service), overhead, c.outlineStrong),
                ).filter { it.value > 0.0 }.takeIf { insurance == 0.0 && remaining <= 0.5 }.orEmpty(),
                rows = buildList {
                    add(amountRow(R.string.calc_tco_purchase, purchase))
                    add(amountRow(R.string.calc_v3_monthly_fuel, fuel))
                    add(amountRow(R.string.calc_tco_service, overhead, hint = stringResource(R.string.calc_v3_overhead_hint)))
                    if (insurance > 0.0) add(amountRow(R.string.calc_ownership_insurance, insurance))
                    if (remaining > 0.5) add(amountRow(R.string.calc_v3_other_costs, remaining))
                    add(amountRow(R.string.calc_tco_total, result.totalLkr, emphasis = true))
                },
            )
        }
        CalculatorTab.OWNERSHIP -> {
            val result = state.ownership ?: return
            MmResultPanel(
                value = value,
                label = label,
                caption = stringResource(R.string.calc_ownership_hint),
                rows = listOf(
                    amountRow(R.string.calc_ownership_revenue, result.revenueLicenceLkr),
                    amountRow(R.string.calc_ownership_insurance, result.insuranceLkr),
                    amountRow(R.string.calc_ownership_transfer, result.transferFeesLkr),
                    amountRow(R.string.calc_ownership_emission, result.emissionTestLkr),
                ),
                footnote = result.notes.takeIf { it.isNotBlank() },
            )
        }
        else -> {
            val result = state.landed ?: return
            val tax = result.totalLkr - result.cifLkr
            MmResultPanel(
                value = value,
                label = label,
                caption = stringResource(R.string.calc_breakdown_hint),
                slices = if (tax > 0.0) listOf(
                    MmSlice(stringResource(R.string.calc_base_cif), result.cifLkr, c.brand),
                    MmSlice(stringResource(R.string.calc_total_taxes), tax, c.textSecondary),
                ) else emptyList(),
                rows = buildList {
                    add(amountRow(R.string.calc_base_cif, result.cifLkr))
                    result.breakdown.filter { it.amountLkr > 0.0 }.forEach { line ->
                        val name = when (line.label.lowercase()) {
                            "cid" -> stringResource(R.string.calc_line_cid)
                            "surcharge" -> stringResource(R.string.calc_line_surcharge)
                            "excise" -> stringResource(R.string.calc_line_excise)
                            "sscl (pal)", "sscl" -> stringResource(R.string.calc_line_sscl)
                            "vat" -> stringResource(R.string.calc_line_vat)
                            "luxury tax" -> stringResource(R.string.calc_line_luxury)
                            else -> line.label
                        }
                        add(MmResultRow(name, MmPriceFormat.full(line.amountLkr)))
                    }
                    add(amountRow(R.string.calc_total_taxes, tax, emphasis = true))
                },
                footnote = stringResource(R.string.calc_indicative),
            )
        }
    }
}

@Composable
private fun amountRow(@StringRes label: Int, amount: Double, emphasis: Boolean = false, hint: String? = null): MmResultRow =
    MmResultRow(stringResource(label), MmPriceFormat.full(amount, fallback = stringResource(R.string.calc_v3_zero)), emphasis, hint)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FuelChoices(selected: CalculatorFuelType, onSelect: (CalculatorFuelType) -> Unit) {
    Text(stringResource(R.string.calc_fuel_category), style = MmType.current.label, color = MmColors.current.textSecondary)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(MmSpacing.sm),
        verticalArrangement = Arrangement.spacedBy(MmSpacing.sm),
    ) {
        CalculatorFuelType.entries.forEach { fuel ->
            val label = stringResource(
                when (fuel) {
                    CalculatorFuelType.PETROL -> R.string.calc_fuel_petrol
                    CalculatorFuelType.DIESEL -> R.string.calc_fuel_diesel
                    CalculatorFuelType.HYBRID -> R.string.calc_fuel_hybrid
                    CalculatorFuelType.ELECTRIC -> R.string.calc_fuel_electric
                },
            )
            CalcChoice(label, selected == fuel) { onSelect(fuel) }
        }
    }
}

@Composable
private fun CalcChoice(label: String, selected: Boolean, role: Role = Role.RadioButton, onClick: () -> Unit) {
    val c = MmColors.current
    Text(
        label,
        style = MmType.current.label,
        color = if (selected) c.textOnBrand else c.textPrimary,
        modifier = Modifier
            .heightIn(min = MmSpacing.touch)
            .clip(MmShapes.sm)
            .background(if (selected) c.brand else c.surfaceRaised)
            .border(1.dp, if (selected) c.brand else c.outline, MmShapes.sm)
            .selectable(selected = selected, role = role, onClick = onClick)
            .padding(horizontal = MmSpacing.md, vertical = MmSpacing.md),
    )
}

@Composable
private fun CalcField(
    @StringRes label: Int,
    value: String,
    money: Boolean = false,
    decimal: Boolean = false,
    onChange: (String) -> Unit,
) {
    MmTextField(
        label = stringResource(label),
        value = value,
        onValueChange = onChange,
        numeric = true,
        keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number,
        supporting = if (money) CalculatorInputs.parsePositiveAmount(value)?.let { MmPriceFormat.compact(it) } else null,
    )
}

@StringRes
private fun validationLabel(reason: CalculatorValidation): Int = when (reason) {
    CalculatorValidation.CIF_REQUIRED -> R.string.calc_error_cif
    CalculatorValidation.ENGINE_CC_REQUIRED -> R.string.calc_error_engine_cc
    CalculatorValidation.YEAR_INVALID -> R.string.calc_error_year
    CalculatorValidation.PRICE_REQUIRED -> R.string.calc_error_price
    CalculatorValidation.MONTHLY_KM_REQUIRED -> R.string.calc_error_monthly_km
    CalculatorValidation.KM_PER_LITRE_REQUIRED -> R.string.calc_error_kmpl
    CalculatorValidation.YEARS_INVALID -> R.string.calc_error_years
    CalculatorValidation.DOWN_PCT_INVALID -> R.string.calc_error_down_pct
    CalculatorValidation.RATE_PCT_INVALID -> R.string.calc_error_rate_pct
    CalculatorValidation.CONSIDERATION_REQUIRED -> R.string.calc_error_consideration
}
