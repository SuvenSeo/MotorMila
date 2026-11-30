package lk.motormila.app.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import lk.motormila.app.R
import lk.motormila.app.ui.common.MmScreen
import lk.motormila.app.ui.components.MmButton
import lk.motormila.app.ui.components.MmButtonStyle
import lk.motormila.app.ui.components.OfflineBanner
import lk.motormila.app.ui.kit.MmCompactHero
import lk.motormila.app.ui.kit.MmHairline
import lk.motormila.app.ui.theme.MmColors
import lk.motormila.app.ui.theme.MmHaptics
import lk.motormila.app.ui.theme.MmMotion
import lk.motormila.app.ui.theme.MmShapes
import lk.motormila.app.ui.theme.MmSpacing
import lk.motormila.app.ui.theme.MmType

@Composable
fun LoginScreen(
    onLoggedIn: () -> Unit,
    onBrowse: () -> Unit = {},
    onBiometricAuth: (onSuccess: () -> Unit, onError: (String) -> Unit) -> Unit,
    onForgotPassword: (() -> Unit)? = null,
    viewModel: AuthViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snacks = remember { SnackbarHostState() }
    val reducedMotion = MmMotion.reduced
    val haptics = MmHaptics.current
    val scope = rememberCoroutineScope()
    var passwordVisible by remember { mutableStateOf(false) }
    val colors = MmColors.current
    val accountLabel = stringResource(R.string.settings_account)
    val loginLabel = stringResource(R.string.v19_auth_tab_login)
    val signupLabel = stringResource(R.string.v19_auth_create_account)
    val title = if (state.isSignupTab) signupLabel else loginLabel
    val forgotPasswordMessage = stringResource(R.string.login_forgot_password_message)

    val showError = state.error != null
    val emailMissing = showError && state.email.isBlank()
    val passwordMissing = showError && state.password.isBlank()
    val inviteMissing = showError && !emailMissing && !passwordMissing &&
        state.isSignupTab && !state.selfSignupEnabled && state.inviteToken.isBlank()
    val passwordTooShort = showError && !emailMissing && !passwordMissing && !inviteMissing &&
        state.isSignupTab && state.password.length < 8

    LaunchedEffect(state.loggedIn) {
        if (state.loggedIn) {
            if (!reducedMotion) haptics.save()
            viewModel.onEvent(AuthUiEvent.ConsumeLoggedIn)
            onLoggedIn()
        }
    }
    LaunchedEffect(state.shakeToken) {
        if (state.error != null && !reducedMotion) haptics.reject()
    }

    MmScreen(title = accountLabel, snackbarHostState = snacks, largeTitle = false) {
        Column(
            Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.widthIn(max = 480.dp).fillMaxWidth()) {
                MmCompactHero(title = title, eyebrow = accountLabel)
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = MmSpacing.gutter)
                        .padding(bottom = MmSpacing.section),
                    verticalArrangement = Arrangement.spacedBy(MmSpacing.md),
                ) {
                    OfflineBanner(visible = state.offline)
                    state.sessionEmail?.let { email ->
                        Text(
                            stringResource(
                                if (state.sessionExpired) R.string.v19_auth_session_expired
                                else R.string.v19_auth_last_signed_in,
                                email,
                            ),
                            style = MmType.current.bodyS,
                            color = colors.textSecondary,
                        )
                    }
                    if (state.isSignupTab) {
                        AuthField(
                            label = stringResource(R.string.ui_auth_name),
                            value = state.name,
                            onChange = { viewModel.onEvent(AuthUiEvent.NameChanged(it)) },
                        )
                    }
                    AuthField(
                        label = stringResource(R.string.ui_auth_email),
                        value = state.email,
                        onChange = { viewModel.onEvent(AuthUiEvent.EmailChanged(it)) },
                        keyboardType = KeyboardType.Email,
                        error = if (emailMissing) stringResource(R.string.account_v3_email_required) else null,
                    )
                    AuthField(
                        label = stringResource(R.string.account_delete_password),
                        value = state.password,
                        onChange = { viewModel.onEvent(AuthUiEvent.PasswordChanged(it)) },
                        keyboardType = KeyboardType.Password,
                        error = when {
                            passwordMissing -> stringResource(R.string.account_v3_password_required)
                            passwordTooShort -> stringResource(R.string.v19_auth_err_password_short)
                            else -> null
                        },
                        transformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = stringResource(
                                        if (passwordVisible) R.string.v19_auth_hide_password
                                        else R.string.v19_auth_show_password,
                                    ),
                                    tint = colors.textSecondary,
                                )
                            }
                        },
                    )
                    if (state.isSignupTab) {
                        AuthField(
                            label = stringResource(R.string.ui_auth_invite_token),
                            value = state.inviteToken,
                            onChange = { viewModel.onEvent(AuthUiEvent.InviteTokenChanged(it)) },
                            error = if (inviteMissing) stringResource(R.string.v19_auth_err_invite_required) else null,
                            hint = if (state.selfSignupEnabled) {
                                stringResource(R.string.v19_auth_invite_optional, state.selfSignupTrialDays)
                            } else {
                                stringResource(R.string.v19_auth_invite_required_hint)
                            },
                        )
                    }
                    if (!emailMissing && !passwordMissing && !inviteMissing && !passwordTooShort) {
                        state.error?.let {
                            Text(
                                it,
                                style = MmType.current.bodyS,
                                color = colors.danger,
                                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                            )
                        }
                    }
                    MmButton(
                        text = if (state.isSignupTab && state.selfSignupEnabled && state.inviteToken.isBlank()) {
                            stringResource(R.string.v19_auth_start_trial, state.selfSignupTrialDays)
                        } else {
                            title
                        },
                        onClick = { viewModel.onEvent(AuthUiEvent.Submit) },
                        loading = state.loading,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (state.offline && showError && !state.loading) {
                        MmButton(
                            text = stringResource(R.string.v19_auth_retry_offline),
                            onClick = { viewModel.onEvent(AuthUiEvent.Retry) },
                            style = MmButtonStyle.Ghost,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    MmHairline()
                    Text(
                        stringResource(R.string.login_invite_hint),
                        style = MmType.current.bodyS,
                        color = colors.textSecondary,
                    )
                    Column {
                        MmButton(
                            text = if (state.isSignupTab) loginLabel else stringResource(R.string.v19_auth_tab_signup),
                            onClick = { viewModel.onEvent(AuthUiEvent.TabChanged(!state.isSignupTab)) },
                            style = MmButtonStyle.Ghost,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        MmButton(
                            text = stringResource(R.string.login_forgot_password),
                            onClick = {
                                if (onForgotPassword != null) {
                                    onForgotPassword()
                                } else {
                                    scope.launch { snacks.showSnackbar(forgotPasswordMessage) }
                                }
                            },
                            style = MmButtonStyle.Ghost,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        MmButton(
                            text = stringResource(R.string.login_browse_market),
                            onClick = onBrowse,
                            style = MmButtonStyle.Ghost,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    keyboardType: KeyboardType = KeyboardType.Text,
    error: String? = null,
    hint: String? = null,
    transformation: VisualTransformation = VisualTransformation.None,
    trailingIcon: (@Composable () -> Unit)? = null,
) {
    val colors = MmColors.current
    Column(verticalArrangement = Arrangement.spacedBy(MmSpacing.xs)) {
        Text(label, style = MmType.current.label, color = colors.textPrimary)
        OutlinedTextField(
            value = value,
            onValueChange = onChange,
            singleLine = true,
            textStyle = MmType.current.bodyM,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            visualTransformation = transformation,
            trailingIcon = trailingIcon,
            isError = error != null,
            shape = MmShapes.sm,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = colors.surfaceRaised,
                unfocusedContainerColor = colors.surfaceRaised,
                errorContainerColor = colors.surfaceRaised,
                focusedTextColor = colors.textPrimary,
                unfocusedTextColor = colors.textPrimary,
                errorTextColor = colors.textPrimary,
                focusedBorderColor = colors.brand,
                unfocusedBorderColor = colors.outlineStrong,
                errorBorderColor = colors.danger,
                cursorColor = colors.brand,
                errorCursorColor = colors.danger,
            ),
            modifier = Modifier.fillMaxWidth().heightIn(min = MmSpacing.touch)
                .semantics { contentDescription = label },
        )
        (error ?: hint)?.let {
            Text(
                it,
                style = MmType.current.bodyS,
                color = if (error == null) colors.textSecondary else colors.danger,
                modifier = if (error == null) Modifier else Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}
