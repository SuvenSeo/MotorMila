package lk.motormila.app.ui.transfer

import android.content.Intent
import androidx.annotation.StringRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlinx.coroutines.launch
import lk.motormila.app.R
import lk.motormila.app.core.format.LkrFormat
import lk.motormila.app.ui.common.MmScreen
import lk.motormila.app.ui.common.MmTextField
import lk.motormila.app.ui.components.MmButton
import lk.motormila.app.ui.components.MmButtonStyle
import lk.motormila.app.ui.components.MmChip
import lk.motormila.app.ui.kit.MmCompactHero
import lk.motormila.app.ui.kit.MmDocumentToc
import lk.motormila.app.ui.kit.MmFaq
import lk.motormila.app.ui.kit.MmFaqList
import lk.motormila.app.ui.kit.MmMethodBlock
import lk.motormila.app.ui.kit.MmResultPanel
import lk.motormila.app.ui.kit.MmResultRow
import lk.motormila.app.ui.kit.MmSection
import lk.motormila.app.ui.kit.MmTocEntry
import lk.motormila.app.ui.theme.MmColors
import lk.motormila.app.ui.theme.MmMotion
import lk.motormila.app.ui.theme.MmShapes
import lk.motormila.app.ui.theme.MmSpacing
import lk.motormila.app.ui.theme.MmType

/** One checklist line, keyed by a locale-independent id so the saved ticks survive a language change. */
private data class ChecklistItem(val id: String, @StringRes val text: Int)

private data class ChecklistPhase(
    @StringRes val title: Int,
    val items: List<ChecklistItem>,
    val titleDays: Int? = null,
)

private val CHECKLIST = listOf(
    ChecklistPhase(
        R.string.transfer_phase_before,
        listOf(
            ChecklistItem("cr-name", R.string.transfer_item_cr_name),
            ChecklistItem("dmt-record", R.string.transfer_item_dmt_record),
            ChecklistItem("numbers", R.string.transfer_item_numbers),
            ChecklistItem("finance-release", R.string.transfer_item_finance_release),
            ChecklistItem("customs", R.string.transfer_item_customs),
            ChecklistItem("licence", R.string.transfer_item_licence),
            ChecklistItem("inspection", R.string.transfer_item_inspection),
        ),
    ),
    ChecklistPhase(
        R.string.transfer_phase_day,
        listOf(
            ChecklistItem("mta6", R.string.transfer_item_mta6),
            ChecklistItem("nic-copies", R.string.transfer_item_nic_copies),
            ChecklistItem("agreement", R.string.transfer_item_agreement),
            ChecklistItem("payment", R.string.transfer_item_payment),
            ChecklistItem("handover", R.string.transfer_item_handover),
            ChecklistItem("no-open", R.string.transfer_item_no_open),
        ),
    ),
    ChecklistPhase(
        R.string.transfer_phase_after,
        listOf(
            ChecklistItem("submit", R.string.transfer_item_submit),
            ChecklistItem("insurance", R.string.transfer_item_insurance),
            ChecklistItem("seller-copy", R.string.transfer_item_seller_copy),
        ),
        titleDays = TRANSFER_DEADLINE_DAYS,
    ),
)

private val CHECKLIST_TOTAL = CHECKLIST.sumOf { it.items.size }

private val AGREEMENT_FIELDS = listOf(
    R.string.transfer_f_seller_name,
    R.string.transfer_f_seller_nic,
    R.string.transfer_f_seller_address,
    R.string.transfer_f_buyer_name,
    R.string.transfer_f_buyer_nic,
    R.string.transfer_f_buyer_address,
    R.string.transfer_f_reg_no,
    R.string.transfer_f_make_model,
    R.string.transfer_f_year,
    R.string.transfer_f_mileage,
    R.string.transfer_f_chassis,
    R.string.transfer_f_engine,
    R.string.transfer_f_price,
    R.string.transfer_f_paid,
    R.string.transfer_sale_date,
    R.string.transfer_f_place,
)

private val AgreementSaver = listSaver<SaleAgreementFields, String>(
    save = { f ->
        listOf(
            f.sellerName, f.sellerNic, f.sellerAddress,
            f.buyerName, f.buyerNic, f.buyerAddress,
            f.regNo, f.makeModel, f.yearOfManufacture,
            f.chassisNo, f.engineNo, f.mileageKm,
            f.priceLkr, f.amountPaidLkr, f.saleDate, f.place,
        )
    },
    restore = { v ->
        SaleAgreementFields(
            sellerName = v[0], sellerNic = v[1], sellerAddress = v[2],
            buyerName = v[3], buyerNic = v[4], buyerAddress = v[5],
            regNo = v[6], makeModel = v[7], yearOfManufacture = v[8],
            chassisNo = v[9], engineNo = v[10], mileageKm = v[11],
            priceLkr = v[12], amountPaidLkr = v[13], saleDate = v[14], place = v[15],
        )
    },
)

/**
 * /safe-transfer — the Safe-Transfer Kit: 14-day deadline, the pre-handover
 * checklist, the transfer cost estimate and a sale agreement built from the
 * fields on screen. Web parity: `src/pages/SafeTransfer.tsx` +
 * `src/lib/transferKit.ts`.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SafeTransferScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val snacks = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    val reduced = MmMotion.reduced

    var saleDateText by rememberSaveable {
        mutableStateOf(LocalDate.now(ZoneOffset.UTC).toString())
    }
    var vehicleClass by rememberSaveable { mutableStateOf(TransferVehicleClass.MOTOR_CAR) }
    var priceText by rememberSaveable { mutableStateOf("6000000") }
    var stampText by rememberSaveable { mutableStateOf("0") }
    var extrasText by rememberSaveable { mutableStateOf("0") }
    var fields by rememberSaveable(stateSaver = AgreementSaver) { mutableStateOf(SaleAgreementFields()) }
    var checked by rememberSaveable(
        stateSaver = listSaver<Set<String>, String>(save = { it.toList() }, restore = { it.toSet() }),
    ) { mutableStateOf(emptySet<String>()) }

    val deadline = transferDeadline(saleDateText.trim())
    val dateInvalid = deadline.deadline == null
    val daysLeft = daysUntil(deadline.deadline)
    val cost = estimateTransferCost(
        TransferCostInput(
            vehicleClass = vehicleClass,
            salePriceLkr = priceText.filter(Char::isDigit).toDoubleOrNull() ?: 0.0,
            stampDutyPct = stampText.toDoubleOrNull() ?: 0.0,
            extrasLkr = extrasText.filter(Char::isDigit).toDoubleOrNull() ?: 0.0,
        ),
    )

    val templates = AgreementTemplates(
        intro = stringResource(R.string.transfer_p_intro),
        seller = stringResource(R.string.transfer_p_seller),
        buyer = stringResource(R.string.transfer_p_buyer),
        vehicle = stringResource(R.string.transfer_p_vehicle),
        price = stringResource(R.string.transfer_p_price),
        title = stringResource(R.string.transfer_p_title),
        documents = stringResource(R.string.transfer_p_documents),
        transfer = stringResource(R.string.transfer_p_transfer),
        liability = stringResource(R.string.transfer_p_liability),
        condition = stringResource(R.string.transfer_p_condition),
        onOrBefore = stringResource(R.string.transfer_p_on_or_before),
    )
    val effectiveDate = fields.saleDate.ifBlank { saleDateText }
    val paragraphs = remember(fields, effectiveDate, templates) {
        buildAgreementParagraphs(fields.copy(saleDate = effectiveDate), templates)
    }
    val agreementText = paragraphs.joinToString("\n\n")

    val done = CHECKLIST.sumOf { phase -> phase.items.count { checked.contains(it.id) } }
    val strictLabel = "1 Dec 2026"
    val deadlineValue = deadline.deadline?.let(::formatDeadlineDate)
        ?: stringResource(R.string.afford_no_answer)
    val deadlineCaption = when {
        daysLeft == null -> null
        daysLeft < 0 -> stringResource(R.string.transfer_overdue, abs(daysLeft))
        daysLeft == 0L -> stringResource(R.string.transfer_due_today)
        else -> stringResource(R.string.transfer_days_left, daysLeft)
    }

    val gap = MmSpacing.section
    MmScreen(
        title = stringResource(R.string.transfer_title),
        onBack = onBack,
        largeTitle = false,
        snackbarHostState = snacks,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = listState,
            contentPadding = PaddingValues(bottom = MmSpacing.section),
            verticalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            item(key = "hero") {
                MmCompactHero(
                    title = stringResource(R.string.transfer_lead),
                    accent = stringResource(R.string.transfer_accent),
                    eyebrow = stringResource(R.string.transfer_title),
                    body = stringResource(R.string.transfer_body),
                )
            }
            item(key = "toc") {
                val headings = listOf(
                    R.string.transfer_deadline,
                    R.string.transfer_checklist,
                    R.string.transfer_cost,
                    R.string.transfer_agreement,
                    R.string.transfer_faq,
                )
                val indices = listOf(3, 4, 5, 6, 8)
                val titles = headings.map { stringResource(it) }
                MmDocumentToc(
                    entries = titles.mapIndexed { i, title ->
                        MmTocEntry(title) {
                            scope.launch {
                                if (reduced) listState.scrollToItem(indices[i])
                                else listState.animateScrollToItem(indices[i])
                            }
                        }
                    },
                    title = stringResource(R.string.transfer_toc),
                    modifier = Modifier.padding(horizontal = MmSpacing.gutter),
                )
            }
            item(key = "notice") {
                TransferNotice(
                    text = stringResource(R.string.transfer_notice),
                    modifier = Modifier.padding(horizontal = MmSpacing.gutter).padding(top = gap),
                )
            }
            item(key = "deadline") {
                MmSection(
                    title = stringResource(R.string.transfer_deadline),
                    topPadding = gap,
                ) {
                    MmResultPanel(
                        value = deadlineValue,
                        label = stringResource(R.string.transfer_submit_by),
                        caption = deadlineCaption,
                        rows = listOf(
                            MmResultRow(
                                label = stringResource(R.string.transfer_fee),
                                value = LkrFormat.full(cost.transferFeeLkr.toDouble()),
                            ),
                        ),
                        footnote = stringResource(
                            if (deadline.strict) R.string.transfer_strict_yes else R.string.transfer_strict_no,
                            strictLabel,
                        ),
                    )
                    Spacer(Modifier.height(MmSpacing.md))
                    MmTextField(
                        label = stringResource(R.string.transfer_sale_date),
                        value = saleDateText,
                        onValueChange = { saleDateText = it.filter { ch -> ch.isDigit() || ch == '-' }.take(10) },
                        placeholder = stringResource(R.string.transfer_date_hint),
                        supporting = if (dateInvalid) stringResource(R.string.transfer_date_invalid) else null,
                    )
                }
            }
            item(key = "checklist") {
                MmSection(
                    title = stringResource(R.string.transfer_checklist),
                    eyebrow = stringResource(R.string.transfer_progress_title),
                    topPadding = gap,
                ) {
                    ChecklistProgress(done = done, total = CHECKLIST_TOTAL)
                    Spacer(Modifier.height(MmSpacing.lg))
                    CHECKLIST.forEachIndexed { index, phase ->
                        if (index > 0) Spacer(Modifier.height(MmSpacing.lg))
                        Column {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = (index + 1).toString().padStart(2, '0'),
                                    style = MmType.current.numeric,
                                    color = MmColors.current.brandText,
                                    modifier = Modifier.width(28.dp),
                                )
                                val phaseTitle = if (phase.titleDays != null) {
                                    stringResource(phase.title, phase.titleDays)
                                } else {
                                    stringResource(phase.title)
                                }
                                Text(
                                    text = phaseTitle,
                                    style = MmType.current.label,
                                    color = MmColors.current.textPrimary,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = "${phase.items.count { checked.contains(it.id) }}/${phase.items.size}",
                                    style = MmType.current.caption,
                                    color = MmColors.current.textTertiary,
                                )
                            }
                            Spacer(Modifier.height(MmSpacing.xs))
                            phase.items.forEach { item ->
                                TransferCheckRow(
                                    checked = checked.contains(item.id),
                                    onCheckedChange = { on ->
                                        checked = if (on) checked + item.id else checked - item.id
                                    },
                                    text = stringResource(item.text),
                                )
                            }
                        }
                    }
                }
            }
            item(key = "cost") {
                MmSection(
                    title = stringResource(R.string.transfer_cost),
                    topPadding = gap,
                ) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(MmSpacing.sm)) {
                        TransferVehicleClass.entries.forEach { option ->
                            MmChip(
                                label = stringResource(
                                    when (option) {
                                        TransferVehicleClass.MOTOR_CAR -> R.string.transfer_class_car
                                        TransferVehicleClass.DUAL_PURPOSE -> R.string.transfer_class_dual
                                        TransferVehicleClass.MOTORCYCLE -> R.string.transfer_class_bike
                                        TransferVehicleClass.THREE_WHEELER -> R.string.transfer_class_tuk
                                    },
                                ),
                                selected = vehicleClass == option,
                                onClick = { vehicleClass = option },
                            )
                        }
                    }
                    Spacer(Modifier.height(MmSpacing.md))
                    MmTextField(
                        label = stringResource(R.string.transfer_price),
                        value = priceText,
                        onValueChange = { priceText = it.filter(Char::isDigit) },
                        numeric = true,
                    )
                    Spacer(Modifier.height(MmSpacing.md))
                    MmTextField(
                        label = stringResource(R.string.transfer_stamp),
                        value = stampText,
                        onValueChange = { stampText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        numeric = true,
                    )
                    Spacer(Modifier.height(MmSpacing.md))
                    MmTextField(
                        label = stringResource(R.string.transfer_extras),
                        value = extrasText,
                        onValueChange = { extrasText = it.filter(Char::isDigit) },
                        numeric = true,
                    )
                    Spacer(Modifier.height(MmSpacing.lg))
                    MmResultPanel(
                        value = LkrFormat.compact(cost.totalLkr.toDouble()),
                        label = stringResource(R.string.transfer_cost),
                        rows = listOf(
                            MmResultRow(
                                label = stringResource(R.string.transfer_fee),
                                value = LkrFormat.compact(cost.transferFeeLkr.toDouble()),
                            ),
                            MmResultRow(
                                label = stringResource(R.string.transfer_stamp_line),
                                value = LkrFormat.compact(cost.stampDutyLkr.toDouble()),
                            ),
                            MmResultRow(
                                label = stringResource(R.string.transfer_extras_line),
                                value = LkrFormat.compact(cost.extrasLkr.toDouble()),
                            ),
                        ),
                        footnote = stringResource(R.string.transfer_cost_note),
                    )
                }
            }
            item(key = "agreement") {
                MmSection(
                    title = stringResource(R.string.transfer_agreement),
                    description = stringResource(R.string.transfer_agreement_body),
                    topPadding = gap,
                ) {
                    AGREEMENT_FIELDS.forEachIndexed { index, labelRes ->
                        val label = stringResource(labelRes)
                        val value = agreementValue(fields, index).ifEmpty {
                            if (labelRes == R.string.transfer_sale_date) saleDateText else ""
                        }
                        MmTextField(
                            label = label,
                            value = value,
                            onValueChange = { fields = fields.withField(index, it) },
                        )
                        if (index != AGREEMENT_FIELDS.lastIndex) Spacer(Modifier.height(MmSpacing.md))
                    }
                    Spacer(Modifier.height(MmSpacing.lg))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(MmSpacing.sm)) {
                        MmButton(
                            text = stringResource(R.string.transfer_copy),
                            onClick = {
                                clipboard.setText(AnnotatedString(agreementText))
                                scope.launch {
                                    snacks.showSnackbar(context.getString(R.string.transfer_copied))
                                }
                            },
                            style = MmButtonStyle.Secondary,
                        )
                        MmButton(
                            text = stringResource(R.string.transfer_share),
                            onClick = {
                                val send = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.transfer_agreement))
                                    putExtra(Intent.EXTRA_TEXT, agreementText)
                                }
                                context.startActivity(
                                    Intent.createChooser(send, context.getString(R.string.transfer_share_chooser)),
                                )
                            },
                            style = MmButtonStyle.Secondary,
                        )
                    }
                    Spacer(Modifier.height(MmSpacing.sm))
                    Text(
                        text = stringResource(R.string.transfer_legal),
                        style = MmType.current.caption,
                        color = MmColors.current.textTertiary,
                    )
                }
            }
            item(key = "method") {
                MmMethodBlock(
                    title = stringResource(R.string.transfer_method_title),
                    steps = listOf(
                        stringResource(R.string.transfer_method_1),
                        stringResource(R.string.transfer_method_2),
                        stringResource(R.string.transfer_method_3),
                    ),
                    footnote = stringResource(R.string.transfer_method_note),
                    modifier = Modifier.padding(horizontal = MmSpacing.gutter).padding(top = gap),
                )
            }
            item(key = "faq") {
                MmSection(
                    title = stringResource(R.string.transfer_faq),
                    topPadding = gap,
                ) {
                    MmFaqList(
                        items = listOf(
                            R.string.transfer_faq_q1 to R.string.transfer_faq_a1,
                            R.string.transfer_faq_q2 to R.string.transfer_faq_a2,
                            R.string.transfer_faq_q3 to R.string.transfer_faq_a3,
                            R.string.transfer_faq_q4 to R.string.transfer_faq_a4,
                            R.string.transfer_faq_q5 to R.string.transfer_faq_a5,
                        ).map { (q, a) -> MmFaq(stringResource(q), stringResource(a)) },
                    )
                }
            }
        }
    }
}

@Composable
private fun TransferNotice(text: String, modifier: Modifier = Modifier) {
    val c = MmColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(MmShapes.md)
            .background(c.cautionContainer)
            .padding(MmSpacing.cardPadding),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            imageVector = Icons.Filled.Info,
            contentDescription = null,
            tint = c.onCaution,
            modifier = Modifier.width(18.dp).height(18.dp).padding(top = 1.dp),
        )
        Spacer(Modifier.width(MmSpacing.sm))
        Text(text, style = MmType.current.bodyS, color = c.onCaution)
    }
}

@Composable
private fun ChecklistProgress(done: Int, total: Int) {
    val c = MmColors.current
    val progressText = stringResource(R.string.transfer_progress, done, total)
    val target = if (total > 0) done.toFloat() / total else 0f
    val fraction by animateFloatAsState(
        targetValue = target,
        animationSpec = MmMotion.orSnap(MmMotion.reduced, tween(MmMotion.Base)),
        label = "transfer-progress",
    )
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = progressText,
                style = MmType.current.labelS,
                color = c.textSecondary,
                modifier = Modifier.weight(1f),
            )
            Text("$done / $total", style = MmType.current.numeric, color = c.textPrimary)
        }
        Spacer(Modifier.height(MmSpacing.sm))
        Box(Modifier.fillMaxWidth().height(6.dp).clip(MmShapes.pill).background(c.surfaceHigh)) {
            Box(Modifier.fillMaxWidth(fraction).height(6.dp).background(c.brand))
        }
    }
}

@Composable
private fun TransferCheckRow(checked: Boolean, onCheckedChange: (Boolean) -> Unit, text: String) {
    val c = MmColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = onCheckedChange),
        verticalAlignment = Alignment.Top,
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = null,
            colors = CheckboxDefaults.colors(
                checkedColor = c.brand,
                uncheckedColor = c.outlineStrong,
                checkmarkColor = c.textOnBrand,
            ),
        )
        Text(
            text = text,
            style = MmType.current.bodyS,
            color = if (checked) c.textTertiary else c.textSecondary,
            modifier = Modifier.weight(1f).padding(start = MmSpacing.xs, top = 12.dp, bottom = 12.dp),
        )
    }
}

private fun formatDeadlineDate(iso: String): String? = runCatching {
    LocalDate.parse(iso).format(DateTimeFormatter.ofPattern("EEE, d MMMM yyyy", Locale.getDefault()))
}.getOrNull()

/** Field order matches [SALE_AGREEMENT_FIELD_ORDER]. */
private fun agreementValue(f: SaleAgreementFields, index: Int): String = when (index) {
    0 -> f.sellerName
    1 -> f.sellerNic
    2 -> f.sellerAddress
    3 -> f.buyerName
    4 -> f.buyerNic
    5 -> f.buyerAddress
    6 -> f.regNo
    7 -> f.makeModel
    8 -> f.yearOfManufacture
    9 -> f.mileageKm
    10 -> f.chassisNo
    11 -> f.engineNo
    12 -> f.priceLkr
    13 -> f.amountPaidLkr
    14 -> f.saleDate
    else -> f.place
}

private fun SaleAgreementFields.withField(index: Int, value: String): SaleAgreementFields = when (index) {
    0 -> copy(sellerName = value)
    1 -> copy(sellerNic = value)
    2 -> copy(sellerAddress = value)
    3 -> copy(buyerName = value)
    4 -> copy(buyerNic = value)
    5 -> copy(buyerAddress = value)
    6 -> copy(regNo = value)
    7 -> copy(makeModel = value)
    8 -> copy(yearOfManufacture = value)
    9 -> copy(mileageKm = value)
    10 -> copy(chassisNo = value)
    11 -> copy(engineNo = value)
    12 -> copy(priceLkr = value)
    13 -> copy(amountPaidLkr = value)
    14 -> copy(saleDate = value)
    else -> copy(place = value)
}
