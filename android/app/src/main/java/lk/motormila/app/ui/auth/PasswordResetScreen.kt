package lk.motormila.app.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import lk.motormila.app.R
import lk.motormila.app.data.remote.MotormilaApiService
import lk.motormila.app.data.remote.dto.EmailOnlyRequestDto
import lk.motormila.app.data.remote.dto.ResetPasswordRequestDto
import lk.motormila.app.ui.components.MmButton
import lk.motormila.app.ui.components.MmButtonStyle
import lk.motormila.app.ui.kit.MmCompactHero
import lk.motormila.app.ui.kit.MmMethodBlock
import lk.motormila.app.ui.theme.MmColors
import lk.motormila.app.ui.theme.MmShapes
import lk.motormila.app.ui.theme.MmSpacing
import lk.motormila.app.ui.theme.MmType
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

/**
 * Password recovery, natively.
 *
 * Two modes on one screen, because they are two halves of one flow:
 * - [Mode.REQUEST] takes the account email, asks the backend for a single-use
 *   link, and says the same thing whether or not the address exists (the
 *   backend never reveals which).
 * - [Mode.RESET] takes the emailed token (arrives as a `motormila://reset-password`
 *   deep link) and the new password.
 *
 * Neither mode traps the reader: a failure states what happened and leaves the
 * form usable.
 */
enum class PasswordResetMode { REQUEST, RESET }

@Composable
fun PasswordResetScreen(
    mode: PasswordResetMode,
    onBack: () -> Unit,
    onDone: () -> Unit,
    token: String? = null,
    viewModel: PasswordResetViewModel = hiltViewModel(),
) {
    val api = viewModel.api
    val c = MmColors.current
    val scope = rememberCoroutineScope()
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirm by rememberSaveable { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var sent by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val emailOk = android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()
    val passwordOk = password.length >= 8
    val matches = password == confirm

    val passwordSupport: (@Composable () -> Unit)? =
        if (password.isNotEmpty() && !passwordOk) {
            { Text(stringResource(R.string.reset_password_short)) }
        } else {
            null
        }
    val confirmSupport: (@Composable () -> Unit)? =
        if (confirm.isNotEmpty() && !matches) {
            { Text(stringResource(R.string.reset_no_match)) }
        } else {
            null
        }

    val container = TextFieldDefaults.colors(
        focusedContainerColor = c.surfaceRaised,
        unfocusedContainerColor = c.surfaceRaised,
        focusedTextColor = c.textPrimary,
        unfocusedTextColor = c.textPrimary,
        cursorColor = c.brandText,
        focusedIndicatorColor = c.brandText,
        unfocusedIndicatorColor = c.outlineStrong,
    )

    lk.motormila.app.ui.common.MmScreen(
        title = "",
        showBack = true,
        onBack = onBack,
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = MmSpacing.gutter),
            verticalArrangement = Arrangement.spacedBy(MmSpacing.md),
        ) {
            MmCompactHero(
                title = stringResource(
                    if (mode == PasswordResetMode.REQUEST) R.string.reset_title_request else R.string.reset_title_reset,
                ),
                accent = stringResource(
                    if (mode == PasswordResetMode.REQUEST) R.string.reset_accent_request else R.string.reset_accent_reset,
                ),
                eyebrow = stringResource(R.string.reset_eyebrow),
                body = stringResource(
                    if (mode == PasswordResetMode.REQUEST) R.string.reset_body_request else R.string.reset_body_reset,
                ),
            )

            when {
                sent && mode == PasswordResetMode.REQUEST -> {
                    Text(
                        text = stringResource(R.string.reset_sent_body, email.trim()),
                        style = MmType.current.bodyM,
                        color = c.textSecondary,
                    )
                    MmButton(
                        text = stringResource(R.string.reset_back_to_sign_in),
                        onClick = onDone,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                mode == PasswordResetMode.REQUEST -> {
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it; error = null },
                        label = { Text(stringResource(R.string.reset_email_label)) },
                        singleLine = true,
                        shape = MmShapes.sm,
                        colors = container,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Done,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    error?.let { Text(it, style = MmType.current.bodyS, color = c.danger) }
                    MmButton(
                        text = stringResource(R.string.reset_send_link),
                        onClick = {
                            if (!emailOk) {
                                error = null
                                return@MmButton
                            }
                            busy = true
                            scope.launch {
                                runCatching { api.forgotPassword(EmailOnlyRequestDto(email.trim())) }
                                    .onSuccess { sent = true }
                                    .onFailure {
                                        error = it.message ?: ""
                                    }
                                busy = false
                            }
                        },
                        enabled = emailOk && !busy,
                        loading = busy,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    MmButton(
                        text = stringResource(R.string.reset_cancel),
                        onClick = onBack,
                        style = MmButtonStyle.Ghost,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                else -> {
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it; error = null },
                        label = { Text(stringResource(R.string.reset_new_password_label)) },
                        singleLine = true,
                        shape = MmShapes.sm,
                        colors = container,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Next,
                        ),
                        supportingText = passwordSupport,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = confirm,
                        onValueChange = { confirm = it; error = null },
                        label = { Text(stringResource(R.string.reset_confirm_label)) },
                        singleLine = true,
                        shape = MmShapes.sm,
                        colors = container,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done,
                        ),
                        supportingText = confirmSupport,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    error?.let { Text(it, style = MmType.current.bodyS, color = c.danger) }
                    MmButton(
                        text = stringResource(R.string.reset_save_password),
                        onClick = {
                            val value = token ?: return@MmButton
                            busy = true
                            scope.launch {
                                runCatching {
                                    api.resetPassword(ResetPasswordRequestDto(token = value, password = password))
                                }
                                    .onSuccess { onDone() }
                                    .onFailure { error = it.message ?: "" }
                                busy = false
                            }
                        },
                        enabled = passwordOk && matches && !busy && !token.isNullOrBlank(),
                        loading = busy,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (token.isNullOrBlank()) {
                        Text(
                            text = stringResource(R.string.reset_missing_token),
                            style = MmType.current.bodyS,
                            color = c.danger,
                        )
                    }
                }
            }

            Spacer(Modifier.height(MmSpacing.lg))
            MmMethodBlock(
                title = stringResource(R.string.reset_how_title),
                steps = listOf(
                    stringResource(R.string.reset_how_step_1),
                    stringResource(R.string.reset_how_step_2),
                    stringResource(R.string.reset_how_step_3),
                ),
            )
            Spacer(Modifier.height(MmSpacing.section))
        }
    }
}

/** Carries the one dependency this flow needs; the screen stays stateless above it. */
@HiltViewModel
class PasswordResetViewModel @Inject constructor(
    val api: MotormilaApiService,
) : androidx.lifecycle.ViewModel()
