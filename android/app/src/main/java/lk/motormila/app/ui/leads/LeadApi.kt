package lk.motormila.app.ui.leads

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import lk.motormila.app.BuildConfig
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

/**
 * Partner leads (`backend/app/routers/leads.py`). A second Retrofit service,
 * built from the app's own OkHttp client (so the bearer token and the fail-fast
 * timeouts still apply) instead of widening the shared MotormilaApiService.
 */
@Serializable
data class LeadPartner(
    val id: String,
    val name: String,
    val licence: String? = null,
    val privacyUrl: String? = null,
)

@Serializable
data class LeadPartnersResponse(
    val kind: String = "",
    val available: Boolean = false,
    val partners: List<LeadPartner> = emptyList(),
)

@Serializable
data class LeadReceipt(
    val ok: Boolean = true,
    val reference: String = "",
    val routedTo: List<String> = emptyList(),
    val message: String = "",
)

/** Snake-case wire body; `explicitNulls = false` on the shared Json drops unset fields. */
@Serializable
data class LeadRequestBody(
    val kind: String,
    val name: String,
    val phone: String,
    val email: String? = null,
    val district: String? = null,
    val vehicle: String? = null,
    @SerialName("listing_id") val listingId: Int? = null,
    @SerialName("budget_lkr") val budgetLkr: Int? = null,
    @SerialName("down_payment_lkr") val downPaymentLkr: Int? = null,
    @SerialName("preferred_date") val preferredDate: String? = null,
    val notes: String? = null,
    @SerialName("source_page") val sourcePage: String? = null,
    val consent: Boolean,
    @SerialName("consent_version") val consentVersion: String,
    /** The API rejects a submit whose ids differ from the partners it would route to. */
    @SerialName("partner_ids") val partnerIds: List<String> = emptyList(),
    val website: String? = null,
)

interface LeadApi {
    @GET("leads/partners")
    suspend fun partners(@Query("kind") kind: String): LeadPartnersResponse

    @POST("leads")
    suspend fun submit(@Body body: LeadRequestBody): LeadReceipt
}

internal fun buildLeadApi(client: OkHttpClient, json: Json): LeadApi =
    Retrofit.Builder()
        .baseUrl(BuildConfig.BASE_URL.trim().trimEnd('/') + "/")
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(LeadApi::class.java)

@Singleton
class LeadRepository @Inject constructor(
    private val client: OkHttpClient,
    private val json: Json,
) {
    private val api: LeadApi by lazy { buildLeadApi(client, json) }

    suspend fun partners(kind: LeadKind): List<LeadPartner> = api.partners(kind.wire).partners

    suspend fun submit(body: LeadRequestBody): LeadReceipt = api.submit(body)
}
