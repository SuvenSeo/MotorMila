package lk.motormila.app.ui.trust

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The removal form's gate and payload, pinned to
 * `backend/app/routers/legal_requests.py::RemovalCreate` and the checks in
 * `src/pages/RemovalRequest.tsx`.
 */
class RemovalDraftTest {

    private val valid = RemovalDraft(
        listingUrl = "https://motormila.pages.dev/listing/12345",
        email = "seller@example.lk",
        confirmed = true,
    )

    @Test
    fun aCompleteRequestHasNoIssue() {
        assertNull(valid.issue())
    }

    @Test
    fun theLinkMustBeAFullHttpUrl() {
        assertEquals(RemovalIssue.URL, valid.copy(listingUrl = "").issue())
        assertEquals(RemovalIssue.URL, valid.copy(listingUrl = "motormila.pages.dev/listing/1").issue())
        assertEquals(RemovalIssue.URL, valid.copy(listingUrl = "ftp://example.com/ad").issue())
        assertNull(valid.copy(listingUrl = "  https://ikman.lk/en/ad/toyota-aqua-2017  ").issue())
        assertNull(valid.copy(listingUrl = "HTTP://example.lk/ad").issue())
    }

    @Test
    fun theEmailMustLookLikeAnAddress() {
        assertEquals(RemovalIssue.EMAIL, valid.copy(email = "").issue())
        assertEquals(RemovalIssue.EMAIL, valid.copy(email = "seller@example").issue())
        assertEquals(RemovalIssue.EMAIL, valid.copy(email = "seller example.lk").issue())
        assertNull(valid.copy(email = "first.last+tag@example.co.uk").issue())
    }

    @Test
    fun theAccuracyCheckIsRequired() {
        assertEquals(RemovalIssue.CONFIRM, valid.copy(confirmed = false).issue())
    }

    @Test
    fun theLinkIsCheckedBeforeTheEmailAndTheCheckBeforeSending() {
        assertEquals(RemovalIssue.URL, RemovalDraft().issue())
        assertEquals(RemovalIssue.EMAIL, RemovalDraft(listingUrl = "https://ikman.lk/en/ad/1").issue())
        assertEquals(RemovalIssue.CONFIRM, RemovalDraft(listingUrl = "https://ikman.lk/en/ad/1", email = "a@b.lk").issue())
    }

    @Test
    fun thePathChooserPrePicksReasonAndRole() {
        val listing = RemovalDraft().choosePath(RemovalPath.LISTING)
        assertEquals(RemovalReason.MY_LISTING, listing.reason)
        assertEquals(RemovalRole.SELLER, listing.role)

        val data = RemovalDraft().choosePath(RemovalPath.MY_DATA)
        assertEquals(RemovalReason.PERSONAL_DATA, data.reason)
        assertEquals(RemovalRole.PICTURED_PERSON, data.role)
    }

    @Test
    fun thePathIsDerivedFromTheReason() {
        assertTrue(RemovalPath.MY_DATA.matches(RemovalReason.PERSONAL_DATA))
        assertTrue(RemovalPath.MY_DATA.matches(RemovalReason.COPYRIGHT))
        assertFalse(RemovalPath.MY_DATA.matches(RemovalReason.MY_LISTING))
        assertTrue(RemovalPath.LISTING.matches(RemovalReason.SOLD_OR_OUTDATED))
        assertTrue(RemovalPath.LISTING.matches(RemovalReason.INACCURATE))
        assertTrue(RemovalPath.LISTING.matches(RemovalReason.OTHER))
    }

    @Test
    fun thePayloadTrimsAndOmitsEmptyOptionals() {
        val body = valid.copy(
            listingUrl = "   https://ikman.lk/en/ad/123  ",
            reason = RemovalReason.COPYRIGHT,
            role = RemovalRole.RIGHTS_HOLDER,
            details = "  photo 3  ",
            name = "   ",
            email = " seller@example.lk ",
            phone = "",
        ).forServer()

        assertEquals("https://ikman.lk/en/ad/123", body.listingUrl)
        assertEquals("copyright", body.reason)
        assertEquals("rights_holder", body.requesterRole)
        assertEquals("photo 3", body.details)
        assertNull(body.name)
        assertEquals("seller@example.lk", body.email)
        assertNull(body.phone)
        assertTrue(body.confirmAccurate)
    }

    @Test
    fun everyReasonAndRoleUsesTheBackendWireName() {
        assertEquals(
            listOf("my_listing", "personal_data", "copyright", "sold_or_outdated", "inaccurate", "other"),
            RemovalReason.entries.map { it.wire },
        )
        assertEquals(
            listOf("seller", "rights_holder", "pictured_person", "other"),
            RemovalRole.entries.map { it.wire },
        )
    }
}
