package lk.motormila.app.ui.account

/**
 * Account deletion, ported from the web's `src/components/account/SelfServeDeletion.tsx`
 * and `src/pages/AccountDeletion.tsx`.
 *
 * Two routes to the same outcome: a signed-in user deletes through
 * `DELETE auth/me` with a typed confirmation, and a signed-out user asks by
 * email through `POST legal/account-deletion`, exactly as the page does.
 */

/** The word the web requires typed before a signed-in account can be deleted. */
const val DELETE_CONFIRM_WORD = "DELETE"

/** True when the typed confirmation matches the word, ignoring case and padding. */
fun confirmsDeletion(typed: String): Boolean =
    typed.trim().uppercase() == DELETE_CONFIRM_WORD

/** The web's `/^[^\s@]+@[^\s@]+\.[^\s@]+$/`, used only for the emailed request. */
private val EMAIL_SHAPE = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")

fun isEmailAddress(value: String): Boolean = EMAIL_SHAPE.matches(value.trim())

/** Why a signed-in deletion failed. Nothing was deleted for any of these. */
enum class DeleteFailure { UNAUTHENTICATED, WRONG_PASSWORD, MANAGED, NOT_FOUND, RATE_LIMITED, UNAVAILABLE, UNKNOWN }

/**
 * `DELETE auth/me` status → failure, matching the web's `codeFor()` in
 * `src/lib/accountApi.ts` (401 session, 403 password, 404 gone, 409 managed,
 * 429 throttled, 5xx unavailable).
 */
fun deleteFailureForStatus(status: Int): DeleteFailure = when (status) {
    401 -> DeleteFailure.UNAUTHENTICATED
    403 -> DeleteFailure.WRONG_PASSWORD
    404 -> DeleteFailure.NOT_FOUND
    409 -> DeleteFailure.MANAGED
    429 -> DeleteFailure.RATE_LIMITED
    502, 503, 504 -> DeleteFailure.UNAVAILABLE
    else -> DeleteFailure.UNKNOWN
}

/** Why an emailed deletion request failed — none of these submits a request. */
sealed interface AccountRequestError {
    data object Email : AccountRequestError
    data object Confirm : AccountRequestError
    data object Offline : AccountRequestError
    data object RateLimited : AccountRequestError
    data object Unavailable : AccountRequestError
    data object Invalid : AccountRequestError
    data object Failed : AccountRequestError
}

fun accountRequestErrorForStatus(status: Int): AccountRequestError = when (status) {
    422 -> AccountRequestError.Invalid
    429 -> AccountRequestError.RateLimited
    in 500..599 -> AccountRequestError.Unavailable
    else -> AccountRequestError.Failed
}
