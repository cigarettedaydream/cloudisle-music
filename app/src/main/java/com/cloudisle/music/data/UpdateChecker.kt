package com.cloudisle.music.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

data class UpdateInfo(
    val version: String,
    val tag: String,
    val notes: String,
    val releaseUrl: String,
    val downloadUrl: String?,
)

/**
 * 只读取公开 GitHub Releases，不携带账号 Cookie。
 * 更新包由 GitHub 的 release 资产提供。
 */
object UpdateChecker {
    private const val RELEASES_URL =
        "https://api.github.com/repos/cigarettedaydream/cloudisle-music/releases/latest"

    private val json = Json { ignoreUnknownKeys = true }
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    /** 没有新版本时返回 null；网络/接口错误由调用方处理。 */
    suspend fun check(currentVersion: String): UpdateInfo? = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(RELEASES_URL)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "CloudIsle-Music-Android")
            .build()
        val body = client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("GitHub Releases HTTP ${response.code}")
            response.body?.string().orEmpty()
        }
        if (body.isBlank()) throw IOException("GitHub Releases 返回为空")
        val obj = json.parseToJsonElement(body).jsonObject
        val tag = obj["tag_name"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        if (tag.isBlank()) return@withContext null
        val latest = tag.removePrefix("v")
        if (!isNewer(latest, currentVersion)) return@withContext null
        val assets = (obj["assets"] as? JsonArray).orEmpty()
        val asset = assets.mapNotNull { it.jsonObject }.firstOrNull { asset ->
            val name = asset["name"]?.jsonPrimitive?.contentOrNull.orEmpty()
            name.endsWith(".apk", ignoreCase = true)
        }
        val downloadUrl = asset?.get("browser_download_url")?.jsonPrimitive?.contentOrNull
        UpdateInfo(
            version = latest,
            tag = tag,
            notes = obj["body"]?.jsonPrimitive?.contentOrNull.orEmpty().takeIf { it.isNotBlank() }
                ?: "修复问题与体验优化。",
            releaseUrl = obj["html_url"]?.jsonPrimitive?.contentOrNull.orEmpty()
                .ifBlank { "https://github.com/cigarettedaydream/cloudisle-music/releases" },
            downloadUrl = downloadUrl,
        )
    }

    fun isNewer(latest: String, current: String): Boolean {
        val a = versionParts(latest)
        val b = versionParts(current)
        val size = maxOf(a.size, b.size)
        for (i in 0 until size) {
            val left = a.getOrElse(i) { 0 }
            val right = b.getOrElse(i) { 0 }
            if (left != right) return left > right
        }
        return false
    }

    private fun versionParts(raw: String): List<Int> =
        raw.trim().removePrefix("v").substringBefore('-').split('.')
            .mapNotNull { it.toIntOrNull() }
}
