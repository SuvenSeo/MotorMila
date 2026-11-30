package lk.motormila.app.ui.trust

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import lk.motormila.app.R
import lk.motormila.app.core.SupportContact
import lk.motormila.app.ui.common.MmScreen
import lk.motormila.app.ui.common.MmTextField
import lk.motormila.app.ui.components.MmButton
import lk.motormila.app.ui.components.MmChip
import lk.motormila.app.ui.docs.MmLinkRow
import lk.motormila.app.ui.docs.openMail
import lk.motormila.app.ui.kit.MmCompactHero
import lk.motormila.app.ui.kit.MmMethodBlock
import lk.motormila.app.ui.kit.MmSection
import lk.motormila.app.ui.theme.MmColors
import lk.motormila.app.ui.theme.MmShapes
import lk.motormila.app.ui.theme.MmSpacing
import lk.motormila.app.ui.theme.MmType

private val DraftSaver = listSaver<RemovalDraft, Any>(
    save = {
        listOf(
            it.listingUrl,
            it.reason.name,
            it.role.name,
            it.details,
            it.name,
            it.email,
            it.phone,
            it.confirmed,
        )
    },
    restore = {
        RemovalDraft(
            listingUrl = it[0] as String,
            reason = RemovalReason.valueOf(it[1] as String),
            role = RemovalRole.valueOf(it[2] as String),
            details = it[3] as String,
            name = it[4] as String,
            email = it[5] as String,
            phone = it[6] as String,
            confirmed = it[7] as Boolean,
        )
    },
)

/**
 * `/removal` — ask for a listing, a name, a phone number or a photo to be
 * taken down. Port of `src/pages/RemovalRequest.tsx`: the two entry paths,
 * the six reasons, the four requester roles, the same three checks, and the
 * 72-hour promise. The request goes to the real endpoint
 * (`POST /api/v1/legal/removal`) and answers with the same receipt.
 */
@Composable
fun RemovalRequestScreen(
    onBack: () -> Unit,
    onOpenLegalPage: ((String) -> Unit)? = null,
    viewModel: RemovalViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var draft by rememberSaveable(stateSaver = DraftSaver) { mutableStateOf(RemovalDraft()) }

    fun update(next: RemovalDraft) {
        draft = next
        viewModel.clearIssue()
    }

    MmScreen(title = stringResource(R.string.removal_screen_title), onBack = onBack, largeTitle = false) {
        Column(
            Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState())
                .padding(bottom = MmSpacing.section),
        ) {
            MmCompactHero(
                title = stringResource(R.string.removal_title),
                accent = stringResource(R.string.removal_title_accent),
                eyebrow = stringResource(R.string.removal_eyebrow),
                body = stringResource(R.string.removal_body),
            )

            val receipt = state.receipt
            if (receipt != null) {
                MmSection(
                    title = stringResource(R.string.removal_received_title, receipt.reference),
                    topPadding = MmSpacing.sm,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(MmSpacing.md)) {
                        MmReceiptPanel(message = receipt.message)
                        MmStepList()
                    }
                }
            } else {
                MmSection(title = stringResource(R.string.removal_form_title), topPadding = MmSpacing.sm) {
                    Column(verticalArrangement = Arrangement.spacedBy(MmSpacing.md)) {
                        PathChooser(
                            draft = draft,
                            onChoose = { update(draft.choosePath(it)) },
                        )
                        MmTextField(
                            label = stringResource(R.string.removal_url),
                            value = draft.listingUrl,
                            onValueChange = { update(draft.copy(listingUrl = it.trim())) },
                            placeholder = stringResource(R.string.removal_url_placeholder),
                            keyboardType = KeyboardType.Uri,
                        )
                        ChoiceGroup(
                            label = stringResource(R.string.removal_reason),
                            options = RemovalReason.entries.map { it to reasonLabel(it) },
                            selected = draft.reason,
                            onSelect = { update(draft.copy(reason = it)) },
                        )
                        ChoiceGroup(
                            label = stringResource(R.string.removal_role),
                            options = RemovalRole.entries.map { it to roleLabel(it) },
                            selected = draft.role,
                            onSelect = { update(draft.copy(role = it)) },
                        )
                        MmTextField(
                            label = stringResource(R.string.removal_details_optional),
                            value = draft.details,
                            onValueChange = { if (it.length <= 2000) update(draft.copy(details = it)) },
                            placeholder = stringResource(R.string.removal_details_placeholder),
                            singleLine = false,
                            minLines = 4,
                        )
                        MmTextField(
                            label = stringResource(R.string.removal_name_optional),
                            value = draft.name,
                            onValueChange = { update(draft.copy(name = it)) },
                        )
                        MmTextField(
                            label = stringResource(R.string.removal_email),
                            value = draft.email,
                            onValueChange = { update(draft.copy(email = it.trim())) },
                            keyboardType = KeyboardType.Email,
                        )
                        MmTextField(
                            label = stringResource(R.string.removal_phone_optional),
                            value = draft.phone,
                            onValueChange = { update(draft.copy(phone = it.trim())) },
                            keyboardType = KeyboardType.Phone,
                        )
                        ConfirmRow(
                            checked = draft.confirmed,
                            onCheckedChange = { update(draft.copy(confirmed = it)) },
                        )
                        state.issue?.let { issue ->
                            Text(
                                text = issueText(issue),
                                style = MmType.current.bodyS,
                                color = MmColors.current.danger,
                                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                            )
                        }
                        state.error?.let { message ->
                            Text(
                                text = message,
                                style = MmType.current.bodyS,
                                color = MmColors.current.danger,
                                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                            )
                        }
                        MmButton(
                            text = stringResource(R.string.removal_submit),
                            onClick = { viewModel.submit(draft) },
                            loading = state.sending,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            text = stringResource(R.string.removal_prefer_email),
                            style = MmType.current.caption,
                            color = MmColors.current.textTertiary,
                        )
                        MmLinkRow(
                            label = SupportContact.EMAIL,
                            onClick = { openMail(context, SupportContact.EMAIL) },
                            trailing = null,
                        )
                    }
                }
                Column(Modifier.fillMaxWidth().padding(horizontal = MmSpacing.gutter).padding(top = MmSpacing.section)) {
                    MmStepList()
                }
            }

            if (onOpenLegalPage != null) {
                LegalLinks(onOpen = onOpenLegalPage)
            }
        }
    }
}

@Composable
private fun PathChooser(draft: RemovalDraft, onChoose: (RemovalPath) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(MmSpacing.sm)) {
        RemovalPath.entries.forEach { path ->
            val selected = path.matches(draft.reason)
            PathCard(
                title = stringResource(
                    if (path == RemovalPath.MY_DATA) R.string.removal_path_data else R.string.removal_path_listing,
                ),
                body = stringResource(
                    if (path == RemovalPath.MY_DATA) R.string.removal_path_data_body
                    else R.string.removal_path_listing_body,
                ),
                selected = selected,
                onClick = { onChoose(path) },
            )
        }
    }
}

@Composable
private fun PathCard(title: String, body: String, selected: Boolean, onClick: () -> Unit) {
    val c = MmColors.current
    Column(
        Modifier
            .fillMaxWidth()
            .heightIn(min = MmSpacing.touch)
            .clip(MmShapes.md)
            .background(if (selected) c.brandContainer else c.surfaceRaised)
            .border(1.dp, if (selected) c.brand else c.outline, MmShapes.md)
            .toggleable(value = selected, role = Role.RadioButton, onValueChange = { onClick() })
            .padding(MmSpacing.cardPadding),
    ) {
        Text(
            text = title,
            style = MmType.current.label,
            color = if (selected) c.onBrandContainer else c.textPrimary,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = body,
            style = MmType.current.caption,
            color = if (selected) c.onBrandContainer else c.textTertiary,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> ChoiceGroup(
    label: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(MmSpacing.xs)) {
        Text(label, style = MmType.current.label, color = MmColors.current.textSecondary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(MmSpacing.xs)) {
            options.forEach { (value, text) ->
                MmChip(label = text, selected = value == selected, onClick = { onSelect(value) })
            }
        }
    }
}

@Composable
private fun ConfirmRow(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val c = MmColors.current
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = MmSpacing.touch)
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = onCheckedChange),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = null,
            colors = CheckboxDefaults.colors(checkedColor = c.brand, checkmarkColor = c.textOnBrand),
        )
        Text(
            text = stringResource(R.string.removal_confirm),
            style = MmType.current.bodyS,
            color = c.textSecondary,
            modifier = Modifier.padding(start = MmSpacing.sm),
        )
    }
}

@Composable
private fun MmReceiptPanel(message: String) {
    val c = MmColors.current
    Column(
        Modifier
            .fillMaxWidth()
            .clip(MmShapes.lg)
            .background(c.dealGoodContainer)
            .padding(MmSpacing.cardPadding)
            .semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Text(message, style = MmType.current.bodyM, color = c.onDealGood)
        Spacer(Modifier.height(MmSpacing.sm))
        Text(
            text = stringResource(R.string.removal_received_note),
            style = MmType.current.caption,
            color = c.onDealGood,
        )
    }
}

@Composable
private fun MmStepList() {
    MmMethodBlock(
        title = stringResource(R.string.removal_how_title),
        steps = listOf(
            stringResource(R.string.removal_how_1),
            stringResource(R.string.removal_how_2),
            stringResource(R.string.removal_how_3),
        ),
    )
}

@Composable
private fun LegalLinks(onOpen: (String) -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = MmSpacing.gutter).padding(top = MmSpacing.section),
        verticalArrangement = Arrangement.spacedBy(MmSpacing.xs),
    ) {
        Text(
            text = stringResource(R.string.removal_legal_nav),
            style = MmType.current.labelS,
            color = MmColors.current.textSecondary,
        )
        MmLinkRow(stringResource(R.string.removal_legal_privacy), { onOpen("privacy") })
        MmLinkRow(stringResource(R.string.removal_legal_terms), { onOpen("terms") })
        MmLinkRow(stringResource(R.string.removal_legal_cookies), { onOpen("cookies") })
    }
}

@Composable
private fun reasonLabel(reason: RemovalReason): String = stringResource(
    when (reason) {
        RemovalReason.MY_LISTING -> R.string.removal_reason_mine
        RemovalReason.PERSONAL_DATA -> R.string.removal_reason_personal
        RemovalReason.COPYRIGHT -> R.string.removal_reason_copyright
        RemovalReason.SOLD_OR_OUTDATED -> R.string.removal_reason_sold
        RemovalReason.INACCURATE -> R.string.removal_reason_wrong
        RemovalReason.OTHER -> R.string.removal_reason_other
    },
)

@Composable
private fun roleLabel(role: RemovalRole): String = stringResource(
    when (role) {
        RemovalRole.SELLER -> R.string.removal_role_seller
        RemovalRole.RIGHTS_HOLDER -> R.string.removal_role_rights
        RemovalRole.PICTURED_PERSON -> R.string.removal_role_pictured
        RemovalRole.OTHER -> R.string.removal_role_other
    },
)

@Composable
private fun issueText(issue: RemovalIssue): String = stringResource(
    when (issue) {
        RemovalIssue.URL -> R.string.removal_err_url
        RemovalIssue.EMAIL -> R.string.removal_err_email
        RemovalIssue.CONFIRM -> R.string.removal_err_confirm
    },
)
