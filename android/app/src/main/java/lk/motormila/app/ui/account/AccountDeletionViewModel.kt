package lk.motormila.app.ui.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import lk.motormila.app.domain.repository.AuthRepository
import retrofit2.HttpException

enum class AccountSession { UNKNOWN, SIGNED_IN, SIGNED_OUT }

data class AccountDeletionUiState(
    val session: AccountSession = AccountSession.UNKNOWN,
    val email: String? = null,
    val deleting: Boolean = false,
    val deleted: Boolean = false,
    val deletedEmail: String? = null,
    val deleteFailure: DeleteFailure? = null,
    val requesting: Boolean = false,
    val receipt: LegalReceiptDto? = null,
    val requestError: AccountRequestError? = null,
)

/**
 * Signed-in users delete through the app's existing `DELETE auth/me` path
 * ([AuthRepository.deleteAccount] also signs out, clears account caches and
 * stops background work). Signed-out users get the emailed request route.
 */
@HiltViewModel
class AccountDeletionViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val legalRepository: AccountLegalRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(AccountDeletionUiState())
    val state: StateFlow<AccountDeletionUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            authRepository.session().collect { session ->
                _state.update {
                    it.copy(
                        session = if (session == null) AccountSession.SIGNED_OUT else AccountSession.SIGNED_IN,
                        email = session?.email ?: it.email,
                    )
                }
            }
        }
    }

    fun deleteAccount(password: String) {
        val current = _state.value
        if (current.deleting || current.deleted) return
        _state.update { it.copy(deleting = true, deleteFailure = null) }
        viewModelScope.launch {
            runCatching { authRepository.deleteAccount(password.trim().ifBlank { null }) }
                .onSuccess {
                    _state.update {
                        it.copy(deleting = false, deleted = true, deletedEmail = it.email)
                    }
                }
                .onFailure { failure ->
                    _state.update {
                        it.copy(deleting = false, deleteFailure = failure.deleteFailure())
                    }
                }
        }
    }

    fun requestDeletion(email: String, details: String, confirmed: Boolean) {
        val current = _state.value
        if (current.requesting || current.receipt != null) return
        if (!isEmailAddress(email)) {
            _state.update { it.copy(requestError = AccountRequestError.Email) }
            return
        }
        if (!confirmed) {
            _state.update { it.copy(requestError = AccountRequestError.Confirm) }
            return
        }
        _state.update { it.copy(requesting = true, requestError = null) }
        viewModelScope.launch {
            runCatching { legalRepository.requestAccountDeletion(email, details) }
                .onSuccess { receipt -> _state.update { it.copy(requesting = false, receipt = receipt) } }
                .onFailure { failure ->
                    _state.update { it.copy(requesting = false, requestError = failure.requestError()) }
                }
        }
    }

    private fun Throwable.deleteFailure(): DeleteFailure = when (this) {
        is HttpException -> deleteFailureForStatus(code())
        is IOException -> DeleteFailure.UNAVAILABLE
        else -> DeleteFailure.UNKNOWN
    }

    private fun Throwable.requestError(): AccountRequestError = when (this) {
        is HttpException -> accountRequestErrorForStatus(code())
        is IOException -> AccountRequestError.Offline
        else -> AccountRequestError.Failed
    }
}
