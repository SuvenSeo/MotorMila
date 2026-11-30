package lk.motormila.app.ui.account

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import lk.motormila.app.BuildConfig
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST

/**
 * The emailed deletion request (`POST legal/account-deletion` in
 * backend/app/routers/legal_requests.py) — the path for people who are not
 * signed in. Signed-in deletion uses the existing `DELETE auth/me` route on the
 * auth repository, so nothing here duplicates it.
 */
@Serializable
data class AccountDeletionRequestDto(
    val email: String,
    val details: String? = null,
    val confirm: Boolean = true,
    val website: String? = null,
)

@Serializable
data class LegalReceiptDto(
    val ok: Boolean = true,
    val reference: String = "",
    val dueAt: String = "",
    val message: String = "",
)

interface AccountLegalApi {
    @POST("legal/account-deletion")
    suspend fun requestAccountDeletion(@Body body: AccountDeletionRequestDto): LegalReceiptDto
}

internal fun buildAccountLegalApi(client: OkHttpClient, json: Json): AccountLegalApi =
    Retrofit.Builder()
        .baseUrl(BuildConfig.BASE_URL.trim().trimEnd('/') + "/")
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(AccountLegalApi::class.java)

@Singleton
class AccountLegalRepository @Inject constructor(
    private val client: OkHttpClient,
    private val json: Json,
) {
    private val api: AccountLegalApi by lazy { buildAccountLegalApi(client, json) }

    suspend fun requestAccountDeletion(email: String, details: String?): LegalReceiptDto =
        api.requestAccountDeletion(
            AccountDeletionRequestDto(
                email = email.trim(),
                details = details?.trim()?.ifBlank { null },
                confirm = true,
            ),
        )
}
