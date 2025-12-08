package com.example.erpmobile.data.network

import android.util.Log
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response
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
        val host = "vcg5nprb-4008.asse.devtunnels.ms"
        return cookieStore[host]?.find { it.name == "authToken" }?.value
    }

    fun setAuthToken(token: String) {
        if (token.isNotEmpty()) {
            val authCookie = Cookie.Builder()
                .name("authToken")
                .value(token)
                .domain("vcg5nprb-4008.asse.devtunnels.ms")
                .path("/")
                .build()
            
            val host = "vcg5nprb-4008.asse.devtunnels.ms"
            if (!cookieStore.containsKey(host)) {
                cookieStore[host] = mutableListOf()
            }
            
            cookieStore[host]?.removeAll { it.name == "authToken" }
            cookieStore[host]?.add(authCookie)
            
        }
    }
}

object RetrofitClient {
  
    private const val BASE_URL = "https://vcg5nprb-4008.asse.devtunnels.ms/api/v1/"
    
    private val cookieJar = SessionCookieJar()

    private val client = OkHttpClient.Builder()
        .cookieJar(cookieJar)
        .connectTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
        .readTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
        .writeTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .addInterceptor { chain ->
            val request = chain.request().newBuilder()
                .addHeader("Connection", "close")
                .build()
            
            try {
                val response = chain.proceed(request)
                response
            } catch (e: Exception) {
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
