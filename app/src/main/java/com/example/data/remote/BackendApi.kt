package com.example.data.remote

import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class AuthLoginRequest(
    val phoneNumber: String,
    val pin: String
)

@JsonClass(generateAdapter = true)
data class RegisterShopApiRequest(
    val shopName: String,
    val ownerName: String,
    val phoneNumber: String,
    val pin: String
)

@JsonClass(generateAdapter = true)
data class AuthLoginResponse(
    val accessToken: String,
    val shopId: String,
    val shopCode: String,
    val shopName: String
)

@JsonClass(generateAdapter = true)
data class SyncTransactionPayload(
    val clientTxUuid: String,
    val intent: String,
    val paymentStatus: String,
    val totalAmountKes: Long,
    val amountPaidKes: Long,
    val balanceDueKes: Long,
    val customerId: String?,
    val customerName: String?,
    val summary: String,
    val itemsJson: String,
    val rawTranscript: String,
    val timestampMillis: Long,
    val previousHash: String,
    val currentHash: String
)

@JsonClass(generateAdapter = true)
data class SyncBatchRequest(
    val shopCode: String,
    val transactions: List<SyncTransactionPayload>
)

@JsonClass(generateAdapter = true)
data class SyncBatchResponse(
    val acceptedUuids: List<String>,
    val rejectedUuids: List<String>,
    val merkleRoot: String?,
    val blockchainTxHash: String?,
    val message: String
)

@JsonClass(generateAdapter = true)
data class AnchorResponse(
    val batchId: String,
    val merkleRoot: String,
    val txCount: Int,
    val blockchainTxHash: String,
    val explorerUrl: String
)

@JsonClass(generateAdapter = true)
data class PublicCreditProofResponse(
    val shopCode: String,
    val shopName: String,
    val totalVerifiedSalesKes: Long,
    val totalDeniIssuedKes: Long,
    val deniRepaymentRatioPercent: Int,
    val anchoredBatchCount: Int,
    val latestMerkleRoot: String?,
    val latestBlockchainTxHash: String?,
    val explorerUrl: String?
)

interface ZynvetaBackendApi {
    @POST("api/v1/auth/register")
    suspend fun register(@Body request: RegisterShopApiRequest): AuthLoginResponse

    @POST("api/v1/auth/login")
    suspend fun login(@Body request: AuthLoginRequest): AuthLoginResponse

    @POST("api/v1/sync/batch")
    suspend fun syncBatch(
        @Header("Authorization") bearerToken: String,
        @Body request: SyncBatchRequest
    ): SyncBatchResponse

    @POST("api/v1/blockchain/anchor/{shopId}")
    suspend fun triggerAnchor(
        @Header("Authorization") bearerToken: String,
        @Path("shopId") shopId: String
    ): AnchorResponse

    @GET("api/v1/public/verify-credit/{shopCode}")
    suspend fun verifyCredit(
        @Path("shopCode") shopCode: String
    ): PublicCreditProofResponse
}

object BackendClientFactory {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    fun create(baseUrl: String): ZynvetaBackendApi? {
        val trimmed = baseUrl.trim()
        if (trimmed.isBlank()) return null
        val normalized = if (trimmed.endsWith("/")) trimmed else "$trimmed/"
        if (!normalized.startsWith("https://") && !normalized.startsWith("http://")) return null

        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        val okHttp = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(25, TimeUnit.SECONDS)
            .addInterceptor(logging)
            .build()

        return Retrofit.Builder()
            .baseUrl(normalized)
            .client(okHttp)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(ZynvetaBackendApi::class.java)
    }
}
