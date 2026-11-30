package lk.motormila.app.ui.leads

import android.content.Intent
import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import lk.motormila.app.R
import lk.motormila.app.core.SupportContact
import lk.motormila.app.ui.common.MmScreen
import lk.motormila.app.ui.common.MmTextField
import lk.motormila.app.ui.common.mmScreenPadding
import lk.motormila.app.ui.components.MmButton
import lk.motormila.app.ui.components.MmButtonSize
import lk.motormila.app.ui.components.MmButtonStyle
import lk.motormila.app.ui.kit.MmDotEyebrow
import lk.motormila.app.ui.kit.MmFaq
import lk.motormila.app.ui.kit.MmFaqList
import lk.motormila.app.ui.kit.MmHairline
import lk.motormila.app.ui.kit.MmHeroArt
import lk.motormila.app.ui.kit.MmHeroSize
import lk.motormila.app.ui.kit.MmPhotoHero
import lk.motormila.app.ui.kit.MmResultPanel
import lk.motormila.app.ui.kit.MmSection
import lk.motormila.app.ui.theme.MmColors
import lk.motormila.app.ui.theme.MmShapes
import lk.motormila.app.ui.theme.MmSpacing
import lk.motormila.app.ui.theme.MmType

/** Public privacy page the consent text points at (same site as the web link). */
private const val PRIVACY_PAGE_URL = "https://motormila.pages.dev/privacy"

private data class LeadCopy(
    @StringRes val title: Int,
    @StringRes val accent: Int,
    @StringRes val blurb: Int,
    @StringRes val partner: Int,
    @StringRes val cta: Int,
)

private fun copyFor(kind: LeadKind): LeadCopy = when (kind) {
    LeadKind.FINANCE -> LeadCopy(
        R.string.lead_finance_title,
        R.string.lead_finance_accent,
        R.string.lead_finance_blurb,
        R.string.lead_finance_partner,
        R.string.lead_finance_cta,
    )
    LeadKind.INSPECTION -> LeadCopy(
        R.string.lead_inspection_title,
        R.string.lead_inspection_accent,
        R.string.lead_inspection_blurb,
        R.string.lead_inspection_partner,
        R.string.lead_inspection_cta,
    )
    LeadKind.INSURANCE -> LeadCopy(
        R.string.lead_insurance_title,
        R.string.lead_insurance_accent,
        R.string.lead_insurance_blurb,
        R.string.lead_insurance_partner,
        R.string.lead_insurance_cta,
    )
}

/** Finance is paperwork and figures, inspection a used-car yard, insurance the handover. */
private fun heroFor(kind: LeadKind): Int = when (kind) {
    LeadKind.FINANCE -> MmHeroArt.prices
    LeadKind.INSPECTION -> MmHeroArt.gampaha
    LeadKind.INSURANCE -> MmHeroArt.buy
}

@Composable
private fun faqsFor(kind: LeadKind): List<MmFaq> = when (kind) {
    LeadKind.FINANCE -> listOf(
        MmFaq(stringResource(R.string.lead_faq_finance_q1), stringResource(R.string.lead_faq_finance_a1)),
        MmFaq(stringResource(R.string.lead_faq_finance_q2), stringResource(R.string.lead_faq_finance_a2)),
        MmFaq(stringResource(R.string.lead_faq_finance_q3), stringResource(R.string.lead_faq_finance_a3)),
    )
    LeadKind.INSPECTION -> listOf(
        MmFaq(stringResource(R.string.lead_faq_inspection_q1), stringResource(R.string.lead_faq_inspection_a1)),
        MmFaq(stringResource(R.string.lead_faq_inspection_q2), stringResource(R.string.lead_faq_inspection_a2)),
        MmFaq(stringResource(R.string.lead_faq_inspection_q3), stringResource(R.string.lead_faq_inspection_a3)),
    )
    LeadKind.INSURANCE -> listOf(
        MmFaq(stringResource(R.string.lead_faq_insurance_q1), stringResource(R.string.lead_faq_insurance_a1)),
        MmFaq(stringResource(R.string.lead_faq_insurance_q2), stringResource(R.string.lead_faq_insurance_a2)),
        MmFaq(stringResource(R.string.lead_faq_insurance_q3), stringResource(R.string.lead_faq_insurance_a3)),
    )
}

@StringRes
private fun LeadError.messageRes(): Int = when (this) {
    is LeadError.Field -> when (field) {
        LeadField.NAME -> R.string.lead_err_name
        LeadField.PHONE -> R.string.lead_err_phone
        LeadField.CONSENT -> R.string.lead_err_consent
    }
    LeadError.Offline -> R.string.lead_err_offline
    LeadError.RateLimited -> R.string.lead_err_rate
    LeadError.Unavailable -> R.string.lead_err_unavailable
    LeadError.PartnersChanged -> R.string.lead_err_partners_changed
    LeadError.Invalid -> R.string.lead_err_invalid
    LeadError.Failed -> R.string.lead_err_send
}

/**
 * `/finance`, `/inspection` and `/insurance` — one consented lead form, three
 * kinds, ported from the web's LeadRequest page and LeadRequestForm.
 */
@Composable
fun LeadRequestScreen(
    kind: String,
    onBack: () -> Unit,
    viewModel: LeadRequestViewModel = hiltViewModel(),
) {
    val leadKind = remember(kind) { LeadKind.fromWire(kind) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val copy = copyFor(leadKind)
    val context = LocalContext.current

    LaunchedEffect(leadKind) { viewModel.start(leadKind) }

    var name by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var district by rememberSaveable { mutableStateOf("") }
    var vehicle by rememberSaveable { mutableStateOf("") }
    var budget by rememberSaveable { mutableStateOf("") }
    var downPayment by rememberSaveable { mutableStateOf("") }
    var preferredDate by rememberSaveable { mutableStateOf("") }
    var notes by rememberSaveable { mutableStateOf("") }
    var consent by rememberSaveable { mutableStateOf(false) }
    var pickingDate by rememberSaveable { mutableStateOf(false) }

    fun currentForm() = LeadForm(
        name = name,
        phone = phone,
        email = email,
        district = district,
        vehicle = vehicle,
        budget = budget,
        downPayment = downPayment,
        preferredDate = preferredDate,
        notes = notes,
        consent = consent,
    )

    fun clearForm() {
        name = ""
        phone = ""
        email = ""
        district = ""
        vehicle = ""
        budget = ""
        downPayment = ""
        preferredDate = ""
        notes = ""
        consent = false
    }

    MmScreen(title = stringResource(copy.title), onBack = onBack, largeTitle = false) {
        LazyColumn(
            Modifier.fillMaxSize().background(MmColors.current.background),
            contentPadding = mmScreenPadding(bottom = MmSpacing.section),
        ) {
            item(key = "hero") {
                MmPhotoHero(
                    image = heroFor(leadKind),
                    size = MmHeroSize.Short,
                    eyebrow = stringResource(R.string.lead_eyebrow),
                    title = stringResource(copy.title),
                    accent = stringResource(copy.accent),
                    body = stringResource(copy.blurb),
                )
            }

            val receipt = state.receipt
            if (receipt != null) {
                item(key = "receipt") {
                    MmSection(
                        title = stringResource(R.string.lead_sent_title),
                        eyebrow = stringResource(R.string.lead_eyebrow),
                    ) {
                        ReceiptBlock(
                            receipt = receipt,
                            partners = state.partners,
                            onAgain = {
                                clearForm()
                                viewModel.reset()
                            },
                        )
                    }
                }
            } else {
                item(key = "form") {
                    MmSection(
                        title = stringResource(R.string.lead_form_title),
                        eyebrow = stringResource(R.string.lead_form_eyebrow),
                        description = stringResource(R.string.lead_form_description),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(MmSpacing.md)) {
                            MmTextField(
                                label = stringResource(R.string.lead_name),
                                value = name,
                                onValueChange = { name = it },
                            )
                            MmTextField(
                                label = stringResource(R.string.lead_phone),
                                value = phone,
                                onValueChange = { phone = it },
                                placeholder = stringResource(R.string.lead_phone_hint),
                                keyboardType = KeyboardType.Phone,
                            )
                            MmTextField(
                                label = stringResource(
                                    R.string.lead_with_optional,
                                    stringResource(R.string.lead_email),
                                ),
                                value = email,
                                onValueChange = { email = it },
                                keyboardType = KeyboardType.Email,
                            )
                            MmTextField(
                                label = stringResource(
                                    R.string.lead_with_optional,
                                    stringResource(R.string.lead_district),
                                ),
                                value = district,
                                onValueChange = { district = it },
                                placeholder = stringResource(R.string.lead_district_hint),
                            )
                            MmTextField(
                                label = stringResource(R.string.lead_vehicle),
                                value = vehicle,
                                onValueChange = { vehicle = it },
                                placeholder = stringResource(R.string.lead_vehicle_hint),
                            )
                            MmTextField(
                                label = stringResource(
                                    if (leadKind == LeadKind.FINANCE) R.string.lead_budget else R.string.lead_value,
                                ),
                                value = budget,
                                onValueChange = { budget = it },
                                placeholder = "6,500,000",
                                numeric = true,
                            )
                            if (leadKind == LeadKind.FINANCE) {
                                MmTextField(
                                    label = stringResource(
                                        R.string.lead_with_optional,
                                        stringResource(R.string.lead_down),
                                    ),
                                    value = downPayment,
                                    onValueChange = { downPayment = it },
                                    placeholder = "2,000,000",
                                    numeric = true,
                                )
                            }
                            if (leadKind == LeadKind.INSPECTION) {
                                DateField(value = preferredDate, onPick = { pickingDate = true })
                            }
                            MmTextField(
                                label = stringResource(
                                    R.string.lead_with_optional,
                                    stringResource(R.string.lead_notes),
                                ),
                                value = notes,
                                onValueChange = { notes = it },
                                singleLine = false,
                                minLines = 3,
                            )

                            PartnerConsentBlock(
                                kind = leadKind,
                                partnersState = state.partnersState,
                                partners = state.partners,
                                consent = consent,
                                onConsentChange = { consent = it },
                                onRetry = { viewModel.retryPartners() },
                                onOpenPrivacy = { openUrl(context, PRIVACY_PAGE_URL) },
                            )

                            state.error?.let { error ->
                                Text(
                                    text = stringResource(error.messageRes()),
                                    style = MmType.current.bodyS,
                                    color = MmColors.current.dealHigh,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }

                            MmButton(
                                text = stringResource(copy.cta),
                                onClick = { viewModel.submit(currentForm()) },
                                enabled = state.partnersState == LeadPartnersState.READY &&
                                    state.partners.isNotEmpty() &&
                                    !state.submitting,
                                loading = state.submitting,
                                size = MmButtonSize.Large,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }

            item(key = "next") {
                MmSection(
                    title = stringResource(R.string.lead_next_title),
                    eyebrow = stringResource(R.string.lead_eyebrow),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(MmSpacing.md)) {
                        listOf(
                            R.string.lead_next_1,
                            R.string.lead_next_2,
                            R.string.lead_next_3,
                        ).forEachIndexed { index, res ->
                            Row(verticalAlignment = Alignment.Top) {
                                Text(
                                    text = (index + 1).toString(),
                                    style = MmType.current.numeric,
                                    color = MmColors.current.textTertiary,
                                    modifier = Modifier.width(26.dp),
                                )
                                Text(
                                    text = stringResource(res),
                                    style = MmType.current.bodyM,
                                    color = MmColors.current.textPrimary,
                                )
                            }
                        }
                    }
                }
            }

            item(key = "faq") {
                MmSection(
                    title = stringResource(R.string.lead_faq_title),
                    topPadding = MmSpacing.xl,
                ) {
                    MmFaqList(items = faqsFor(leadKind))
                }
            }

            item(key = "changed-mind") {
                Column(Modifier.fillMaxWidth().padding(horizontal = MmSpacing.gutter).padding(top = MmSpacing.xl)) {
                    Text(
                        text = stringResource(R.string.lead_changed_mind),
                        style = MmType.current.caption,
                        color = MmColors.current.textTertiary,
                    )
                    Text(
                        text = SupportContact.EMAIL,
                        style = MmType.current.caption,
                        color = MmColors.current.brandText,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable(role = Role.Button) { openMail(context, SupportContact.EMAIL) }
                            .padding(vertical = 14.dp),
                    )
                }
            }
        }
    }

    if (pickingDate) {
        IsoDatePicker(
            onDismiss = { pickingDate = false },
            onPick = { iso ->
                preferredDate = iso
                pickingDate = false
            },
        )
    }
}

@Composable
private fun ReceiptBlock(
    receipt: LeadReceipt,
    partners: List<LeadPartner>,
    onAgain: () -> Unit,
) {
    val names = routedPartnerNames(receipt.routedTo, partners)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(MmSpacing.lg)) {
        MmResultPanel(
            value = receipt.reference,
            label = stringResource(R.string.lead_reference),
            footnote = stringResource(R.string.lead_receipt_body),
        )
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            Text(
                text = stringResource(R.string.lead_receipt_to) + ": ",
                style = MmType.current.bodyS,
                color = MmColors.current.textSecondary,
            )
            Text(
                text = names.joinToString(", ").ifBlank { stringResource(R.string.lead_receipt_to_none) },
                style = MmType.current.bodyS,
                color = MmColors.current.textPrimary,
                modifier = Modifier.weight(1f),
            )
        }
        MmButton(
            text = stringResource(R.string.lead_again),
            onClick = onAgain,
            style = MmButtonStyle.Secondary,
        )
    }
}

/**
 * Who sees the request, then the consent itself. The English consent string is
 * the record the backend stores, so it stays verbatim; a translated line above
 * says the same thing in the reader's language.
 */
@Composable
private fun PartnerConsentBlock(
    kind: LeadKind,
    partnersState: LeadPartnersState,
    partners: List<LeadPartner>,
    consent: Boolean,
    onConsentChange: (Boolean) -> Unit,
    onRetry: () -> Unit,
    onOpenPrivacy: () -> Unit,
) {
    val c = MmColors.current
    val copy = copyFor(kind)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(MmShapes.md)
            .background(c.surface)
            .border(1.dp, c.outline, MmShapes.md)
            .padding(MmSpacing.cardPadding),
        verticalArrangement = Arrangement.spacedBy(MmSpacing.sm),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Icon(
                imageVector = Icons.Filled.VerifiedUser,
                contentDescription = null,
                tint = c.brandText,
                modifier = Modifier.padding(top = 2.dp, end = 8.dp).size(18.dp),
            )
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(copy.partner),
                    style = MmType.current.label,
                    color = c.textPrimary,
                    modifier = Modifier.semantics { heading() },
                )
                Spacer(Modifier.height(2.dp))
                val partnerLine = when {
                    partnersState == LeadPartnersState.LOADING -> stringResource(R.string.lead_partners_loading)
                    partnersState == LeadPartnersState.FAILED -> stringResource(R.string.lead_partners_failed)
                    partners.isEmpty() -> stringResource(R.string.lead_err_unavailable)
                    else -> partners.joinToString(", ") { leadPartnerLabel(it.name, it.licence) }
                }
                Text(partnerLine, style = MmType.current.bodyS, color = c.textSecondary)
                if (partnersState == LeadPartnersState.READY && partners.isEmpty()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        stringResource(R.string.lead_partners_none),
                        style = MmType.current.caption,
                        color = c.textTertiary,
                    )
                }
            }
        }

        if (partnersState == LeadPartnersState.FAILED ||
            (partnersState == LeadPartnersState.READY && partners.isEmpty())
        ) {
            MmButton(
                text = stringResource(R.string.lead_partners_retry),
                onClick = onRetry,
                style = MmButtonStyle.Secondary,
                size = MmButtonSize.Small,
            )
        }

        if (partnersState == LeadPartnersState.READY && partners.isNotEmpty()) {
            MmHairline()
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable(role = Role.Checkbox) { onConsentChange(!consent) },
                verticalAlignment = Alignment.Top,
            ) {
                Checkbox(
                    checked = consent,
                    onCheckedChange = null,
                    colors = CheckboxDefaults.colors(
                        checkedColor = c.brand,
                        checkmarkColor = c.textOnBrand,
                        uncheckedColor = c.outlineStrong,
                    ),
                )
                Column(Modifier.weight(1f).padding(start = 4.dp, top = 12.dp)) {
                    Text(
                        text = stringResource(R.string.lead_consent_summary),
                        style = MmType.current.bodyS,
                        color = c.textPrimary,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.lead_consent_record),
                        style = MmType.current.caption,
                        color = c.textTertiary,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = LeadConsents.forKind(kind).text,
                        style = MmType.current.caption,
                        color = c.textSecondary,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.lead_privacy),
                        style = MmType.current.labelS,
                        color = c.brandText,
                        textAlign = TextAlign.Start,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable(role = Role.Button) { onOpenPrivacy() }
                            .padding(vertical = 14.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun DateField(value: String, onPick: () -> Unit) {
    val c = MmColors.current
    val shown = remember(value) { prettyDate(value) }
    Column(Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.lead_date),
            style = MmType.current.label,
            color = c.textSecondary,
            modifier = Modifier.padding(bottom = MmSpacing.xs),
        )
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clip(MmShapes.sm)
                .background(c.surfaceRaised)
                .border(1.dp, c.outline, MmShapes.sm)
                .clickable(role = Role.Button) { onPick() }
                .padding(horizontal = MmSpacing.lg),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = shown ?: stringResource(R.string.lead_date_hint),
                style = MmType.current.bodyL,
                color = if (shown == null) c.textTertiary else c.textPrimary,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = Icons.Filled.CalendarMonth,
                contentDescription = null,
                tint = c.textSecondary,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun IsoDatePicker(onDismiss: () -> Unit, onPick: (String) -> Unit) {
    val state = rememberDatePickerState()
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val millis = state.selectedDateMillis
                    if (millis != null) {
                        onPick(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate().toString())
                    } else {
                        onDismiss()
                    }
                },
            ) { Text(stringResource(android.R.string.ok)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel)) }
        },
    ) {
        DatePicker(state = state)
    }
}

/** ISO date → the reader's own date format; null when there is no date yet. */
private fun prettyDate(iso: String): String? = runCatching {
    LocalDate.parse(iso)
        .format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(Locale.getDefault()))
}.getOrNull()

private fun openUrl(context: android.content.Context, url: String) {
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
}

private fun openMail(context: android.content.Context, address: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$address")))
    }
}
