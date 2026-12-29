package com.m7mdov.hifzi.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * يسأل GitHub عن آخر Release فقط عند الضغط على الزر.
 * لا يعمل في الخلفية ولا يؤثر على عمل التطبيق بدون إنترنت.
 */
object UpdateChecker {

    // ⚠️ غيّرهم لاسم حسابك ومستودع التطبيق
    const val OWNER = "M7MDOV"
    const val REPO = "hifzi"

    sealed interface Result {
        data class Available(val latest: String, val current: String, val url: String, val notes: String) : Result
        data class UpToDate(val current: String) : Result
        data class Failed(val reason: String) : Result
    }

    fun currentVersion(context: Context): String = runCatching {
        @Suppress("DEPRECATION")
        context.packageManager.getPackageInfo(context.packageName, 0).versionName
    }.getOrNull() ?: "0"

    suspend fun check(context: Context): Result = withContext(Dispatchers.IO) {
        val current = currentVersion(context)
        var conn: HttpURLConnection? = null
        try {
            conn = (URL("https://api.github.com/repos/$OWNER/$REPO/releases/latest").openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "Hifzi-Android")
            }
            when (val code = conn.responseCode) {
                200 -> {
                    val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                    val tag = json.optString("tag_name").ifBlank { json.optString("name") }
                    val apk = json.optJSONArray("assets")?.let { arr ->
                        (0 until arr.length()).map { arr.getJSONObject(it) }
                            .firstOrNull { it.optString("name").endsWith(".apk", ignoreCase = true) }
                            ?.optString("browser_download_url")
                    }
                    val url = apk?.takeIf { it.isNotBlank() } ?: json.optString("html_url")
                    if (isNewer(tag, current)) Result.Available(tag, current, url, json.optString("body"))
                    else Result.UpToDate(current)
                }
                404 -> Result.Failed("لا يوجد إصدار منشور حتى الآن")
                else -> Result.Failed("تعذّر الوصول إلى الخادم ($code)")
            }
        } catch (e: Exception) {
            Result.Failed("تأكد من اتصالك بالإنترنت وحاول مرة أخرى")
        } finally {
            conn?.disconnect()
        }
    }

    /** يقارن v1.4.2 مع 1.4.1 رقمًا رقمًا. */
    fun isNewer(remote: String, local: String): Boolean {
        val r = Regex("\\d+").findAll(remote).map { it.value.toIntOrNull() ?: 0 }.toList()
        val l = Regex("\\d+").findAll(local).map { it.value.toIntOrNull() ?: 0 }.toList()
        if (r.isEmpty()) return false
        for (i in 0 until maxOf(r.size, l.size)) {
            val a = r.getOrElse(i) { 0 }
            val b = l.getOrElse(i) { 0 }
            if (a != b) return a > b
        }
        return false
    }

    fun open(context: Context, url: String) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}
