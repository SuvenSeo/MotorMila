package lk.motormila.app.ui.afford

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import lk.motormila.app.core.network.runCatchingWithTimeout
import lk.motormila.app.domain.model.Listing
import lk.motormila.app.domain.repository.ListingQuery
import lk.motormila.app.domain.repository.ListingRepository

const val AFFORD_RAIL_SIZE = 8

data class AffordRailState(
    /** Price ceiling the rail was loaded for (rounded to Rs 50,000). 0 = nothing fits. */
    val ceilingLkr: Long = 0L,
    val listings: List<Listing> = emptyList(),
    val total: Int = 0,
    val loading: Boolean = false,
)

/**
 * The "what you can buy in this band" rail: the registered-car ceiling from the
 * calculation, rounded up to Rs 50,000 exactly as the web does, then asked of
 * the live inventory (`price_max`, used, best match).
 */
@HiltViewModel
class AffordViewModel @Inject constructor(
    private val listings: ListingRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(AffordRailState())
    val state: StateFlow<AffordRailState> = _state.asStateFlow()

    private var loadJob: Job? = null
    private var requested: Long = -1L

    fun loadFor(maxPriceLkr: Long) {
        val ceiling = affordRailCeiling(maxPriceLkr)
        if (ceiling == requested) return
        requested = ceiling
        loadJob?.cancel()
        if (ceiling <= 0L) {
            _state.value = AffordRailState()
            return
        }
        loadJob = viewModelScope.launch {
            _state.update { it.copy(ceilingLkr = ceiling, loading = true) }
            // Same 450 ms pause as the web, so typing a budget doesn't fire a request per keystroke.
            delay(450)
            val query = ListingQuery(
                priceMax = ceiling.toDouble(),
                condition = "used",
                sort = "best_match",
            )
            val page = async { runCatchingWithTimeout { listings.searchPage(query, page = 1, size = AFFORD_RAIL_SIZE) } }
            val total = async { runCatchingWithTimeout { listings.count(query) } }
            val rows = page.await().getOrDefault(emptyList())
            val count = total.await().getOrNull() ?: rows.size
            _state.update {
                it.copy(
                    ceilingLkr = ceiling,
                    listings = rows,
                    total = count,
                    loading = false,
                )
            }
        }
    }
}
