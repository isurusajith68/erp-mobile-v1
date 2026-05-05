package com.example.erpmobile.repository

import android.util.Log
import com.example.erpmobile.data.model.LoginRequest
import com.example.erpmobile.data.model.LoginResponse
import com.example.erpmobile.data.model.SelectedOrgLoginRequest
import com.example.erpmobile.data.network.RetrofitClient
import retrofit2.Response as RetrofitResponse

class AuthRepository {

    companion object {
        private const val TAG = "AuthRepository"
    }

    suspend fun login(request: LoginRequest): RetrofitResponse<LoginResponse> {
        Log.d(TAG, "Calling login API | email=${request.email}")
        Log.d(TAG, "Base URL: ${RetrofitClient.BASE_URL}")
        Log.d(TAG, "Full endpoint: ${RetrofitClient.BASE_URL}auth/login")
        val response = RetrofitClient.apiService.login(request)
        Log.d(TAG, "login() returned code=${response.code()}")
        return response
    }

    suspend fun loginSelectedOrg(request: SelectedOrgLoginRequest): RetrofitResponse<LoginResponse> {
        Log.d(TAG, "Calling loginSelectedOrg API | orgId=${request.organizationId}, schema=${request.schemaname}")
        val response = RetrofitClient.apiService.loginSelectedOrg(request)
        Log.d(TAG, "loginSelectedOrg() returned code=${response.code()}")
        return response
    }
}
