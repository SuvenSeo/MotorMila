package lk.motormila.app.ui.afford

import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToLong

/**
 * "What can I afford?" — the inverse of the cash-to-own maths, ported from the
 * web `src/lib/affordability.ts` + `src/lib/cashToOwn.ts`. Pure Kotlin, no
 * Android types, so the unit tests can pin the numbers.
 *
 * Given cash on hand and a monthly instalment budget, find the highest vehicle
 * price where:
 *   loan        <= LTV cap x price        (CBSL Directions No. 01 of 2026)
 *   instalment(loan) <= monthly budget    (amortising, editable rate/term)
 *   cash >= price - loan + stamp duty on loan + transfer fee + first-year insurance
 *
 * All rates are editable planning assumptions, not lender quotes.
 */
data class AffordAssumptions(
    /** Max loan share for registered (> 1 yr) used vehicles. */
    val ltvRegistered: Double = 0.6,
    /** Max loan share for unregistered / reconditioned / < 1 yr vehicles. */
    val ltvUnregistered: Double = 0.4,
    val annualRatePct: Double = 15.0,
    val termYears: Double = 5.0,
    /** Stamp duty + lender fees as % of the financed amount. */
    val stampDutyPct: Double = 2.0,
    /** DMT ownership transfer allowance (LKR). */
    val transferFeeLkr: Double = 6_500.0,
    /** Include first-year comprehensive insurance in cash needed today. */
    val includeInsurance: Boolean = true,
) {
    companion object {
        val DEFAULT = AffordAssumptions()

        /** Web `Math.min(0.9, Math.max(0, ltv))` uses this ceiling. */
        const val MAX_LTV = 0.9
    }
}

/** Which limit bound the answer (web `limitedBy`). */
enum class AffordLimitedBy { CASH, MONTHLY, LTV }

data class AffordBreakdown(
    val maxPriceLkr: Long,
    val loanLkr: Long,
    val downPaymentLkr: Long,
    val upfrontCostsLkr: Long,
    val monthlyLkr: Long,
    val limitedBy: AffordLimitedBy,
)

data class AffordResult(
    val registered: AffordBreakdown,
    val unregistered: AffordBreakdown,
)

/**
 * Rough comprehensive band: ~1.2% of ask, floored at Rs 80,000 and capped at
 * Rs 250,000 (web `estimateInsuranceAnnual`).
 */
fun estimateInsuranceAnnual(priceLkr: Double): Double {
    if (!priceLkr.isFinite() || priceLkr <= 0.0) return 0.0
    return min(250_000.0, max(80_000.0, priceLkr * 0.012)).roundToLong().toDouble()
}

/** Standard amortising monthly payment (PMT) for a principal. */
fun monthlyPaymentForPrincipal(principalLkr: Double, annualRatePct: Double, termYears: Double): Double {
    if (principalLkr <= 0.0 || termYears <= 0.0) return 0.0
    val n = termYears * 12
    val r = annualRatePct / 100.0 / 12.0
    if (r == 0.0) return principalLkr / n
    val growth = (1 + r).pow(n)
    return principalLkr * r * growth / (growth - 1)
}

/**
 * PMT inversion: max financeable principal for a monthly instalment.
 * P = PMT * (1 - (1 + r)^-n) / r (r = 0 -> PMT * n).
 */
fun maxPrincipalForInstalment(monthlyRs: Double, annualRatePct: Double, termYears: Double): Double? {
    if (!monthlyRs.isFinite() || monthlyRs <= 0.0) return null
    if (!termYears.isFinite() || termYears <= 0.0) return null
    val n = termYears * 12
    val r = annualRatePct / 100.0 / 12.0
    if (!r.isFinite() || r < 0.0) return null
    if (r == 0.0) return (monthlyRs * n).roundToLong().toDouble()
    val principal = monthlyRs * (1 - (1 + r).pow(-n)) / r
    if (!principal.isFinite() || principal <= 0.0) return null
    return principal.roundToLong().toDouble()
}

private fun upfront(price: Double, loan: Double, a: AffordAssumptions): Double {
    val stamp = loan * (a.stampDutyPct / 100.0)
    val insurance = if (a.includeInsurance) estimateInsuranceAnnual(price) else 0.0
    return stamp + max(0.0, a.transferFeeLkr) + insurance
}

private fun solve(cash: Double, monthly: Double, ltv: Double, a: AffordAssumptions): AffordBreakdown {
    val safeCash = if (cash.isFinite()) max(0.0, cash) else 0.0
    val loanCapByMonthly = if (monthly.isFinite() && monthly > 0.0) {
        maxPrincipalForInstalment(monthly, a.annualRatePct, a.termYears) ?: 0.0
    } else {
        0.0
    }
    val cappedLtv = min(AffordAssumptions.MAX_LTV, max(0.0, ltv))

    fun feasible(price: Double): Boolean {
        val loan = min(cappedLtv * price, loanCapByMonthly)
        return price - loan + upfront(price, loan, a) <= safeCash
    }

    if (!feasible(1.0)) {
        return AffordBreakdown(0, 0, 0, 0, 0, AffordLimitedBy.CASH)
    }
    var lo = 0.0
    var hi = max(1.0, safeCash + loanCapByMonthly) * 1.01
    repeat(60) {
        val mid = (lo + hi) / 2
        if (feasible(mid)) lo = mid else hi = mid
    }
    // Round down to the nearest Rs 10,000 so we never overstate.
    val price = floor(lo / 10_000.0) * 10_000.0
    val loan = min(cappedLtv * price, loanCapByMonthly)
    val limitedBy = when {
        loanCapByMonthly <= 0.0 -> AffordLimitedBy.CASH
        cappedLtv * price >= loanCapByMonthly - 1 -> AffordLimitedBy.MONTHLY
        else -> AffordLimitedBy.LTV
    }
    return AffordBreakdown(
        maxPriceLkr = price.roundToLong(),
        loanLkr = loan.roundToLong(),
        downPaymentLkr = (price - loan).roundToLong(),
        upfrontCostsLkr = upfront(price, loan, a).roundToLong(),
        monthlyLkr = monthlyPaymentForPrincipal(loan, a.annualRatePct, a.termYears).roundToLong(),
        limitedBy = limitedBy,
    )
}

fun computeAffordability(
    cashLkr: Double,
    monthlyLkr: Double,
    assumptions: AffordAssumptions = AffordAssumptions.DEFAULT,
): AffordResult = AffordResult(
    registered = solve(cashLkr, monthlyLkr, assumptions.ltvRegistered, assumptions),
    unregistered = solve(cashLkr, monthlyLkr, assumptions.ltvUnregistered, assumptions),
)

/**
 * Rail ceiling: the web rounds the registered ceiling up to the nearest
 * Rs 50,000 before querying the inventory (`Math.round(maxPrice / 50_000) * 50_000`).
 */
fun affordRailCeiling(maxPriceLkr: Long): Long =
    if (maxPriceLkr <= 0L) 0L else (maxPriceLkr.toDouble() / 50_000.0).roundToLong() * 50_000L
