package lk.motormila.app.ui.leads

/**
 * The lead-request vocabulary, ported from the web's `src/lib/leadConsent.ts`
 * and `src/components/money/LeadRequestForm.tsx`.
 *
 * The consent text and version are the legal record: the backend stores the
 * exact English string a person agreed to (`CONSENT_TEXTS` in
 * backend/app/routers/leads.py). They are therefore data constants, not
 * translatable UI copy, and must stay byte-identical to the web's.
 */
enum class LeadKind(val wire: String) {
    FINANCE("finance"),
    INSPECTION("inspection"),
    INSURANCE("insurance");

    companion object {
        /** Unknown kinds fall back to finance so a bad route still renders a working form. */
        fun fromWire(value: String?): LeadKind =
            entries.firstOrNull { it.wire == value?.trim()?.lowercase() } ?: FINANCE
    }
}

data class LeadConsent(val version: String, val text: String)

object LeadConsents {
    val finance = LeadConsent(
        version = "finance-v1",
        text = "I agree that MotorMila may store my name, phone number and the details above and share them with " +
            "the leasing or finance partner(s) listed on this form so they can contact me about a quote. " +
            "Partners are independent companies; MotorMila does not lend money or approve credit. " +
            "I can withdraw consent or ask for my data to be deleted at any time by emailing the privacy contact " +
            "in the Privacy Policy.",
    )

    val inspection = LeadConsent(
        version = "inspection-v1",
        text = "I agree that MotorMila may store my name, phone number and the details above and share them with " +
            "the inspection partner listed on this form so they can arrange the inspection with me. " +
            "The inspection is carried out by the partner, not by MotorMila. I can withdraw consent or ask for " +
            "my data to be deleted at any time.",
    )

    val insurance = LeadConsent(
        version = "insurance-v1",
        text = "I agree that MotorMila may store my name, phone number and the details above and pass them to the " +
            "licensed insurance broker listed on this form so they can contact me with a quote. MotorMila is not " +
            "an insurer or insurance broker and does not give insurance advice. I can withdraw consent or ask for " +
            "my data to be deleted at any time.",
    )

    fun forKind(kind: LeadKind): LeadConsent = when (kind) {
        LeadKind.FINANCE -> finance
        LeadKind.INSPECTION -> inspection
        LeadKind.INSURANCE -> insurance
    }

    /** The web form's `source_page` for this kind (`/finance`, `/inspection`, `/insurance`). */
    fun sourcePage(kind: LeadKind): String = "/" + kind.wire
}

/** Everything the form collects, exactly as typed. Pure data, no Android types. */
data class LeadForm(
    val name: String = "",
    val phone: String = "",
    val email: String = "",
    val district: String = "",
    val vehicle: String = "",
    val budget: String = "",
    val downPayment: String = "",
    /** ISO `yyyy-MM-dd`, chosen with the native date picker (inspection only). */
    val preferredDate: String = "",
    val notes: String = "",
    val consent: Boolean = false,
)

/** Which field the submit stopped on; the screen maps each to its own message. */
enum class LeadField { NAME, PHONE, CONSENT }

/** The web's client-side gate, in the same order: name, phone, consent. */
fun leadFieldError(form: LeadForm): LeadField? = when {
    form.name.trim().length < 2 -> LeadField.NAME
    !isSriLankanPhone(form.phone) -> LeadField.PHONE
    !form.consent -> LeadField.CONSENT
    else -> null
}

private val PHONE_SHAPE = Regex("^(?:\\+?94|0)?\\d{9}$")
private val PHONE_NOISE = Regex("[\\s\\-()]")

/** Mirrors the web's `/^(\+?94|0)?\d{9}$/` after stripping spaces, dashes and brackets. */
fun isSriLankanPhone(raw: String): Boolean = PHONE_SHAPE.matches(raw.replace(PHONE_NOISE, ""))

/**
 * The web's `toInt()`: keep the digits, drop everything else. Returns null for
 * blank input and for amounts the API would reject (above LKR 1 bn), so a
 * mis-keyed budget is sent as "not given" rather than failing the whole lead.
 */
fun lkrAmount(raw: String): Int? {
    val digits = raw.filter(Char::isDigit)
    if (digits.isEmpty()) return null
    val value = digits.toLongOrNull() ?: return null
    return if (value in 0..MAX_LKR) value.toInt() else null
}

private const val MAX_LKR = 1_000_000_000L

/** The web's partner label: "Name (licence)" where a licence is published. */
fun leadPartnerLabel(name: String, licence: String?): String =
    if (licence.isNullOrBlank()) name else "$name (${licence.trim()})"

/** Partner names for the receipt's `routedTo` ids, in the order the form listed them. */
fun routedPartnerNames(routedTo: List<String>, partners: List<LeadPartner>): List<String> =
    partners.filter { it.id in routedTo }.map { leadPartnerLabel(it.name, it.licence) }

/**
 * The POST body the web sends, with the same omissions: blank optional fields
 * are absent, the down payment only goes for finance and the preferred date
 * only for inspection.
 */
fun leadRequestBody(
    kind: LeadKind,
    form: LeadForm,
    partnerIds: List<String>,
    sourcePage: String = LeadConsents.sourcePage(kind),
): LeadRequestBody {
    val consent = LeadConsents.forKind(kind)
    return LeadRequestBody(
        kind = kind.wire,
        name = form.name.trim(),
        phone = form.phone.trim(),
        email = form.email.trim().ifBlank { null },
        district = form.district.trim().ifBlank { null },
        vehicle = form.vehicle.trim().ifBlank { null },
        listingId = null,
        budgetLkr = lkrAmount(form.budget),
        downPaymentLkr = if (kind == LeadKind.FINANCE) lkrAmount(form.downPayment) else null,
        preferredDate = if (kind == LeadKind.INSPECTION) form.preferredDate.trim().ifBlank { null } else null,
        notes = form.notes.trim().ifBlank { null },
        sourcePage = sourcePage,
        consent = true,
        consentVersion = consent.version,
        partnerIds = partnerIds,
        website = null,
    )
}

/** A readable failure, mapped from the statuses the leads API returns. */
sealed interface LeadError {
    data class Field(val field: LeadField) : LeadError
    data object Offline : LeadError
    data object RateLimited : LeadError
    data object Unavailable : LeadError
    data object PartnersChanged : LeadError
    data object Invalid : LeadError
    data object Failed : LeadError
}

fun leadErrorForStatus(status: Int): LeadError = when (status) {
    401, 403 -> LeadError.Invalid
    409 -> LeadError.PartnersChanged
    422 -> LeadError.Invalid
    429 -> LeadError.RateLimited
    502, 503, 504 -> LeadError.Unavailable
    in 500..599 -> LeadError.Failed
    else -> LeadError.Failed
}
