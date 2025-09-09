package com.example.erpmobile.data.network

import com.example.erpmobile.data.model.LoginRequest
import com.example.erpmobile.data.model.LoginResponse
import com.example.erpmobile.data.model.PropertyChangeResponse
import com.example.erpmobile.data.model.PropertiesResponse
import com.example.erpmobile.data.model.SelectedOrgLoginRequest
import com.example.erpmobile.data.model.VerifyTokenResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

interface ApiService {
    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): Response<LoginResponse>

    @POST("auth/login-selected-organization")
    suspend fun loginSelectedOrg(@Body request: SelectedOrgLoginRequest): Response<LoginResponse>

    @GET("auth/verify-token")
    suspend fun verifyToken(): Response<VerifyTokenResponse>

    @GET("auth/properties")
    suspend fun getProperties(): Response<PropertiesResponse>

    @GET("auth/change-property/{id}")
    suspend fun changeProperty(@Path("id") id: Int): Response<PropertyChangeResponse>
}
