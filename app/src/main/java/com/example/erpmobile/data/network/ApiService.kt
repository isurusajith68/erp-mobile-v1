package com.example.erpmobile.data.network

import com.example.erpmobile.data.model.LoginRequest
import com.example.erpmobile.data.model.LoginResponse
import com.example.erpmobile.data.model.PropertyChangeResponse
import com.example.erpmobile.data.model.PropertiesResponse
import com.example.erpmobile.data.model.SelectedOrgLoginRequest
import com.example.erpmobile.data.model.Booking
import com.example.erpmobile.data.model.BookingsResponse
import com.example.erpmobile.data.model.PriceScheduleResponse
import com.example.erpmobile.data.model.PropertyInfoResponse
import com.example.erpmobile.data.model.TagsResponse
import com.example.erpmobile.data.model.UserDetailsResponse
import com.example.erpmobile.data.model.VerifyTokenResponse
import com.example.erpmobile.data.model.SubscribeRequest
import com.example.erpmobile.data.model.UnsubscribeRequest
import com.example.erpmobile.data.model.RegisterTokenRequest
import com.example.erpmobile.data.model.RegisterDeviceRequest
import com.example.erpmobile.data.model.ApiResponse
import com.google.gson.JsonElement
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.Response
import retrofit2.Response as RetrofitResponse

interface ApiService {
    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): RetrofitResponse<LoginResponse>

    @POST("auth/login-selected-organization")
    suspend fun loginSelectedOrg(@Body request: SelectedOrgLoginRequest): RetrofitResponse<LoginResponse>

    @GET("auth/verify-token")
    suspend fun verifyToken(): RetrofitResponse<VerifyTokenResponse>

    @GET("auth/user-info")
    suspend fun getUserInfo(): RetrofitResponse<UserDetailsResponse>

    @GET("auth/properties")
    suspend fun getProperties(): RetrofitResponse<PropertiesResponse>

    @GET("auth/change-property/{id}")
    suspend fun changeProperty(@Path("id") id: Int): RetrofitResponse<PropertyChangeResponse>

    @Multipart
    @POST("extract/invoice")
    suspend fun extractMarketingData(@Part image: MultipartBody.Part): RetrofitResponse<JsonElement>

    @POST("upload/image")
    suspend fun uploadImage(@Body request: Map<String, String>): RetrofitResponse<JsonElement>

    @GET("bookings/all-bookings-mobile")
    suspend fun getAllBookings(@Query("month") month: Int): RetrofitResponse<BookingsResponse>

    @GET("bookings/daily-bookings-mobile")
    suspend fun getDailyBookings(): RetrofitResponse<BookingsResponse>

    @GET("bookings/getprice-today-details-mobile")
    suspend fun getDailyPrices(): RetrofitResponse<PriceScheduleResponse>

    @GET("property/info")
    suspend fun getPropertyInfo(): RetrofitResponse<PropertyInfoResponse>

    @GET("property/gettags")
    suspend fun getTags(): RetrofitResponse<TagsResponse>

    @POST("notifications/subscribe-topic")
    suspend fun subscribeToTopic(@Body request: SubscribeRequest): RetrofitResponse<ApiResponse>

    @POST("notifications/unsubscribe-topic")
    suspend fun unsubscribeFromTopic(@Body request: UnsubscribeRequest): RetrofitResponse<ApiResponse>

    @POST("notifications/register-device")
    suspend fun registerDevice(@Body request: RegisterDeviceRequest): RetrofitResponse<ApiResponse>
}
