package com.example.erpmobile.data.network

import android.util.Log
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class SessionCookieJar : CookieJar {
    private val cookieStore: MutableMap<String, MutableList<Cookie>> = mutableMapOf()

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        val host = url.host
        if (!cookieStore.containsKey(host)) {
            cookieStore[host] = mutableListOf()
        }
        
        cookies.forEach { newCookie ->
            cookieStore[host]?.removeAll { it.name == newCookie.name }
            cookieStore[host]?.add(newCookie)
            Log.d("COOKIE_SAVE", "${newCookie.name} = ${newCookie.value}")
        }
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        val host = url.host
        val cookies = cookieStore[host] ?: mutableListOf()
        
        val validCookies = cookies.filter { !it.value.isNullOrEmpty() }
        
        validCookies.forEach {
            Log.d("COOKIE_LOAD", "➡️ Sending Cookie: ${it.name} = ${it.value}")
        }
        return validCookies
    }

    fun getAuthToken(): String? {
        val host = "api.ceyinfo.com"
        return cookieStore[host]?.find { it.name == "authToken" }?.value
    }

    fun setAuthToken(token: String) {
        if (token.isNotEmpty()) {
            val authCookie = Cookie.Builder()
                .name("authToken")
                .value(token)
                .domain("api.ceyinfo.com")
                .path("/")
                .build()
            
            val host = "api.ceyinfo.com"
            if (!cookieStore.containsKey(host)) {
                cookieStore[host] = mutableListOf()
            }
            
            cookieStore[host]?.removeAll { it.name == "authToken" }
            cookieStore[host]?.add(authCookie)
            
        }
    }
}

object RetrofitClient {

    const val BASE_URL = "https://api.ceyinfo.com/api/v1/"
    
    private val cookieJar = SessionCookieJar()

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    private val client = OkHttpClient.Builder()
        .cookieJar(cookieJar)
        .connectTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
        .readTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
        .writeTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .addInterceptor(loggingInterceptor)
        .addInterceptor { chain ->
            val original = chain.request()
            Log.d("RetrofitClient", ">>> REQUEST <<<")
            Log.d("RetrofitClient", "URL    : ${original.url}")
            Log.d("RetrofitClient", "Method : ${original.method}")
            Log.d("RetrofitClient", "Headers: ${original.headers}")

            val request = original.newBuilder()
                .addHeader("Connection", "close")
                .build()

            try {
                val response = chain.proceed(request)
                Log.d("RetrofitClient", ">>> RESPONSE <<<")
                Log.d("RetrofitClient", "Code   : ${response.code}")
                Log.d("RetrofitClient", "Message: ${response.message}")
                Log.d("RetrofitClient", "URL    : ${response.request.url}")
                response
            } catch (e: Exception) {
                Log.e("RetrofitClient", "Network error: ${e::class.simpleName} - ${e.message}", e)
                throw e
            }
        }
        .build()

    val apiService: ApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }

    fun setAuthToken(token: String) {
        cookieJar.setAuthToken(token)
    }
    
    fun getAuthToken(): String? {
        return cookieJar.getAuthToken()
    }
}
