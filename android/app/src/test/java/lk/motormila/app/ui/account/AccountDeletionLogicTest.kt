package lk.motormila.app.ui.account

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Mirrors web src/lib/accountApi.ts and the web account-deletion page's gates. */
class AccountDeletionLogicTest {

    @Test
    fun confirmWord_ignoresCaseAndPadding() {
        assertTrue(confirmsDeletion("DELETE"))
        assertTrue(confirmsDeletion(" delete "))
        assertTrue(confirmsDeletion("Delete"))
        assertFalse(confirmsDeletion(""))
        assertFalse(confirmsDeletion("delete me"))
        assertFalse(confirmsDeletion("DELETED"))
    }

    @Test
    fun emailShape_matchesTheWebsPattern() {
        assertTrue(isEmailAddress("a@b.lk"))
        assertTrue(isEmailAddress("  ashan.perera@example.com  "))
        assertFalse(isEmailAddress(""))
        assertFalse(isEmailAddress("a@b"))
        assertFalse(isEmailAddress("a b@c.lk"))
        assertFalse(isEmailAddress("@b.lk"))
    }

    @Test
    fun deleteFailure_matchesTheWebStatusCodes() {
        assertEquals(DeleteFailure.UNAUTHENTICATED, deleteFailureForStatus(401))
        assertEquals(DeleteFailure.WRONG_PASSWORD, deleteFailureForStatus(403))
        assertEquals(DeleteFailure.NOT_FOUND, deleteFailureForStatus(404))
        assertEquals(DeleteFailure.MANAGED, deleteFailureForStatus(409))
        assertEquals(DeleteFailure.RATE_LIMITED, deleteFailureForStatus(429))
        assertEquals(DeleteFailure.UNAVAILABLE, deleteFailureForStatus(503))
        assertEquals(DeleteFailure.UNKNOWN, deleteFailureForStatus(418))
    }

    @Test
    fun requestError_matchesTheLegalApi() {
        assertEquals(AccountRequestError.Invalid, accountRequestErrorForStatus(422))
        assertEquals(AccountRequestError.RateLimited, accountRequestErrorForStatus(429))
        assertEquals(AccountRequestError.Unavailable, accountRequestErrorForStatus(503))
        assertEquals(AccountRequestError.Failed, accountRequestErrorForStatus(400))
    }
}
