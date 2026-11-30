package lk.motormila.app.ui.leads

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Mirrors web src/lib/leadConsent.ts, LeadRequestForm.tsx and moneyApi.ts. */
class LeadFormLogicTest {

    @Test
    fun phone_acceptsTheWebsShapes() {
        listOf("0771234567", "077 123 4567", "077-123-4567", "(077) 123 4567", "+94771234567", "94771234567")
            .forEach { assertTrue(it, isSriLankanPhone(it)) }
    }

    @Test
    fun phone_rejectsShortAndForeignNumbers() {
        // The web regex makes the country prefix optional, so a bare nine-digit
        // number is accepted; eight digits and eleven are not.
        listOf("", "07712345", "07712345678", "12345", "abc", "+14771234567")
            .forEach { assertFalse(it, isSriLankanPhone(it)) }
    }

    @Test
    fun lkrAmount_keepsDigitsOnly() {
        assertEquals(6_500_000, lkrAmount("6,500,000"))
        assertEquals(2_000_000, lkrAmount("Rs 2 000 000"))
        assertNull(lkrAmount(""))
        assertNull(lkrAmount("none"))
    }

    @Test
    fun lkrAmount_rejectsAmountsAboveTheApiLimit() {
        assertEquals(1_000_000_000, lkrAmount("1000000000"))
        assertNull(lkrAmount("1000000001"))
    }

    @Test
    fun fieldError_followsTheWebsOrder() {
        val empty = LeadForm()
        assertEquals(LeadField.NAME, leadFieldError(empty))
        assertEquals(LeadField.PHONE, leadFieldError(empty.copy(name = "Ashan")))
        assertEquals(LeadField.CONSENT, leadFieldError(empty.copy(name = "Ashan", phone = "0771234567")))
        assertNull(leadFieldError(empty.copy(name = "Ashan", phone = "0771234567", consent = true)))
    }

    @Test
    fun requestBody_financeCarriesTheDownPaymentNotADate() {
        val body = leadRequestBody(
            LeadKind.FINANCE,
            LeadForm(
                name = "  Ashan  ",
                phone = " 0771234567 ",
                email = "",
                district = "Colombo",
                vehicle = "Toyota Aqua 2015",
                budget = "6,500,000",
                downPayment = "2,000,000",
                preferredDate = "2026-12-05",
                notes = "",
                consent = true,
            ),
            partnerIds = listOf("p1"),
        )
        assertEquals("finance", body.kind)
        assertEquals("Ashan", body.name)
        assertEquals("0771234567", body.phone)
        assertNull(body.email)
        assertEquals("Colombo", body.district)
        assertEquals(6_500_000, body.budgetLkr)
        assertEquals(2_000_000, body.downPaymentLkr)
        assertNull(body.preferredDate)
        assertNull(body.notes)
        assertEquals("/finance", body.sourcePage)
        assertEquals("finance-v1", body.consentVersion)
        assertTrue(body.consent)
        assertEquals(listOf("p1"), body.partnerIds)
    }

    @Test
    fun requestBody_inspectionCarriesTheDateNotADownPayment() {
        val body = leadRequestBody(
            LeadKind.INSPECTION,
            LeadForm(
                name = "Nimal",
                phone = "0712345678",
                email = "n@example.lk",
                budget = "4000000",
                downPayment = "1000000",
                preferredDate = "2026-12-05",
                consent = true,
            ),
            partnerIds = listOf("insp"),
        )
        assertEquals("inspection", body.kind)
        assertEquals("inspection-v1", body.consentVersion)
        assertEquals("n@example.lk", body.email)
        assertNull(body.downPaymentLkr)
        assertEquals("2026-12-05", body.preferredDate)
        assertEquals("/inspection", body.sourcePage)
    }

    @Test
    fun requestBody_insuranceHasNeitherExtraField() {
        val body = leadRequestBody(LeadKind.INSURANCE, LeadForm(name = "A", phone = "0771234567", consent = true), emptyList())
        assertEquals("insurance-v1", body.consentVersion)
        assertNull(body.downPaymentLkr)
        assertNull(body.preferredDate)
        assertNull(body.budgetLkr)
        assertEquals("/insurance", body.sourcePage)
    }

    @Test
    fun partnerLabel_appendsTheLicenceOnlyWhenPublished() {
        assertEquals("Lanka Leasing (FLC 123)", leadPartnerLabel("Lanka Leasing", "FLC 123"))
        assertEquals("Lanka Leasing", leadPartnerLabel("Lanka Leasing", null))
        assertEquals("Lanka Leasing", leadPartnerLabel("Lanka Leasing", "  "))
    }

    @Test
    fun routedNames_followTheFormOrderAndSkipUnknownIds() {
        val partners = listOf(
            LeadPartner("a", "Alpha Lease", "L1"),
            LeadPartner("b", "Beta Finance"),
        )
        assertEquals(listOf("Alpha Lease (L1)"), routedPartnerNames(listOf("a", "zzz"), partners))
        assertEquals(emptyList<String>(), routedPartnerNames(emptyList(), partners))
    }

    @Test
    fun errorMapping_matchesTheApi() {
        assertEquals(LeadError.PartnersChanged, leadErrorForStatus(409))
        assertEquals(LeadError.Invalid, leadErrorForStatus(422))
        assertEquals(LeadError.RateLimited, leadErrorForStatus(429))
        assertEquals(LeadError.Unavailable, leadErrorForStatus(503))
        assertEquals(LeadError.Failed, leadErrorForStatus(500))
        assertEquals(LeadError.Failed, leadErrorForStatus(400))
    }

    @Test
    fun kindFallsBackToFinance() {
        assertEquals(LeadKind.FINANCE, LeadKind.fromWire(null))
        assertEquals(LeadKind.FINANCE, LeadKind.fromWire("leasing"))
        assertEquals(LeadKind.INSPECTION, LeadKind.fromWire("Inspection"))
        assertEquals(LeadKind.INSURANCE, LeadKind.fromWire(" insuRance "))
    }

    /** The backend stores the exact text; a drift here would fail CONSENT_TEXTS lookup. */
    @Test
    fun consentTextsAreTheBackendsVerbatimStrings() {
        assertEquals("finance-v1", LeadConsents.finance.version)
        assertEquals(
            "I agree that MotorMila may store my name, phone number and the details above and share them with " +
                "the leasing or finance partner(s) listed on this form so they can contact me about a quote. " +
                "Partners are independent companies; MotorMila does not lend money or approve credit. " +
                "I can withdraw consent or ask for my data to be deleted at any time by emailing the privacy contact " +
                "in the Privacy Policy.",
            LeadConsents.finance.text,
        )
        assertEquals("inspection-v1", LeadConsents.inspection.version)
        assertEquals(
            "I agree that MotorMila may store my name, phone number and the details above and share them with " +
                "the inspection partner listed on this form so they can arrange the inspection with me. " +
                "The inspection is carried out by the partner, not by MotorMila. I can withdraw consent or ask for " +
                "my data to be deleted at any time.",
            LeadConsents.inspection.text,
        )
        assertEquals("insurance-v1", LeadConsents.insurance.version)
        assertEquals(
            "I agree that MotorMila may store my name, phone number and the details above and pass them to the " +
                "licensed insurance broker listed on this form so they can contact me with a quote. MotorMila is not " +
                "an insurer or insurance broker and does not give insurance advice. I can withdraw consent or ask for " +
                "my data to be deleted at any time.",
            LeadConsents.insurance.text,
        )
    }
}
