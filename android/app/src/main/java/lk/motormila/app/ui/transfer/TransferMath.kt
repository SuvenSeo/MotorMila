package lk.motormila.app.ui.transfer

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToLong

/**
 * Safe-Transfer Kit maths, ported from the web `src/lib/transferKit.ts`.
 * Pure Kotlin: every figure is an indicative planning value, and the UI says
 * "check with DMT".
 */

/** DMT says it will strictly enforce the 14-day transfer rule from this date (announced Oct 2026). */
const val STRICT_ENFORCEMENT_DATE: String = "2026-12-01"
const val TRANSFER_DEADLINE_DAYS: Int = 14

/** Indicative DMT ownership-transfer processing fees (mirrors backend ownership_costs.py). */
enum class TransferVehicleClass(val feeLkr: Long) {
    MOTOR_CAR(6_500),
    DUAL_PURPOSE(6_500),
    MOTORCYCLE(1_500),
    THREE_WHEELER(2_000),
}

data class TransferCostInput(
    val vehicleClass: TransferVehicleClass,
    val salePriceLkr: Double,
    /** Optional stamp duty on the sale value (%), if your lawyer or lender applies one. */
    val stampDutyPct: Double = 0.0,
    /** Optional extras: DMT online record, valuation, lawyer, inspection. */
    val extrasLkr: Double = 0.0,
)

data class TransferCostBreakdown(
    val transferFeeLkr: Long,
    val stampDutyLkr: Long,
    val extrasLkr: Long,
    val totalLkr: Long,
)

fun estimateTransferCost(input: TransferCostInput): TransferCostBreakdown {
    val transferFeeLkr = input.vehicleClass.feeLkr
    val price = if (input.salePriceLkr.isFinite()) max(0.0, input.salePriceLkr) else 0.0
    val pct = if (input.stampDutyPct.isFinite()) max(0.0, input.stampDutyPct) else 0.0
    val stampDutyLkr = (price * pct / 100.0).roundToLong()
    val extrasLkr = if (input.extrasLkr.isFinite()) max(0L, input.extrasLkr.roundToLong()) else 0L
    return TransferCostBreakdown(
        transferFeeLkr = transferFeeLkr,
        stampDutyLkr = stampDutyLkr,
        extrasLkr = extrasLkr,
        totalLkr = transferFeeLkr + stampDutyLkr + extrasLkr,
    )
}

/** YYYY-MM-DD + days -> YYYY-MM-DD, calendar arithmetic (no timezone drift). */
fun addDaysIso(isoDate: String, days: Int): String? {
    if (isoDate.length != 10) return null
    val parts = isoDate.split('-')
    if (parts.size != 3) return null
    val year = parts[0].takeIf { it.length == 4 }?.toIntOrNull() ?: return null
    val month = parts[1].takeIf { it.length == 2 }?.toIntOrNull() ?: return null
    val day = parts[2].takeIf { it.length == 2 }?.toIntOrNull() ?: return null
    return runCatching {
        LocalDate.of(year, 1, 1)
            .plusMonths((month - 1L).toLong())
            .plusDays(day - 1L + days)
            .toString()
    }.getOrNull()
}

data class TransferDeadline(val deadline: String?, val strict: Boolean)

fun transferDeadline(saleDateIso: String): TransferDeadline {
    val deadline = addDaysIso(saleDateIso, TRANSFER_DEADLINE_DAYS)
    return TransferDeadline(
        deadline = deadline,
        strict = deadline != null && deadline >= STRICT_ENFORCEMENT_DATE,
    )
}

/**
 * Whole days from [today] to the deadline date; negative once it has passed.
 * Null when there is no deadline or it cannot be parsed (web `daysUntil`).
 */
fun daysUntil(deadlineIso: String?, today: LocalDate = LocalDate.now()): Long? {
    if (deadlineIso == null) return null
    val end = runCatching { LocalDate.parse(deadlineIso) }.getOrNull() ?: return null
    return ChronoUnit.DAYS.between(today, end)
}

/** The sale-agreement fields, all free text (blank fields print as fill-in lines). */
data class SaleAgreementFields(
    val sellerName: String = "",
    val sellerNic: String = "",
    val sellerAddress: String = "",
    val buyerName: String = "",
    val buyerNic: String = "",
    val buyerAddress: String = "",
    val regNo: String = "",
    val makeModel: String = "",
    val yearOfManufacture: String = "",
    val chassisNo: String = "",
    val engineNo: String = "",
    val mileageKm: String = "",
    val priceLkr: String = "",
    val amountPaidLkr: String = "",
    val saleDate: String = "",
    val place: String = "",
)

/**
 * The agreement's paragraph templates. The English set mirrors the web
 * `buildAgreementParagraphs` word for word; the UI passes a set read from the
 * string resources so the document follows the app's language.
 */
data class AgreementTemplates(
    /** 1: place, 2: sale date */
    val intro: String,
    /** 1: name, 2: NIC, 3: address */
    val seller: String,
    /** 1: name, 2: NIC, 3: address */
    val buyer: String,
    /** 1: reg no, 2: make/model, 3: year, 4: chassis, 5: engine, 6: odometer */
    val vehicle: String,
    /** 1: price, 2: amount paid, 3: balance line */
    val price: String,
    /** 1: existing claims line */
    val title: String,
    val documents: String,
    /** 1: days, 2: on-or-before clause */
    val transfer: String,
    /** 1: handover time line */
    val liability: String,
    /** 1: defects line */
    val condition: String,
    /** 1: deadline date; starts with a comma */
    val onOrBefore: String,
) {
    companion object {
        val ENGLISH = AgreementTemplates(
            intro = "This agreement is made at %1\u0024s on %2\u0024s between:",
            seller = "SELLER: %1\u0024s, NIC %2\u0024s, of %3\u0024s; and",
            buyer = "BUYER: %1\u0024s, NIC %2\u0024s, of %3\u0024s.",
            vehicle = "1. VEHICLE. The Seller sells and the Buyer buys the motor vehicle bearing registration number " +
                "%1\u0024s, %2\u0024s, year of manufacture %3\u0024s, chassis number %4\u0024s, engine number " +
                "%5\u0024s, odometer reading %6\u0024s km at handover (the \"Vehicle\").",
            price = "2. PRICE. The total price is LKR %1\u0024s. The Buyer has paid LKR %2\u0024s today, and the " +
                "Seller acknowledges receipt. Any balance is payable as follows: %3\u0024s.",
            title = "3. TITLE. The Seller confirms they are the registered owner, that the Vehicle is free of any " +
                "lease, hire-purchase, mortgage or other claim except: %1\u0024s, and that the chassis and engine " +
                "numbers match the Certificate of Registration (CR).",
            documents = "4. DOCUMENTS. On payment the Seller hands over the original CR, a duly signed transfer " +
                "application (MTA-6), a copy of the Seller's NIC, the current revenue licence, the emission test " +
                "certificate, all keys and the service records available.",
            transfer = "5. TRANSFER. The parties will submit the ownership transfer to the Department of Motor " +
                "Traffic within %1\u0024d days of this agreement%2\u0024s. The Seller will not hand over signed but " +
                "undated transfer papers (\"open papers\").",
            liability = "6. LIABILITY. From the date and time of handover (%1\u0024s hrs) the Buyer is responsible " +
                "for the Vehicle, including fines, accidents and taxes. The Seller remains responsible for anything " +
                "before that time.",
            condition = "7. CONDITION. The Buyer has inspected the Vehicle and accepts it in its present condition, " +
                "except for the following disclosed defects: %1\u0024s.",
            onOrBefore = ", that is on or before %1\u0024s",
        )
    }
}

private fun blank(value: String, width: Int = 24): String =
    value.trim().ifEmpty { "_".repeat(width) }

private fun line(width: Int): String = "_".repeat(width)

/** Paragraphs for the printable agreement. Blank fields render as lines to fill by hand. */
fun buildAgreementParagraphs(
    f: SaleAgreementFields,
    templates: AgreementTemplates = AgreementTemplates.ENGLISH,
): List<String> {
    val deadline = if (f.saleDate.isNotBlank()) transferDeadline(f.saleDate.trim()).deadline else null
    val clause = deadline?.let { String.format(Locale.ROOT, templates.onOrBefore, it) } ?: ""
    return listOf(
        String.format(Locale.ROOT, templates.intro, blank(f.place), blank(f.saleDate, 12)),
        String.format(
            Locale.ROOT,
            templates.seller,
            blank(f.sellerName, 30),
            blank(f.sellerNic, 14),
            blank(f.sellerAddress, 40),
        ),
        String.format(
            Locale.ROOT,
            templates.buyer,
            blank(f.buyerName, 30),
            blank(f.buyerNic, 14),
            blank(f.buyerAddress, 40),
        ),
        String.format(
            Locale.ROOT,
            templates.vehicle,
            blank(f.regNo, 12),
            blank(f.makeModel, 24),
            blank(f.yearOfManufacture, 6),
            blank(f.chassisNo, 20),
            blank(f.engineNo, 16),
            blank(f.mileageKm, 10),
        ),
        String.format(
            Locale.ROOT,
            templates.price,
            blank(f.priceLkr, 14),
            blank(f.amountPaidLkr, 14),
            line(40),
        ),
        String.format(Locale.ROOT, templates.title, line(30)),
        templates.documents,
        String.format(Locale.ROOT, templates.transfer, TRANSFER_DEADLINE_DAYS, clause),
        String.format(Locale.ROOT, templates.liability, line(10)),
        String.format(Locale.ROOT, templates.condition, line(36)),
    )
}
