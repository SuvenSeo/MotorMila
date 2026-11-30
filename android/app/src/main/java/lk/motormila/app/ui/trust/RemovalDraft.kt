package lk.motormila.app.ui.trust

/**
 * The listing-removal request, as the web form builds it
 * (`src/pages/RemovalRequest.tsx`): the same fields, the same six reasons and
 * four requester roles, the same three checks before sending.
 *
 * Pure Kotlin so the validation the form runs is unit-tested, and so the JSON
 * payload mirrors `backend/app/routers/legal_requests.py::RemovalCreate`.
 */
data class RemovalDraft(
    val listingUrl: String = "",
    val reason: RemovalReason = RemovalReason.MY_LISTING,
    val role: RemovalRole = RemovalRole.SELLER,
    val details: String = "",
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val confirmed: Boolean = false,
) {

    /** Why the request cannot be sent yet, or null when it can. */
    fun issue(): RemovalIssue? = when {
        !URL_RE.matches(listingUrl.trim()) -> RemovalIssue.URL
        !EMAIL_RE.matches(email.trim()) -> RemovalIssue.EMAIL
        !confirmed -> RemovalIssue.CONFIRM
        else -> null
    }

    /** The two entry points on the web form, each of which pre-picks a reason and a role. */
    fun choosePath(path: RemovalPath): RemovalDraft = copy(
        reason = if (path == RemovalPath.MY_DATA) RemovalReason.PERSONAL_DATA else RemovalReason.MY_LISTING,
        role = if (path == RemovalPath.MY_DATA) RemovalRole.PICTURED_PERSON else RemovalRole.SELLER,
    )

    fun forServer(): RemovalRequestDto = RemovalRequestDto(
        listingUrl = listingUrl.trim(),
        reason = reason.wire,
        requesterRole = role.wire,
        details = details.trim().ifBlank { null },
        name = name.trim().ifBlank { null },
        email = email.trim(),
        phone = phone.trim().ifBlank { null },
        confirmAccurate = true,
    )

    companion object {
        /** Same shape the web form requires: a full link, nothing after it. */
        val URL_RE = Regex("""^https?://\S+$""", RegexOption.IGNORE_CASE)
        val EMAIL_RE = Regex("""^[^\s@]+@[^\s@]+\.[^\s@]+$""")
    }
}

/** What the form still needs before it can send. */
enum class RemovalIssue { URL, EMAIL, CONFIRM }

enum class RemovalPath { LISTING, MY_DATA }

/**
 * True when [path] is the current choice. The web derives this from the
 * reason rather than storing it: personal-data and copyright reasons belong
 * to "My data", everything else to "A listing".
 */
fun RemovalPath.matches(reason: RemovalReason): Boolean = when (this) {
    RemovalPath.MY_DATA -> reason == RemovalReason.PERSONAL_DATA || reason == RemovalReason.COPYRIGHT
    RemovalPath.LISTING -> reason != RemovalReason.PERSONAL_DATA && reason != RemovalReason.COPYRIGHT
}

/** The reasons the backend accepts (`RemovalReason` in legal_requests.py). */
enum class RemovalReason(val wire: String) {
    MY_LISTING("my_listing"),
    PERSONAL_DATA("personal_data"),
    COPYRIGHT("copyright"),
    SOLD_OR_OUTDATED("sold_or_outdated"),
    INACCURATE("inaccurate"),
    OTHER("other"),
}

/** The requester roles the backend accepts (`requester_role`). */
enum class RemovalRole(val wire: String) {
    SELLER("seller"),
    RIGHTS_HOLDER("rights_holder"),
    PICTURED_PERSON("pictured_person"),
    OTHER("other"),
}
