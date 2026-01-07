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
        viewModelScope.launch {
            val startedAt = System.currentTimeMillis()
            try {
                val response: RetrofitResponse<LoginResponse> =
                    repository.login(LoginRequest(email, password))
                val elapsedMs = System.currentTimeMillis() - startedAt
                Log.d(
                    TAG,
                    "login response in ${elapsedMs}ms; email=${email.take(2)}***; " +
                        "code=${response.code()}; message=${response.message()}"
                )
                if (response.isSuccessful) {
                    response.body()?.let {
                        Log.d(TAG, "login success; body=$it")
                        _loginResult.postValue(Result.success(it))
                    } ?: run {
                        Log.w(TAG, "login success but empty body")
                        _loginResult.postValue(Result.failure(Exception("Empty response body")))
                    }
                } else {
                    val errorBody = runCatching { response.errorBody()?.string() }.getOrNull()
                    Log.w(
                        TAG,
                        "login failed; code=${response.code()}; message=${response.message()}; " +
                            "errorBody=${errorBody ?: "null"}"
                    )
                    val errorMsg = "Error ${response.code()} : ${response.message()}"
                    Log.e(TAG, errorMsg)
                    _loginResult.postValue(Result.failure(Exception(errorMsg)))
                }

            } catch (e: Exception) {
                Log.e(TAG, "Login exception: ${e.message}", e)
                _loginResult.postValue(Result.failure(e))
            }
        }
    }
    fun loginSelectedOrg(email: String, password: String, orgId: Int, schema: String) {
        viewModelScope.launch {
            try {
                val response = repository.loginSelectedOrg(
                    SelectedOrgLoginRequest(email, password, orgId, schema)
                )
                if (response.isSuccessful) {
                    response.body()?.let {
                        _loginResult.postValue(Result.success(it))
                    } ?: run {
                        _loginResult.postValue(Result.failure(Exception("Empty response body")))
                    }
                } else {
                    _loginResult.postValue(Result.failure(Exception("Error ${response.code()}")))
                }
            } catch (e: Exception) {
                _loginResult.postValue(Result.failure(e))
            }
        }
    }

}
