package com.example.erpmobile.repository

import com.example.erpmobile.data.model.LoginRequest
import com.example.erpmobile.data.model.LoginResponse
import com.example.erpmobile.data.network.RetrofitClient
import retrofit2.Response

class AuthRepository {

    suspend fun login(request: LoginRequest): Response<LoginResponse> {
        return RetrofitClient.instance.login(request)
    }
}
