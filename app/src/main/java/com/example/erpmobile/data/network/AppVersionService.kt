package com.example.erpmobile.data.network

import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

data class GitHubRelease(
    val tag_name: String,
    val name: String?,
    val body: String?,
    val prerelease: Boolean = false,
    val draft: Boolean = false,
    val assets: List<GitHubAsset> = emptyList()
)

data class GitHubAsset(
    val name: String,
    val browser_download_url: String,
    val size: Long = 0
)

data class UpdateInfo(
    val latestVersion: String,
    val notes: String?,
    val apkUrl: String
)

object AppVersionService {

    private const val LATEST_RELEASE_URL =
        "https://api.github.com/repos/isurusajith68/erp-mobile-v1/releases/latest"

    private val client by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()
    }

    private val gson = Gson()

    suspend fun checkForUpdate(currentVersionName: String): UpdateInfo? = withContext(Dispatchers.IO) {
        val release = fetchLatestRelease() ?: return@withContext null
        if (release.draft || release.prerelease) return@withContext null

        val latest = release.tag_name.trim().removePrefix("v").removePrefix("V")
        if (!isNewer(latest, currentVersionName)) return@withContext null

        val apkAsset = release.assets.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }
            ?: return@withContext null

        UpdateInfo(
            latestVersion = latest,
            notes = release.body?.takeIf { it.isNotBlank() },
            apkUrl = apkAsset.browser_download_url
        )
    }

    private fun fetchLatestRelease(): GitHubRelease? {
        return try {
            val req = Request.Builder()
                .url(LATEST_RELEASE_URL)
                .header("Accept", "application/vnd.github+json")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val body = resp.body?.string() ?: return null
                gson.fromJson(body, GitHubRelease::class.java)
            }
        } catch (e: Exception) {
            null
        }
    }

    /** Compares dotted version strings like 1.0.1 > 1.0.0. Non-numeric parts are ignored. */
    private fun isNewer(remote: String, local: String): Boolean {
        val r = remote.split(".").mapNotNull { it.toIntOrNull() }
        val l = local.split(".").mapNotNull { it.toIntOrNull() }
        for (i in 0 until maxOf(r.size, l.size)) {
            val a = r.getOrNull(i) ?: 0
            val b = l.getOrNull(i) ?: 0
            if (a > b) return true
            if (a < b) return false
        }
        return false
    }
}
