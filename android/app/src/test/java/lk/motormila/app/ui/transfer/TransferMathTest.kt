package lk.motormila.app.ui.transfer

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pins the ported transfer maths to `src/lib/transferKit.ts`. */
class TransferMathTest {

    @Test
    fun transferCost_carAddsFeeStampAndExtras() {
        val cost = estimateTransferCost(
            TransferCostInput(
                vehicleClass = TransferVehicleClass.MOTOR_CAR,
                salePriceLkr = 6_000_000.0,
                stampDutyPct = 1.0,
                extrasLkr = 5_000.0,
            ),
        )

        assertEquals(6_500L, cost.transferFeeLkr)
        assertEquals(60_000L, cost.stampDutyLkr)
        assertEquals(5_000L, cost.extrasLkr)
        assertEquals(71_500L, cost.totalLkr)
    }

    @Test
    fun transferCost_motorcycleFeeAndRoundedExtras() {
        val cost = estimateTransferCost(
            TransferCostInput(
                vehicleClass = TransferVehicleClass.MOTORCYCLE,
                salePriceLkr = 500_000.0,
                stampDutyPct = 0.0,
                extrasLkr = 1_234.6,
            ),
        )

        assertEquals(1_500L, cost.transferFeeLkr)
        assertEquals(0L, cost.stampDutyLkr)
        assertEquals(1_235L, cost.extrasLkr)
        assertEquals(2_735L, cost.totalLkr)
    }

    @Test
    fun transferCost_threeWheelerAndDualPurposeFees() {
        assertEquals(
            2_000L,
            estimateTransferCost(TransferCostInput(TransferVehicleClass.THREE_WHEELER, 0.0)).totalLkr,
        )
        assertEquals(
            6_500L,
            estimateTransferCost(TransferCostInput(TransferVehicleClass.DUAL_PURPOSE, 0.0)).totalLkr,
        )
    }

    @Test
    fun transferCost_negativeInputsNeverReduceTheTotal() {
        val cost = estimateTransferCost(
            TransferCostInput(
                vehicleClass = TransferVehicleClass.MOTOR_CAR,
                salePriceLkr = -1.0,
                stampDutyPct = -5.0,
                extrasLkr = -400.0,
            ),
        )

        assertEquals(6_500L, cost.totalLkr)
    }

    @Test
    fun addDaysIso_crossesMonthsAndYears() {
        assertEquals("2026-12-04", addDaysIso("2026-11-20", 14))
        assertEquals("2027-01-08", addDaysIso("2026-12-25", 14))
        assertEquals("2026-03-01", addDaysIso("2026-02-15", 14))
        assertNull(addDaysIso("2026-1-5", 14))
        assertNull(addDaysIso("", 14))
    }

    @Test
    fun deadline_isStrictOnlyFromDecemberFirst() {
        assertEquals("2026-12-04", transferDeadline("2026-11-20").deadline)
        assertTrue(transferDeadline("2026-11-20").strict)

        assertEquals("2026-11-24", transferDeadline("2026-11-10").deadline)
        assertFalse(transferDeadline("2026-11-10").strict)

        assertNull(transferDeadline("not a date").deadline)
        assertFalse(transferDeadline("not a date").strict)
    }

    @Test
    fun daysUntil_countsWholeCalendarDays() {
        val today = LocalDate.of(2026, 11, 29)
        assertEquals(5L, daysUntil("2026-12-04", today))
        assertEquals(0L, daysUntil("2026-11-29", today))
        assertEquals(-3L, daysUntil("2026-11-26", today))
        assertNull(daysUntil(null, today))
        assertNull(daysUntil("garbage", today))
    }

    @Test
    fun agreement_blanksRenderAsFillInLines() {
        val paragraphs = buildAgreementParagraphs(SaleAgreementFields())

        assertEquals(10, paragraphs.size)
        assertEquals(
            "This agreement is made at ${"_".repeat(24)} on ${"_".repeat(12)} between:",
            paragraphs[0],
        )
        assertTrue(paragraphs[4].endsWith(": ${"_".repeat(40)}."))
        assertTrue(paragraphs[7].contains("within 14 days of this agreement."))
        assertFalse(paragraphs[7].contains("on or before"))
    }

    @Test
    fun agreement_fillsFieldsAndAddsTheDeadlineClause() {
        val fields = SaleAgreementFields(
            sellerName = "Nimal Perera",
            sellerNic = "901234567V",
            sellerAddress = "12 Galle Road, Colombo",
            place = "Colombo",
            saleDate = "2026-11-20",
            regNo = "CAB-1234",
            priceLkr = "6000000",
        )
        val paragraphs = buildAgreementParagraphs(fields)

        assertEquals("This agreement is made at Colombo on 2026-11-20 between:", paragraphs[0])
        assertEquals("SELLER: Nimal Perera, NIC 901234567V, of 12 Galle Road, Colombo; and", paragraphs[1])
        assertTrue(paragraphs[3].contains("registration number CAB-1234"))
        assertTrue(paragraphs[7].contains("within 14 days of this agreement, that is on or before 2026-12-04."))
    }
}
