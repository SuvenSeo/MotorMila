package lk.motormila.app.ui.leads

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
import retrofit2.HttpException

enum class LeadPartnersState { LOADING, READY, FAILED }

data class LeadRequestUiState(
    val kind: LeadKind = LeadKind.FINANCE,
    val partners: List<LeadPartner> = emptyList(),
    val partnersState: LeadPartnersState = LeadPartnersState.LOADING,
    val submitting: Boolean = false,
    val error: LeadError? = null,
    val receipt: LeadReceipt? = null,
)

/**
 * One form, three kinds (`/finance`, `/inspection`, `/insurance`): loads who a
 * request would be shared with, validates the same three fields the web form
 * does, and posts the lead with its consent version.
 */
@HiltViewModel
class LeadRequestViewModel @Inject constructor(
    private val repository: LeadRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(LeadRequestUiState())
    val state: StateFlow<LeadRequestUiState> = _state.asStateFlow()

    private var loadedKind: LeadKind? = null

    /** Called once the screen knows its kind; reloads partners only when the kind changes. */
    fun start(kind: LeadKind) {
        _state.update { if (it.kind == kind) it else it.copy(kind = kind, receipt = null, error = null) }
        if (loadedKind != kind) {
            loadedKind = kind
            loadPartners(kind)
        }
    }

    fun retryPartners() {
        loadedKind = null
        loadPartners(_state.value.kind)
    }

    private fun loadPartners(kind: LeadKind) {
        loadedKind = kind
        _state.update {
            it.copy(kind = kind, partners = emptyList(), partnersState = LeadPartnersState.LOADING)
        }
        viewModelScope.launch {
            runCatching { repository.partners(kind) }
                .onSuccess { partners ->
                    _state.update {
                        if (it.kind == kind) it.copy(partners = partners, partnersState = LeadPartnersState.READY) else it
                    }
                }
                .onFailure {
                    _state.update {
                        if (it.kind == kind) it.copy(partnersState = LeadPartnersState.FAILED) else it
                    }
                }
        }
    }

    fun submit(form: LeadForm) {
        val current = _state.value
        if (current.submitting || current.receipt != null || current.partnersState != LeadPartnersState.READY) return
        val field = leadFieldError(form)
        if (field != null) {
            _state.update { it.copy(error = LeadError.Field(field)) }
            return
        }
        _state.update { it.copy(submitting = true, error = null) }
        val body = leadRequestBody(current.kind, form, current.partners.map { it.id })
        viewModelScope.launch {
            runCatching { repository.submit(body) }
                .onSuccess { receipt ->
                    _state.update { it.copy(submitting = false, receipt = receipt) }
                }
                .onFailure { failure ->
                    _state.update { it.copy(submitting = false, error = failure.leadError()) }
                    if (failure.leadError() == LeadError.PartnersChanged) retryPartners()
                }
        }
    }

    /** Start over on the same kind after a receipt or a failure. */
    fun reset() {
        _state.update { it.copy(receipt = null, error = null) }
    }

    private fun Throwable.leadError(): LeadError = when (this) {
        is HttpException -> leadErrorForStatus(code())
        is IOException -> LeadError.Offline
        else -> LeadError.Failed
    }
}
