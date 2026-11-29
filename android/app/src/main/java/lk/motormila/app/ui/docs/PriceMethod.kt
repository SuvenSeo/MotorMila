package lk.motormila.app.ui.docs

import lk.motormila.app.core.price.PriceVerdicts

/**
 * The method the "How we price" document explains, as pure functions, so the
 * explainer and the price verdict cannot drift apart.
 *
 * Each number here has one owner in the codebase and this file mirrors it:
 *  - band edges and the verify-first threshold: [PriceVerdicts] (web
 *    `src/lib/priceVerdict.ts`, backend `price_verdict.py`)
 *  - comps window / cap and the confidence rungs: `src/lib/offlineValuation.ts`
 *    and `backend/app/utils/fmv.py` (`_YEAR_WINDOW`, `_MAX_COMPS`)
 *  - the mileage adjustment: `fmv.py::_adjust_for_mileage`
 *
 * The document quotes these values instead of hard-coding its own, so a
 * change to the scoring code changes the explainer with it.
 */
object PriceMethod {

    /** Comparable ads are taken from a manufacture-year window of ±2 years, widened to ±4 when thin. */
    const val YEAR_WINDOW = 2
    const val WIDE_YEAR_WINDOW = 4

    /** Neither the model fit nor the adjusted median uses more comparable ads than this. */
    const val MAX_COMPS = 80

    /** Sample size at which an estimate is called high / medium confidence. */
    const val HIGH_CONF_COMPS = 15
    const val MEDIUM_CONF_COMPS = 8

    /** One advertisement's mileage difference is worth 6% of price per 100,000 km, capped at ±20%. */
    const val MILEAGE_PCT_PER_100_000_KM = 0.06
    const val MILEAGE_CAP = 0.20

    val belowPct: Double = PriceVerdicts.BELOW_PCT
    val abovePct: Double = PriceVerdicts.ABOVE_PCT
    val verifyBelowPct: Double = PriceVerdicts.VERIFY_BELOW_PCT

    /** Where an asking price sits against the typical asking price of its group. */
    enum class Band { BELOW, NEAR, ABOVE }

    enum class Confidence { HIGH, MEDIUM, LOW, NONE }

    /** How far [askingLkr] sits from [typicalLkr], in percent (negative = cheaper). */
    fun gapPct(askingLkr: Double, typicalLkr: Double): Double =
        if (typicalLkr > 0.0) (askingLkr - typicalLkr) / typicalLkr * 100.0 else Double.NaN

    /** The deal band for an asking price, or null when either side is not a usable price. */
    fun bandOf(askingLkr: Double, typicalLkr: Double): Band? {
        if (!(askingLkr > 0.0) || !(typicalLkr > 0.0)) return null
        val gap = gapPct(askingLkr, typicalLkr)
        return when {
            gap <= -belowPct -> Band.BELOW
            gap >= abovePct -> Band.ABOVE
            else -> Band.NEAR
        }
    }

    /**
     * "Unusually low — verify first": more than [verifyBelowPct]% under the
     * typical asking price. Deliberately amber rather than a green deal.
     */
    fun verifyFirst(askingLkr: Double, typicalLkr: Double): Boolean =
        typicalLkr > 0.0 && gapPct(askingLkr, typicalLkr) <= -verifyBelowPct

    /**
     * The confidence shown with an estimate. [sampleSize] is the number of
     * comparable ads behind it; null or zero means there was too little data
     * to make a call at all. [modelAverageOnly] is the fallback where only the
     * model's average exists — never better than low.
     */
    fun confidenceFor(sampleSize: Int?, modelAverageOnly: Boolean = false): Confidence = when {
        sampleSize == null || sampleSize <= 0 -> Confidence.NONE
        modelAverageOnly -> Confidence.LOW
        sampleSize >= HIGH_CONF_COMPS -> Confidence.HIGH
        sampleSize >= MEDIUM_CONF_COMPS -> Confidence.MEDIUM
        else -> Confidence.LOW
    }

    /**
     * The price adjustment one comparable ad gets for having different mileage
     * from the car being valued. Positive when the comparable has done more
     * kilometres (so its price is lifted toward the target's lower mileage).
     * Zero when either mileage is unknown — the ad is then left unadjusted.
     */
    fun mileageAdjustment(targetKm: Int?, comparableKm: Int?): Double {
        if (targetKm == null || comparableKm == null) return 0.0
        val delta = (targetKm - comparableKm).toDouble()
        return ((delta / 100_000.0) * MILEAGE_PCT_PER_100_000_KM).coerceIn(-MILEAGE_CAP, MILEAGE_CAP)
    }

    /** A comparable ad's price after its mileage adjustment. */
    fun adjustedPrice(compPriceLkr: Double, targetKm: Int?, comparableKm: Int?): Double =
        compPriceLkr * (1.0 + mileageAdjustment(targetKm, comparableKm))

    /** The middle of a group of asking prices — the "typical asking" a group gives. */
    fun typicalAsking(pricesLkr: List<Double>): Double? {
        val prices = pricesLkr.filter { it.isFinite() && it > 0.0 }.sorted()
        if (prices.isEmpty()) return null
        val mid = prices.size / 2
        return if (prices.size % 2 == 1) prices[mid] else (prices[mid - 1] + prices[mid]) / 2.0
    }
}
