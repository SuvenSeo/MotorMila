package lk.motormila.app.ui.valuation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.util.Calendar
import lk.motormila.app.R
import lk.motormila.app.core.geo.SriLankaDistricts
import lk.motormila.app.ui.common.MmPickerSheet
import lk.motormila.app.ui.common.MmProgressBar
import lk.motormila.app.ui.common.MmScreen
import lk.motormila.app.ui.common.MmSelectField
import lk.motormila.app.ui.common.MmStepper
import lk.motormila.app.ui.common.MmTextField
import lk.motormila.app.ui.components.MmButton
import lk.motormila.app.ui.components.MmButtonStyle
import lk.motormila.app.ui.components.MmPriceFormat
import lk.motormila.app.ui.kit.MmCompactHero
import lk.motormila.app.ui.kit.MmDotEyebrow
import lk.motormila.app.ui.kit.MmHairline
import lk.motormila.app.ui.kit.MmHeroArt
import lk.motormila.app.ui.kit.MmMethodBlock
import lk.motormila.app.ui.kit.MmPhotoEmptyPanel
import lk.motormila.app.ui.kit.MmResultPanel
import lk.motormila.app.ui.kit.MmResultRow
import lk.motormila.app.ui.kit.MmSection
import lk.motormila.app.ui.kit.MmSlice
import lk.motormila.app.ui.kit.MmStackedBar
import lk.motormila.app.ui.theme.MmColors
import lk.motormila.app.ui.theme.MmHaptics
import lk.motormila.app.ui.theme.MmShapes
import lk.motormila.app.ui.theme.MmSpacing
import lk.motormila.app.ui.theme.MmType
import lk.motormila.app.ui.valuation.ValuationQuiz.Question
import lk.motormila.app.ui.valuation.ValuationQuiz.Registration

@Composable
fun ValuationScreen(
    onOpenListing: (id: Int) -> Unit,
    onSeeSimilar: (make: String, model: String) -> Unit,
    viewModel: ValuationViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    MmScreen(title = stringResource(R.string.scr_val_title), largeTitle = false) {
        ValuationContent(state, viewModel::onEvent, onOpenListing, onSeeSimilar)
    }
}

@Composable
fun ValuationContent(
    state: ValuationUiState,
    onEvent: (ValuationUiEvent) -> Unit,
    onOpenListing: (Int) -> Unit,
    onSeeSimilar: (String, String) -> Unit,
) {
    val scroll = rememberScrollState()
    val stepKey = state.step * 10 + if (state.step == 2) state.questionIndex else 0
    LaunchedEffect(stepKey) { scroll.scrollTo(0) }
    Column(
        Modifier.fillMaxSize().verticalScroll(scroll).padding(bottom = MmSpacing.huge),
    ) {
        MmCompactHero(
            title = stringResource(R.string.val_v3_lead),
            accent = stringResource(R.string.val_v3_accent),
            eyebrow = stringResource(R.string.scr_val_eyebrow),
        )
        Column(
            Modifier.fillMaxWidth().padding(horizontal = MmSpacing.gutter),
            verticalArrangement = Arrangement.spacedBy(MmSpacing.sm),
        ) {
            MmDotEyebrow(
                stringResource(
                    when (state.step) {
                        0 -> R.string.scr_val_step_car
                        1 -> R.string.scr_val_step_details
                        2 -> R.string.scr_val_step_condition
                        else -> R.string.scr_val_step_result
                    },
                ),
            )
            MmProgressBar(state.progress)
        }
        key(stepKey) {
            when (state.step) {
                0 -> CarStep(state, onEvent)
                1 -> DetailsStep(state, onEvent)
                2 -> QuestionStep(state, state.questionIndex, onEvent)
                else -> ResultStep(state, onEvent, onOpenListing, onSeeSimilar)
            }
        }
    }
}

@Composable
private fun CarStep(state: ValuationUiState, onEvent: (ValuationUiEvent) -> Unit) {
    var picker by rememberSaveable { mutableStateOf<String?>(null) }
    val nowYear = remember { Calendar.getInstance().get(Calendar.YEAR) }
    MmSection(title = stringResource(R.string.scr_val_s0_title), topPadding = MmSpacing.sm) {
        Column(verticalArrangement = Arrangement.spacedBy(MmSpacing.lg)) {
            MmSelectField(
                label = stringResource(R.string.scr_make),
                value = state.make,
                placeholder = stringResource(R.string.scr_select_make),
                onClick = { picker = "make" },
            )
            MmSelectField(
                label = stringResource(R.string.scr_model),
                value = state.model,
                placeholder = if (state.make.isNotBlank() && state.modelsLoading) {
                    stringResource(R.string.scr_val_loading_models)
                } else {
                    stringResource(R.string.scr_select_model)
                },
                enabled = state.make.isNotBlank(),
                onClick = { picker = "model" },
            )
            MmStepper(
                label = stringResource(R.string.scr_val_year),
                value = state.year,
                onValueChange = { onEvent(ValuationUiEvent.YearChanged(it)) },
                range = 1990..(nowYear + 1),
            )
            MmButton(
                text = stringResource(R.string.scr_next),
                onClick = { onEvent(ValuationUiEvent.Next) },
                enabled = state.step0Valid,
                trailingIcon = Icons.AutoMirrored.Filled.ArrowForward,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
    when (picker) {
        "make" -> MmPickerSheet(
            title = stringResource(R.string.scr_make),
            options = state.makes,
            selected = state.make,
            loading = state.makesLoading,
            searchable = true,
            onSelect = { onEvent(ValuationUiEvent.MakeChanged(it)) },
            onDismiss = { picker = null },
        )
        "model" -> MmPickerSheet(
            title = stringResource(R.string.scr_model),
            options = state.models,
            selected = state.model,
            loading = state.modelsLoading,
            onSelect = { onEvent(ValuationUiEvent.ModelChanged(it)) },
            onDismiss = { picker = null },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetailsStep(state: ValuationUiState, onEvent: (ValuationUiEvent) -> Unit) {
    var districtPicker by rememberSaveable { mutableStateOf(false) }
    MmSection(title = stringResource(R.string.scr_val_s1_title), topPadding = MmSpacing.sm) {
        Column(verticalArrangement = Arrangement.spacedBy(MmSpacing.lg)) {
            Text(stringResource(R.string.scr_val_registration), style = MmType.current.label, color = MmColors.current.textSecondary)
            Column(verticalArrangement = Arrangement.spacedBy(MmSpacing.sm)) {
                listOf(
                    Registration.USED to R.string.scr_val_reg_used,
                    Registration.RECONDITIONED to R.string.scr_val_reg_recon,
                    Registration.BRAND_NEW to R.string.scr_val_reg_new,
                ).forEach { (reg, label) ->
                    ChoiceRow(
                        label = stringResource(label),
                        selected = state.registration == reg,
                        onClick = { onEvent(ValuationUiEvent.RegistrationChanged(reg)) },
                    )
                }
            }
            MmTextField(
                label = stringResource(R.string.scr_val_mileage),
                value = state.mileage,
                onValueChange = { onEvent(ValuationUiEvent.MileageChanged(it)) },
                placeholder = stringResource(R.string.scr_val_mileage_ph),
                numeric = true,
            )
            MmSelectField(
                label = stringResource(R.string.scr_district),
                value = state.district,
                placeholder = stringResource(R.string.scr_district),
                onClick = { districtPicker = true },
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(MmSpacing.sm), verticalArrangement = Arrangement.spacedBy(MmSpacing.sm)) {
                MmButton(
                    text = stringResource(R.string.scr_back_label),
                    onClick = { onEvent(ValuationUiEvent.Back) },
                    style = MmButtonStyle.Secondary,
                    leadingIcon = Icons.AutoMirrored.Filled.ArrowBack,
                )
                MmButton(
                    text = stringResource(R.string.scr_next),
                    onClick = { onEvent(ValuationUiEvent.Next) },
                    enabled = state.step1Valid,
                    trailingIcon = Icons.AutoMirrored.Filled.ArrowForward,
                )
            }
        }
    }
    if (districtPicker) {
        MmPickerSheet(
            title = stringResource(R.string.scr_district),
            options = SriLankaDistricts.names,
            selected = state.district,
            searchable = true,
            onSelect = { onEvent(ValuationUiEvent.DistrictChanged(it)) },
            onDismiss = { districtPicker = false },
        )
    }
}

@Composable
private fun ChoiceRow(label: String, selected: Boolean, onClick: () -> Unit) {
    val c = MmColors.current
    val haptics = MmHaptics.current
    val selectedText = stringResource(R.string.scr_selected)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = MmSpacing.touch)
            .clip(MmShapes.sm)
            .background(if (selected) c.brandContainer else c.surfaceRaised)
            .border(1.dp, if (selected) c.brand else c.outline, MmShapes.sm)
            .clickable(role = Role.RadioButton) { haptics.toggle(); onClick() }
            .semantics { if (selected) stateDescription = selectedText }
            .padding(horizontal = MmSpacing.lg, vertical = MmSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MmType.current.bodyL, color = c.textPrimary, modifier = Modifier.weight(1f))
        if (selected) Icon(Icons.Filled.Check, contentDescription = null, tint = c.brandText)
    }
}

@Composable
private fun questionTitle(q: Question): String = stringResource(
    when (q) {
        Question.ACCIDENTS -> R.string.scr_val_q_accidents
        Question.SERVICE -> R.string.scr_val_q_service
        Question.OWNERS -> R.string.scr_val_q_owners
        Question.FLOOD -> R.string.scr_val_q_flood
        Question.MODS -> R.string.scr_val_q_mods
    },
)

private fun answerLabel(q: Question, value: String): Int = when (q) {
    Question.ACCIDENTS -> when (value) {
        "none" -> R.string.scr_val_a_none
        "minor" -> R.string.scr_val_a_acc_minor
        else -> R.string.scr_val_a_acc_major
    }
    Question.SERVICE -> when (value) {
        "full" -> R.string.scr_val_a_svc_full
        "partial" -> R.string.scr_val_a_svc_partial
        else -> R.string.scr_val_a_none
    }
    Question.OWNERS -> when (value) {
        "1" -> R.string.scr_val_a_own_1
        "2" -> R.string.scr_val_a_own_2
        else -> R.string.scr_val_a_own_3
    }
    Question.FLOOD -> when (value) {
        "no" -> R.string.scr_val_a_no
        "unsure" -> R.string.scr_val_a_unsure
        else -> R.string.scr_val_a_yes
    }
    Question.MODS -> when (value) {
        "none" -> R.string.scr_val_a_stock
        "minor" -> R.string.scr_val_a_mods_minor
        else -> R.string.scr_val_a_mods_major
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuestionStep(state: ValuationUiState, index: Int, onEvent: (ValuationUiEvent) -> Unit) {
    val q = ValuationQuiz.questions[index.coerceIn(0, ValuationQuiz.questions.lastIndex)]
    MmSection(
        title = questionTitle(q),
        eyebrow = stringResource(R.string.scr_val_q_count, index + 1, ValuationQuiz.questions.size),
        topPadding = MmSpacing.sm,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(MmSpacing.md)) {
            ValuationQuiz.options.getValue(q).forEach { value ->
                ChoiceRow(
                    label = stringResource(answerLabel(q, value)),
                    selected = state.answers[q] == value,
                    onClick = { onEvent(ValuationUiEvent.Answer(q, value)) },
                )
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(MmSpacing.md), verticalArrangement = Arrangement.spacedBy(MmSpacing.sm)) {
                MmButton(
                    text = stringResource(R.string.scr_back_label),
                    onClick = { onEvent(ValuationUiEvent.Back) },
                    style = MmButtonStyle.Ghost,
                    leadingIcon = Icons.AutoMirrored.Filled.ArrowBack,
                )
                MmButton(
                    text = stringResource(R.string.scr_val_skip),
                    onClick = { onEvent(ValuationUiEvent.Skip) },
                    style = MmButtonStyle.Ghost,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ResultStep(
    state: ValuationUiState,
    onEvent: (ValuationUiEvent) -> Unit,
    onOpenListing: (Int) -> Unit,
    onSeeSimilar: (String, String) -> Unit,
) {
    val c = MmColors.current
    val result = state.result
    MmSection(
        title = "${state.year} ${state.make} ${state.model}",
        topPadding = MmSpacing.sm,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        when {
            state.loading -> Text(stringResource(R.string.scr_val_loading), style = MmType.current.bodyM, color = c.textSecondary)
            state.failed || result == null -> MmPhotoEmptyPanel(
                image = MmHeroArt.prices,
                message = stringResource(R.string.scr_val_no_data),
                actionLabel = stringResource(R.string.scr_retry),
                onAction = { onEvent(ValuationUiEvent.Retry) },
            )
            else -> {
                val confidence = stringResource(
                    when (result.confidence) {
                        "high" -> R.string.scr_val_conf_high
                        "medium" -> R.string.scr_val_conf_medium
                        else -> R.string.scr_val_conf_low
                    },
                )
                val band = ValuationQuiz.band(result.low, result.high, state.position)
                val position = stringResource(
                    when (state.position) {
                        ValuationQuiz.Position.UPPER -> R.string.scr_val_pos_upper
                        ValuationQuiz.Position.LOWER -> R.string.scr_val_pos_lower
                        ValuationQuiz.Position.MIDDLE -> R.string.scr_val_pos_middle
                    },
                )
                MmResultPanel(
                    value = stringResource(R.string.val_v3_range, MmPriceFormat.compact(result.low), MmPriceFormat.compact(result.high)),
                    label = stringResource(R.string.scr_val_range_label),
                    caption = stringResource(
                        R.string.val_v3_caption,
                        stringResource(R.string.scr_val_comps, result.comparableCount),
                        confidence,
                    ),
                    rows = listOf(
                        MmResultRow(stringResource(R.string.val_v3_median), MmPriceFormat.compact(result.median)),
                    ),
                    footnote = stringResource(R.string.scr_val_honesty),
                )
                Spacer(Modifier.height(MmSpacing.lg))
                MmDotEyebrow(stringResource(R.string.scr_val_step_condition))
                Spacer(Modifier.height(MmSpacing.sm))
                Text(position, style = MmType.current.titleS, color = c.textPrimary)
                if (result.high > result.low) {
                    Spacer(Modifier.height(MmSpacing.sm))
                    MmStackedBar(
                        listOf(
                            MmSlice("", band.from - result.low, c.surfaceHigh),
                            MmSlice(position, band.to - band.from, c.brand),
                            MmSlice("", result.high - band.to, c.surfaceHigh),
                        ),
                    )
                }
                Text(
                    stringResource(R.string.val_v3_approx_range, MmPriceFormat.compact(band.from), MmPriceFormat.compact(band.to)),
                    style = MmType.current.numeric,
                    color = c.textPrimary,
                    modifier = Modifier.padding(vertical = MmSpacing.xs),
                )
                Text(stringResource(R.string.scr_val_pos_note), style = MmType.current.bodyS, color = c.textSecondary)
                state.flags.forEach { flag ->
                    val high = flag.severity == ValuationQuiz.Severity.HIGH
                    val ink = if (high) c.onDealHigh else c.onCaution
                    Row(
                        Modifier.padding(top = MmSpacing.sm)
                            .fillMaxWidth()
                            .clip(MmShapes.sm)
                            .background(if (high) c.dealHighContainer else c.cautionContainer)
                            .padding(MmSpacing.md),
                        horizontalArrangement = Arrangement.spacedBy(MmSpacing.sm),
                    ) {
                        Icon(Icons.Filled.Warning, contentDescription = null, tint = ink, modifier = Modifier.size(MmSpacing.lg))
                        Text(
                            stringResource(
                                when (flag.question) {
                                    Question.FLOOD -> R.string.scr_val_flag_flood
                                    Question.ACCIDENTS -> R.string.scr_val_flag_accidents
                                    Question.SERVICE -> R.string.scr_val_flag_service
                                    Question.MODS -> R.string.scr_val_flag_mods
                                    Question.OWNERS -> R.string.scr_val_flag_owners
                                },
                            ),
                            style = MmType.current.bodyM,
                            color = ink,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
    if (!state.loading && !state.failed && result != null) {
        if (result.comparables.isNotEmpty()) {
            MmSection(
                title = stringResource(R.string.scr_val_comparables),
                eyebrow = stringResource(R.string.val_v3_evidence),
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(bottom = MmSpacing.sm),
                    horizontalArrangement = Arrangement.spacedBy(MmSpacing.md),
                ) {
                    Text(stringResource(R.string.val_v3_ad), style = MmType.current.labelS, color = c.textSecondary, modifier = Modifier.weight(1.5f))
                    Text(
                        stringResource(R.string.val_v3_asking),
                        style = MmType.current.labelS,
                        color = c.textSecondary,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(1f),
                    )
                }
                MmHairline()
                result.comparables.forEach { comp ->
                    Row(
                        Modifier.fillMaxWidth()
                            .heightIn(min = MmSpacing.touch)
                            .clickable(role = Role.Button) { onOpenListing(comp.id) }
                            .padding(vertical = MmSpacing.md),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(MmSpacing.md),
                    ) {
                        Column(Modifier.weight(1.5f)) {
                            Text(comp.title, style = MmType.current.bodyM, color = c.textPrimary)
                            comp.district?.let { Text(it, style = MmType.current.bodyS, color = c.textSecondary) }
                        }
                        Text(
                            MmPriceFormat.full(comp.priceLkr),
                            style = MmType.current.numeric,
                            color = c.textPrimary,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    MmHairline()
                }
            }
        }
        MmMethodBlock(
            title = stringResource(R.string.val_v3_method),
            steps = listOf(
                stringResource(R.string.val_v3_method_match),
                stringResource(R.string.val_v3_method_range),
                stringResource(R.string.val_v3_method_condition),
            ),
            modifier = Modifier.padding(horizontal = MmSpacing.gutter).padding(top = MmSpacing.section),
        )
    }
    FlowRow(
        Modifier.fillMaxWidth().padding(horizontal = MmSpacing.gutter).padding(top = MmSpacing.lg),
        horizontalArrangement = Arrangement.spacedBy(MmSpacing.sm),
        verticalArrangement = Arrangement.spacedBy(MmSpacing.sm),
    ) {
        MmButton(
            text = stringResource(R.string.scr_val_see_similar),
            onClick = { onSeeSimilar(state.make, state.model) },
            trailingIcon = Icons.AutoMirrored.Filled.ArrowForward,
        )
        MmButton(
            text = stringResource(R.string.scr_val_restart),
            onClick = { onEvent(ValuationUiEvent.Restart) },
            style = MmButtonStyle.Secondary,
            leadingIcon = Icons.Filled.Refresh,
        )
    }
}
