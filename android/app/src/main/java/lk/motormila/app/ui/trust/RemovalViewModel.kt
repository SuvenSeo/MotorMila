package lk.motormila.app.ui.trust

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import lk.motormila.app.core.network.ErrorMapper

data class RemovalUiState(
    val sending: Boolean = false,
    /** A field the form is still missing, held until the user fixes it. */
    val issue: RemovalIssue? = null,
    /** A failed send, already mapped to a sentence the screen can show. */
    val error: String? = null,
    val receipt: RemovalReceiptDto? = null,
)

@HiltViewModel
class RemovalViewModel @Inject constructor(
    private val repository: RemovalRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(RemovalUiState())
    val state: StateFlow<RemovalUiState> = _state.asStateFlow()

    fun submit(draft: RemovalDraft) {
        if (_state.value.sending) return
        val issue = draft.issue()
        if (issue != null) {
            _state.update { it.copy(issue = issue, error = null) }
            return
        }
        _state.update { it.copy(sending = true, issue = null, error = null) }
        viewModelScope.launch {
            try {
                val receipt = repository.submit(draft)
                _state.update { it.copy(sending = false, receipt = receipt) }
            } catch (t: Throwable) {
                if (t is kotlinx.coroutines.CancellationException) throw t
                _state.update { it.copy(sending = false, error = ErrorMapper.map(t).message) }
            }
        }
    }

    /** After the user edits a field, drop the stale complaint about it. */
    fun clearIssue() {
        if (_state.value.issue != null) _state.update { it.copy(issue = null) }
    }
}
