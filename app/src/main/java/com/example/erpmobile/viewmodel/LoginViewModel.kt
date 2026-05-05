package com.example.erpmobile.viewmodel

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.erpmobile.data.model.LoginRequest
import com.example.erpmobile.data.model.LoginResponse
import com.example.erpmobile.data.model.SelectedOrgLoginRequest
import com.example.erpmobile.repository.AuthRepository
import kotlinx.coroutines.launch
import retrofit2.Response as RetrofitResponse

class LoginViewModel(
    private val repository: AuthRepository = AuthRepository()
) : ViewModel() {

    companion object {
        private const val TAG = "LoginViewModel"
    }

    private val _loginResult = MutableLiveData<Result<LoginResponse>>()
    val loginResult: LiveData<Result<LoginResponse>> = _loginResult

    fun login(email: String, password: String) {
        Log.d(TAG, "=== LOGIN STARTED ===")
        Log.d(TAG, "Email: ${email.take(3)}*** | Password length: ${password.length}")

        viewModelScope.launch {
            val startedAt = System.currentTimeMillis()
            try {
                val request = LoginRequest(email, password)
                Log.d(TAG, "Request body: email=${request.email}, password=[HIDDEN]")

                val response: RetrofitResponse<LoginResponse> = repository.login(request)
                val elapsedMs = System.currentTimeMillis() - startedAt

                Log.d(TAG, "--- RESPONSE RECEIVED in ${elapsedMs}ms ---")
                Log.d(TAG, "HTTP Code    : ${response.code()}")
                Log.d(TAG, "HTTP Message : ${response.message()}")
                Log.d(TAG, "Headers      : ${response.headers()}")
                Log.d(TAG, "Raw URL      : ${response.raw().request.url}")
                Log.d(TAG, "Method       : ${response.raw().request.method}")

                if (response.isSuccessful) {
                    val body = response.body()
                    Log.d(TAG, "SUCCESS - Body: $body")
                    if (body != null) {
                        Log.d(TAG, "  success flag : ${body.success}")
                        Log.d(TAG, "  message      : ${body.message}")
                        Log.d(TAG, "  user         : ${body.user}")
                        Log.d(TAG, "  organization : ${body.organization}")
                        Log.d(TAG, "  orgs count   : ${body.organizations?.size}")
                        _loginResult.postValue(Result.success(body))
                    } else {
                        Log.w(TAG, "SUCCESS but body is NULL")
                        _loginResult.postValue(Result.failure(Exception("Empty response body")))
                    }
                } else {
                    val errorBody = runCatching { response.errorBody()?.string() }.getOrNull()
                    Log.e(TAG, "FAILURE - Code: ${response.code()}")
                    Log.e(TAG, "  Error body : ${errorBody ?: "null"}")
                    Log.e(TAG, "  Message    : ${response.message()}")
                    Log.e(TAG, "  Full URL   : ${response.raw().request.url}")
                    _loginResult.postValue(Result.failure(Exception("Error ${response.code()} : ${response.message()}\nBody: $errorBody")))
                }

            } catch (e: Exception) {
                val elapsedMs = System.currentTimeMillis() - startedAt
                Log.e(TAG, "EXCEPTION after ${elapsedMs}ms: ${e::class.simpleName} - ${e.message}", e)
                _loginResult.postValue(Result.failure(e))
            }
        }
    }

    fun loginSelectedOrg(email: String, password: String, orgId: Int, schema: String) {
        Log.d(TAG, "=== LOGIN SELECTED ORG STARTED ===")
        Log.d(TAG, "OrgId: $orgId | Schema: $schema")

        viewModelScope.launch {
            val startedAt = System.currentTimeMillis()
            try {
                val request = SelectedOrgLoginRequest(email, password, orgId, schema)
                Log.d(TAG, "Request: orgId=${request.organizationId}, schema=${request.schemaname}")

                val response = repository.loginSelectedOrg(request)
                val elapsedMs = System.currentTimeMillis() - startedAt

                Log.d(TAG, "--- RESPONSE in ${elapsedMs}ms ---")
                Log.d(TAG, "HTTP Code : ${response.code()}")
                Log.d(TAG, "HTTP Msg  : ${response.message()}")
                Log.d(TAG, "URL       : ${response.raw().request.url}")

                if (response.isSuccessful) {
                    val body = response.body()
                    Log.d(TAG, "SUCCESS - Body: $body")
                    if (body != null) {
                        _loginResult.postValue(Result.success(body))
                    } else {
                        Log.w(TAG, "SUCCESS but body is NULL")
                        _loginResult.postValue(Result.failure(Exception("Empty response body")))
                    }
                } else {
                    val errorBody = runCatching { response.errorBody()?.string() }.getOrNull()
                    Log.e(TAG, "FAILURE - Code: ${response.code()}, Body: $errorBody")
                    _loginResult.postValue(Result.failure(Exception("Error ${response.code()}: $errorBody")))
                }
            } catch (e: Exception) {
                Log.e(TAG, "EXCEPTION: ${e::class.simpleName} - ${e.message}", e)
                _loginResult.postValue(Result.failure(e))
            }
        }
    }

}
