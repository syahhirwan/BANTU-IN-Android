package com.example.bantu_in

import retrofit2.Call
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Query


data class UserRequest(
    val name: String,
    val email: String,
    val phone: String,
    val role: String,
    val latitude: Double,
    val longitude: Double
)

data class LocationResponse(
    val type: String,
    val coordinates: List<Double>
)

data class UserResponse(
    val name: String,
    val email: String,
    val role: String,
    val location: LocationResponse
)

data class LoginRequest(
    val input: String,
    val password: String?,
    val method: String
)

data class UpdateEmailRequest(
    val oldEmail: String,
    val newEmail: String
)

data class UpdatePasswordRequest(
    val email: String,
    val oldPassword: String,
    val newPassword: String
)
data class ApiResponse(
    val message: String
)

data class OsrmResponse(
    val routes: List<OsrmRoute>?
)

data class OsrmRoute(
    val distance: Double,
    val duration: Double
)

data class StatusUpdateRequest(
    val identifier: String,
    val isOnline: Boolean,
    val latitude: Double,
    val longitude: Double
)

// 🔥 HANYA ADA SATU CLASS INI SEKARANG (TIDAK KEMBAR LAGI)
data class OrderStatusRequest(
    val orderId: String,
    val status: String,
    val alasanTolak: String? = null
)

data class OrderRequest(
    val pelangganEmail: String,
    val mitraNama: String,
    val kategoriJasa: String,
    val hargaTawaran: String
)

data class OrderResponse(
    val _id: String,
    val pelangganEmail: String,
    val mitraNama: String,
    val kategoriJasa: String,
    val hargaTawaran: String,
    val status: String,
    val alasanTolak: String? = null
)

interface BantuInApi {
    @POST("api/register")
    fun registerUser(@Body request: UserRequest): Call<ApiResponse>

    @POST("api/users/login")
    fun loginUser(@Body request: LoginRequest): Call<ApiResponse>

    @GET("api/users/check")
    fun checkAccount(@Query("input") input: String): Call<ApiResponse>

    @GET("api/users/profile")
    fun getUserProfile(@Query("identifier") identifier: String): Call<UserProfile>

    @GET("api/workers/nearby")
    fun getNearbyWorkers(
        @Query("latitude") lat: Double,
        @Query("longitude") lng: Double,
        @Query("radiusInKm") radiusInKm: Double,
        @Query("role") role: String
    ): Call<List<UserResponse>>

    @PUT("api/workers/status")
    fun updateWorkerStatus(@Body request: StatusUpdateRequest): Call<ApiResponse>

    @POST("api/orders")
    fun buatPesanan(@Body request: OrderRequest): Call<ApiResponse>

    @GET("api/orders/mitra")
    fun getPesananMasuk(@Query("namaMitra") namaMitra: String): Call<List<OrderResponse>>

    @PUT("api/orders/status")
    fun updateOrderStatus(@Body request: OrderStatusRequest): Call<ApiResponse>

    @PUT("api/users/update-email")
    fun updateEmail(@Body request: UpdateEmailRequest): Call<ApiResponse>

    @PUT("api/users/update-password")
    fun updatePassword(@Body request: UpdatePasswordRequest): Call<ApiResponse>

    @GET("api/orders/user")
    fun getRiwayatUser(@Query("email") email: String): Call<List<OrderResponse>>

    @DELETE("api/users/delete")
    fun deleteUserAccount(@Query("identifier") identifier: String): Call<ApiResponse>

    companion object {
        private const val BASE_URL = "http://217.217.46.219:3000/"
        fun create(): BantuInApi {
            // 🔥 TAMBAHKAN INI: Memaksa Android bersabar menunggu balasan server
            val okHttpClient = okhttp3.OkHttpClient.Builder()
                .connectTimeout(40, java.util.concurrent.TimeUnit.SECONDS)
                .readTimeout(40, java.util.concurrent.TimeUnit.SECONDS)
                .writeTimeout(40, java.util.concurrent.TimeUnit.SECONDS)
                .build()

            val retrofit = Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(okHttpClient) // 🔥 PASANG DI SINI
                .addConverterFactory(GsonConverterFactory.create())
                .build()

            return retrofit.create(BantuInApi::class.java)
        }
    }
}