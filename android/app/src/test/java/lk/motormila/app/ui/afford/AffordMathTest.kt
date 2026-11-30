package lk.motormila.app.ui.afford

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pins the ported maths to the web values (`src/lib/affordability.ts` run
 * against the defaults from `src/lib/cashToOwn.ts`): cash Rs 3,000,000,
 * instalment Rs 85,000, LTV 60/40, 15% over 5 years, 2% stamp duty,
 * Rs 6,500 transfer, insurance included.
 */
class AffordMathTest {

    private val defaults = AffordAssumptions.DEFAULT

    @Test
    fun defaultBudget_registeredCeilingIsMonthlyBound() {
        val result = computeAffordability(3_000_000.0, 85_000.0, defaults)
        val registered = result.registered

        assertEquals(6_410_000L, registered.maxPriceLkr)
        assertEquals(3_572_940L, registered.loanLkr)
        assertEquals(2_837_060L, registered.downPaymentLkr)
        assertEquals(157_959L, registered.upfrontCostsLkr)
        assertEquals(85_000L, registered.monthlyLkr)
        assertEquals(AffordLimitedBy.MONTHLY, registered.limitedBy)
    }

    @Test
    fun defaultBudget_unregisteredCeilingIsLtvBound() {
        val unregistered = computeAffordability(3_000_000.0, 85_000.0, defaults).unregistered

        assertEquals(4_790_000L, unregistered.maxPriceLkr)
        assertEquals(1_916_000L, unregistered.loanLkr)
        assertEquals(2_874_000L, unregistered.downPaymentLkr)
        assertEquals(124_820L, unregistered.upfrontCostsLkr)
        assertEquals(45_582L, unregistered.monthlyLkr)
        assertEquals(AffordLimitedBy.LTV, unregistered.limitedBy)
    }

    @Test
    fun cashOnlyBudget_isLimitedByCash() {
        val registered = computeAffordability(1_500_000.0, 0.0, defaults).registered

        assertEquals(1_410_000L, registered.maxPriceLkr)
        assertEquals(0L, registered.loanLkr)
        assertEquals(1_410_000L, registered.downPaymentLkr)
        assertEquals(86_500L, registered.upfrontCostsLkr)
        assertEquals(0L, registered.monthlyLkr)
        assertEquals(AffordLimitedBy.CASH, registered.limitedBy)
    }

    @Test
    fun withoutInsurance_theCashCeilingIsHigher() {
        val registered = computeAffordability(
            cashLkr = 1_500_000.0,
            monthlyLkr = 0.0,
            assumptions = defaults.copy(includeInsurance = false),
        ).registered

        assertEquals(1_490_000L, registered.maxPriceLkr)
        assertEquals(6_500L, registered.upfrontCostsLkr)
    }

    @Test
    fun instalmentInversion_matchesTheWebPrincipal() {
        assertEquals(3_572_940.0, maxPrincipalForInstalment(85_000.0, 15.0, 5.0)!!, 0.5)
        assertNull(maxPrincipalForInstalment(0.0, 15.0, 5.0))
    }

    @Test
    fun paymentForPrincipal_roundsBackToTheBudget() {
        assertEquals(85_000.0, monthlyPaymentForPrincipal(3_572_940.0, 15.0, 5.0), 0.5)
    }

    @Test
    fun insuranceBand_hasItsFloorAndCeiling() {
        assertEquals(80_000.0, estimateInsuranceAnnual(1_000_000.0), 0.0)
        assertEquals(250_000.0, estimateInsuranceAnnual(50_000_000.0), 0.0)
        assertEquals(120_000.0, estimateInsuranceAnnual(10_000_000.0), 0.0)
    }

    @Test
    fun railCeiling_roundsToTheNearestFiftyThousand() {
        assertEquals(6_400_000L, affordRailCeiling(6_410_000L))
        assertEquals(4_800_000L, affordRailCeiling(4_790_000L))
        assertEquals(0L, affordRailCeiling(0L))
    }

    @Test
    fun nothingFits_whenCashCannotCoverTheDayOneCosts() {
        val result = computeAffordability(0.0, 0.0, defaults).registered

        assertTrue(result.maxPriceLkr == 0L)
        assertEquals(AffordLimitedBy.CASH, result.limitedBy)
        assertEquals(0L, result.upfrontCostsLkr)
    }
}
