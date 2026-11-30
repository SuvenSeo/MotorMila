package lk.motormila.app.ui.account

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import lk.motormila.app.R
import lk.motormila.app.core.SupportContact
import lk.motormila.app.ui.common.MmScreen
import lk.motormila.app.ui.common.MmTextField
import lk.motormila.app.ui.common.mmScreenPadding
import lk.motormila.app.ui.components.MmButton
import lk.motormila.app.ui.components.MmButtonSize
import lk.motormila.app.ui.components.MmButtonStyle
import lk.motormila.app.ui.kit.MmCompactHero
import lk.motormila.app.ui.kit.MmSection
import lk.motormila.app.ui.theme.MmColors
import lk.motormila.app.ui.theme.MmShapes
import lk.motormila.app.ui.theme.MmSpacing
import lk.motormila.app.ui.theme.MmType

/**
 * `/delete-account`: explain what goes, then either delete now (signed in,
 * through `DELETE auth/me`) or send an emailed request (signed out), with the
 * retention note intact. Google Play requires this for an app with accounts.
 */
@Composable
fun AccountDeletionScreen(
    onBack: () -> Unit,
    onDeleted: () -> Unit,
    viewModel: AccountDeletionViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var started by rememberSaveable { mutableStateOf(false) }
    var typed by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var details by rememberSaveable { mutableStateOf("") }
    var emailConfirmed by rememberSaveable { mutableStateOf(false) }

    MmScreen(
        title = stringResource(R.string.acctdel_screen_title),
        onBack = onBack,
        largeTitle = false,
    ) {
        LazyColumn(
            Modifier.fillMaxSize().background(MmColors.current.background),
            contentPadding = mmScreenPadding(bottom = MmSpacing.section),
        ) {
            item(key = "hero") {
                MmCompactHero(
                    title = stringResource(R.string.acctdel_title),
                    accent = stringResource(R.string.acctdel_accent),
                    eyebrow = stringResource(R.string.acctdel_eyebrow),
                    body = stringResource(R.string.acctdel_body),
                )
            }

            if (state.deleted) {
                item(key = "deleted") {
                    MmSection(
                        title = stringResource(R.string.acctdel_done_title),
                        eyebrow = stringResource(R.string.acctdel_eyebrow),
                    ) {
                        SuccessPanel(
                            title = stringResource(R.string.acctdel_done_title),
                            body = state.deletedEmail?.let {
                                stringResource(R.string.acctdel_done_body_email, it)
                            } ?: stringResource(R.string.acctdel_done_body),
                            actionLabel = stringResource(R.string.acctdel_home),
                            onAction = onDeleted,
                        )
                    }
                }
                return@LazyColumn
            }

            item(key = "what-goes") {
                MmSection(
                    title = stringResource(R.string.acctdel_deleted_title),
                    eyebrow = stringResource(R.string.acctdel_eyebrow),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(MmSpacing.sm)) {
                        listOf(
                            R.string.acctdel_deleted_1,
                            R.string.acctdel_deleted_2,
                            R.string.acctdel_deleted_3,
                        ).forEach { res ->
                            Row {
                                Text(
                                    text = "•",
                                    style = MmType.current.bodyM,
                                    color = MmColors.current.brandText,
                                    modifier = Modifier.padding(end = MmSpacing.sm),
                                )
                                Text(
                                    text = stringResource(res),
                                    style = MmType.current.bodyM,
                                    color = MmColors.current.textSecondary,
                                )
                            }
                        }
                        Spacer(Modifier.height(MmSpacing.xs))
                        Text(
                            text = stringResource(
                                if (state.session == AccountSession.SIGNED_IN) {
                                    R.string.acctdel_instant_note
                                } else {
                                    R.string.acctdel_email_note
                                },
                            ),
                            style = MmType.current.bodyS,
                            color = MmColors.current.textTertiary,
                        )
                    }
                }
            }

            item(key = "retention") {
                MmSection(
                    title = stringResource(R.string.acctdel_retention_title),
                    topPadding = MmSpacing.xl,
                ) {
                    Text(
                        text = stringResource(R.string.acctdel_retention),
                        style = MmType.current.bodyM,
                        color = MmColors.current.textSecondary,
                    )
                }
            }

            if (state.session == AccountSession.SIGNED_OUT) {
                item(key = "email-request") {
                    val receipt = state.receipt
                    MmSection(
                        title = stringResource(R.string.acctdel_email_section),
                        eyebrow = stringResource(R.string.acctdel_eyebrow),
                        description = stringResource(R.string.acctdel_email_description),
                    ) {
                        if (receipt != null) {
                            SuccessPanel(
                                title = stringResource(R.string.acctdel_received_title),
                                body = stringResource(R.string.acctdel_received_ref, receipt.reference) +
                                    "\n\n" + stringResource(R.string.acctdel_received_body),
                                actionLabel = stringResource(R.string.acctdel_home),
                                onAction = onDeleted,
                            )
                        } else {
                            EmailRequestForm(
                                email = email,
                                onEmailChange = { email = it },
                                details = details,
                                onDetailsChange = { details = it },
                                confirmed = emailConfirmed,
                                onConfirmedChange = { emailConfirmed = it },
                                requesting = state.requesting,
                                error = state.requestError,
                                onSubmit = { viewModel.requestDeletion(email, details, emailConfirmed) },
                                onMail = { openMail(context, SupportContact.EMAIL) },
                            )
                        }
                    }
                }
            } else if (state.session == AccountSession.SIGNED_IN) {
                item(key = "self-serve") {
                    MmSection(
                        title = stringResource(R.string.acctdel_screen_title),
                        eyebrow = stringResource(R.string.acctdel_eyebrow),
                    ) {
                        SelfServeDeletion(
                            email = state.email,
                            started = started,
                            onStart = { started = true },
                            typed = typed,
                            onTypedChange = { typed = it },
                            password = password,
                            onPasswordChange = { password = it },
                            deleting = state.deleting,
                            failure = state.deleteFailure,
                            onCancel = {
                                started = false
                                typed = ""
                                password = ""
                            },
                            onDelete = { viewModel.deleteAccount(password) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SelfServeDeletion(
    email: String?,
    started: Boolean,
    onStart: () -> Unit,
    typed: String,
    onTypedChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    deleting: Boolean,
    failure: DeleteFailure?,
    onCancel: () -> Unit,
    onDelete: () -> Unit,
) {
    val c = MmColors.current
    Column(verticalArrangement = Arrangement.spacedBy(MmSpacing.md)) {
        if (!email.isNullOrBlank()) {
            Text(
                text = stringResource(R.string.acctdel_signed_in_as, email),
                style = MmType.current.caption,
                color = c.textTertiary,
            )
        }
        if (!started) {
            MmButton(
                text = stringResource(R.string.acctdel_start),
                onClick = onStart,
                style = MmButtonStyle.Destructive,
                size = MmButtonSize.Large,
                leadingIcon = Icons.Filled.DeleteOutline,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(MmShapes.sm)
                    .background(c.cautionContainer)
                    .padding(MmSpacing.md),
                verticalAlignment = Alignment.Top,
            ) {
                Icon(
                    imageVector = Icons.Filled.Warning,
                    contentDescription = null,
                    tint = c.onCaution,
                    modifier = Modifier.padding(top = 2.dp, end = 8.dp).size(18.dp),
                )
                Text(
                    text = stringResource(R.string.acctdel_warn),
                    style = MmType.current.bodyS,
                    color = c.onCaution,
                )
            }
            MmTextField(
                label = stringResource(R.string.acctdel_type_label, DELETE_CONFIRM_WORD),
                value = typed,
                onValueChange = onTypedChange,
                placeholder = DELETE_CONFIRM_WORD,
            )
            PasswordField(
                label = stringResource(R.string.acctdel_password) +
                    " " + stringResource(R.string.acctdel_password_optional),
                value = password,
                onValueChange = onPasswordChange,
            )
            failure?.let { fail ->
                Text(
                    text = stringResource(fail.messageRes()),
                    style = MmType.current.bodyS,
                    color = c.dealHigh,
                )
            }
            MmButton(
                text = stringResource(R.string.acctdel_confirm),
                onClick = onDelete,
                style = MmButtonStyle.Destructive,
                size = MmButtonSize.Large,
                leadingIcon = Icons.Filled.DeleteOutline,
                enabled = confirmsDeletion(typed) && !deleting,
                loading = deleting,
                modifier = Modifier.fillMaxWidth(),
            )
            MmButton(
                text = stringResource(R.string.acctdel_cancel),
                onClick = onCancel,
                style = MmButtonStyle.Secondary,
                enabled = !deleting,
            )
        }
    }
}

@Composable
private fun EmailRequestForm(
    email: String,
    onEmailChange: (String) -> Unit,
    details: String,
    onDetailsChange: (String) -> Unit,
    confirmed: Boolean,
    onConfirmedChange: (Boolean) -> Unit,
    requesting: Boolean,
    error: AccountRequestError?,
    onSubmit: () -> Unit,
    onMail: () -> Unit,
) {
    val c = MmColors.current
    Column(verticalArrangement = Arrangement.spacedBy(MmSpacing.md)) {
        MmTextField(
            label = stringResource(R.string.acctdel_account_email),
            value = email,
            onValueChange = onEmailChange,
            placeholder = stringResource(R.string.acctdel_email_hint),
            keyboardType = KeyboardType.Email,
        )
        MmTextField(
            label = stringResource(R.string.acctdel_details_optional, stringResource(R.string.acctdel_details)),
            value = details,
            onValueChange = onDetailsChange,
            singleLine = false,
            minLines = 3,
        )
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable(role = Role.Checkbox) { onConfirmedChange(!confirmed) },
            verticalAlignment = Alignment.Top,
        ) {
            Checkbox(
                checked = confirmed,
                onCheckedChange = null,
                colors = CheckboxDefaults.colors(
                    checkedColor = c.brand,
                    checkmarkColor = c.textOnBrand,
                    uncheckedColor = c.outlineStrong,
                ),
            )
            Text(
                text = stringResource(R.string.acctdel_email_confirm),
                style = MmType.current.bodyS,
                color = c.textPrimary,
                modifier = Modifier.padding(start = 4.dp, top = 12.dp),
            )
        }
        error?.let { fail ->
            Text(
                text = stringResource(fail.messageRes()),
                style = MmType.current.bodyS,
                color = c.dealHigh,
            )
        }
        MmButton(
            text = stringResource(R.string.acctdel_request),
            onClick = onSubmit,
            size = MmButtonSize.Large,
            enabled = !requesting,
            loading = requesting,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.acctdel_mail_note),
                style = MmType.current.caption,
                color = c.textTertiary,
            )
        }
        Text(
            text = SupportContact.EMAIL,
            style = MmType.current.labelS,
            color = c.brandText,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clickable(role = Role.Button) { onMail() }
                .padding(vertical = 14.dp),
        )
    }
}

@Composable
private fun PasswordField(label: String, value: String, onValueChange: (String) -> Unit) {
    val c = MmColors.current
    Column(Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MmType.current.label,
            color = c.textSecondary,
            modifier = Modifier.padding(bottom = MmSpacing.xs),
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            textStyle = MmType.current.bodyL.copy(color = c.textPrimary),
            shape = MmShapes.sm,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = c.surfaceRaised,
                unfocusedContainerColor = c.surfaceRaised,
                focusedBorderColor = c.brand,
                unfocusedBorderColor = c.outline,
                cursorColor = c.brand,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun SuccessPanel(
    title: String,
    body: String,
    actionLabel: String,
    onAction: () -> Unit,
) {
    val c = MmColors.current
    Column(
        Modifier
            .fillMaxWidth()
            .clip(MmShapes.lg)
            .background(c.dealGoodContainer)
            .border(1.dp, c.dealGood.copy(alpha = 0.35f), MmShapes.lg)
            .padding(MmSpacing.cardPadding),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = c.dealGood,
                modifier = Modifier.padding(end = 8.dp).size(18.dp),
            )
            Text(title, style = MmType.current.label, color = c.dealGood)
        }
        Spacer(Modifier.height(MmSpacing.sm))
        Text(body, style = MmType.current.bodyS, color = c.textPrimary)
        Spacer(Modifier.height(MmSpacing.lg))
        MmButton(text = actionLabel, onClick = onAction, style = MmButtonStyle.Secondary)
    }
}

@androidx.annotation.StringRes
private fun DeleteFailure.messageRes(): Int = when (this) {
    DeleteFailure.UNAUTHENTICATED -> R.string.acctdel_err_auth
    DeleteFailure.WRONG_PASSWORD -> R.string.acctdel_err_password
    DeleteFailure.MANAGED -> R.string.acctdel_err_managed
    DeleteFailure.NOT_FOUND -> R.string.acctdel_err_notfound
    DeleteFailure.RATE_LIMITED -> R.string.acctdel_err_rate
    DeleteFailure.UNAVAILABLE -> R.string.acctdel_err_unavailable
    DeleteFailure.UNKNOWN -> R.string.acctdel_err_unknown
}

@androidx.annotation.StringRes
private fun AccountRequestError.messageRes(): Int = when (this) {
    AccountRequestError.Email -> R.string.acctdel_err_email
    AccountRequestError.Confirm -> R.string.acctdel_err_confirm
    AccountRequestError.Offline -> R.string.acctdel_err_send
    AccountRequestError.RateLimited -> R.string.lead_err_rate
    AccountRequestError.Unavailable -> R.string.acctdel_err_send
    AccountRequestError.Invalid -> R.string.acctdel_err_email
    AccountRequestError.Failed -> R.string.acctdel_err_send
}

private fun openMail(context: android.content.Context, address: String) {
    runCatching { context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$address"))) }
}
