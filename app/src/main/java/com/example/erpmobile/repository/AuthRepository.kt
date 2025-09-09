package com.example.erpmobile.repository

import com.example.erpmobile.data.model.LoginRequest
import com.example.erpmobile.data.model.LoginResponse
import com.example.erpmobile.data.model.SelectedOrgLoginRequest
import com.example.erpmobile.data.network.RetrofitClient
import retrofit2.Response

class AuthRepository {

    suspend fun login(request: LoginRequest): Response<LoginResponse> {
        return RetrofitClient.apiService.login(request)
    }
    
    suspend fun loginSelectedOrg(request: SelectedOrgLoginRequest): Response<LoginResponse> {
        return RetrofitClient.apiService.loginSelectedOrg(request)
    }
}
