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

    private val _loginResult = MutableLiveData<Result<LoginResponse>>()
    val loginResult: LiveData<Result<LoginResponse>> = _loginResult

    fun login(email: String, password: String) {
        viewModelScope.launch {
            try {
                val response: RetrofitResponse<LoginResponse> =
                    repository.login(LoginRequest(email, password))

                if (response.isSuccessful) {
                    response.body()?.let {
                        _loginResult.postValue(Result.success(it))
                    } ?: run {
                        _loginResult.postValue(Result.failure(Exception("Empty response body")))
                    }
                } else {
                    val errorMsg = "Error ${response.code()} : ${response.message()}"
                    Log.e("LoginViewModel", errorMsg)
                    _loginResult.postValue(Result.failure(Exception(errorMsg)))
                }

            } catch (e: Exception) {
                Log.e("LoginViewModel", "Login Exception: ${e.message}", e)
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
