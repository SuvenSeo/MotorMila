package lk.motormila.app.ui.trust

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.Retrofit
import retrofit2.http.Body
import retrofit2.http.POST

/**
 * `POST /api/v1/legal/removal` — `backend/app/routers/legal_requests.py`.
 *
 * The shared [lk.motormila.app.data.remote.MotormilaApiService] has no legal
 * routes, and it is not ours to grow, so this package creates its own Retrofit
 * interface from the same singleton [Retrofit] instance: same base URL, same
 * auth interceptor, same JSON setup.
 */
interface RemovalApi {
    @POST("legal/removal")
    suspend fun requestRemoval(@Body body: RemovalRequestDto): RemovalReceiptDto
}

@Serializable
data class RemovalRequestDto(
    @SerialName("listing_url") val listingUrl: String,
    val reason: String,
    @SerialName("requester_role") val requesterRole: String? = null,
    val details: String? = null,
    val name: String? = null,
    val email: String,
    val phone: String? = null,
    @SerialName("confirm_accurate") val confirmAccurate: Boolean,
)

/** The backend's `LegalReceipt`: a reference, its due time, and a sentence for the requester. */
@Serializable
data class RemovalReceiptDto(
    val reference: String,
    val message: String,
    val dueAt: String? = null,
)

@Module
@InstallIn(SingletonComponent::class)
object RemovalModule {
    @Provides
    @Singleton
    fun provideRemovalApi(retrofit: Retrofit): RemovalApi = retrofit.create(RemovalApi::class.java)
}

/** The one call this screen makes. Errors are mapped by the ViewModel via ErrorMapper. */
class RemovalRepository @javax.inject.Inject constructor(private val api: RemovalApi) {
    suspend fun submit(draft: RemovalDraft): RemovalReceiptDto = api.requestRemoval(draft.forServer())
}
