package lk.motormila.app.ui.docs

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The "How we price" document quotes [PriceMethod]; these cases pin the
 * numbers the page prints to the scoring code it describes (web
 * `src/lib/priceVerdict.ts`, `src/lib/offlineValuation.ts`; backend
 * `app/utils/fmv.py`).
 */
class PriceMethodTest {

    private val typical = 1_000_000.0

    @Test
    fun bandEdgesMatchThePriceVerdict() {
        assertEquals(5.0, PriceMethod.belowPct, 0.0)
        assertEquals(8.0, PriceMethod.abovePct, 0.0)
        assertEquals(35.0, PriceMethod.verifyBelowPct, 0.0)
        assertEquals(PriceMethod.Band.BELOW, PriceMethod.bandOf(950_000.0, typical))
        assertEquals(PriceMethod.Band.NEAR, PriceMethod.bandOf(950_001.0, typical))
        assertEquals(PriceMethod.Band.NEAR, PriceMethod.bandOf(1_079_999.0, typical))
        assertEquals(PriceMethod.Band.ABOVE, PriceMethod.bandOf(1_080_000.0, typical))
        assertEquals(PriceMethod.Band.NEAR, PriceMethod.bandOf(typical, typical))
    }

    @Test
    fun bandIsNullWhenEitherPriceIsUnusable() {
        assertNull(PriceMethod.bandOf(0.0, typical))
        assertNull(PriceMethod.bandOf(900_000.0, 0.0))
        assertNull(PriceMethod.bandOf(-1.0, typical))
    }

    @Test
    fun verifyFirstFiresAtThirtyFivePercentUnder() {
        assertFalse(PriceMethod.verifyFirst(650_001.0, typical))
        assertTrue(PriceMethod.verifyFirst(650_000.0, typical))
        assertTrue(PriceMethod.verifyFirst(400_000.0, typical))
        assertFalse(PriceMethod.verifyFirst(1_500_000.0, typical))
    }

    @Test
    fun confidenceFollowsTheSampleSize() {
        assertEquals(PriceMethod.Confidence.HIGH, PriceMethod.confidenceFor(15))
        assertEquals(PriceMethod.Confidence.HIGH, PriceMethod.confidenceFor(80))
        assertEquals(PriceMethod.Confidence.MEDIUM, PriceMethod.confidenceFor(14))
        assertEquals(PriceMethod.Confidence.MEDIUM, PriceMethod.confidenceFor(8))
        assertEquals(PriceMethod.Confidence.LOW, PriceMethod.confidenceFor(7))
        assertEquals(PriceMethod.Confidence.LOW, PriceMethod.confidenceFor(1))
        assertEquals(PriceMethod.Confidence.NONE, PriceMethod.confidenceFor(0))
        assertEquals(PriceMethod.Confidence.NONE, PriceMethod.confidenceFor(null))
    }

    @Test
    fun aModelAverageIsNeverMoreThanLowConfidence() {
        assertEquals(PriceMethod.Confidence.LOW, PriceMethod.confidenceFor(40, modelAverageOnly = true))
        assertEquals(PriceMethod.Confidence.NONE, PriceMethod.confidenceFor(0, modelAverageOnly = true))
    }

    @Test
    fun mileageAdjustmentIsSixPercentPerHundredThousandKilometres() {
        assertEquals(0.03, PriceMethod.mileageAdjustment(150_000, 100_000), 1e-9)
        assertEquals(-0.03, PriceMethod.mileageAdjustment(50_000, 100_000), 1e-9)
        assertEquals(0.0, PriceMethod.mileageAdjustment(100_000, 100_000), 1e-9)
    }

    @Test
    fun mileageAdjustmentIsCappedAtTwentyPercentEachWay() {
        assertEquals(0.20, PriceMethod.mileageAdjustment(1_000_000, 100_000), 1e-9)
        assertEquals(-0.06, PriceMethod.mileageAdjustment(0, 100_000), 1e-9)
        assertEquals(-0.20, PriceMethod.mileageAdjustment(0, 400_000), 1e-9)
    }

    @Test
    fun unknownMileageLeavesTheAdUnadjusted() {
        assertEquals(0.0, PriceMethod.mileageAdjustment(null, 100_000), 1e-9)
        assertEquals(0.0, PriceMethod.mileageAdjustment(120_000, null), 1e-9)
        assertEquals(1_000_000.0, PriceMethod.adjustedPrice(1_000_000.0, 120_000, null), 1e-9)
    }

    @Test
    fun adjustedPriceAppliesTheMileageDelta() {
        assertEquals(970_000.0, PriceMethod.adjustedPrice(1_000_000.0, 50_000, 100_000), 1e-6)
        assertEquals(1_030_000.0, PriceMethod.adjustedPrice(1_000_000.0, 150_000, 100_000), 1e-6)
    }

    @Test
    fun typicalAskingIsTheGroupMedian() {
        assertEquals(2_000_000.0, PriceMethod.typicalAsking(listOf(3_000_000.0, 1_000_000.0, 2_000_000.0))!!, 1e-9)
        assertEquals(1_500_000.0, PriceMethod.typicalAsking(listOf(1_000_000.0, 2_000_000.0))!!, 1e-9)
    }

    @Test
    fun typicalAskingIgnoresJunkPricesAndEmptyGroups() {
        assertEquals(1_000_000.0, PriceMethod.typicalAsking(listOf(0.0, -5.0, 1_000_000.0, Double.NaN))!!, 1e-9)
        assertNull(PriceMethod.typicalAsking(emptyList()))
        assertNull(PriceMethod.typicalAsking(listOf(0.0)))
    }

    @Test
    fun documentConstantsMatchTheScoringCode() {
        assertEquals(2, PriceMethod.YEAR_WINDOW)
        assertEquals(80, PriceMethod.MAX_COMPS)
        assertEquals(15, PriceMethod.HIGH_CONF_COMPS)
        assertEquals(8, PriceMethod.MEDIUM_CONF_COMPS)
    }
}
