package com.zapks.saltuk.update

import android.content.Context
import com.zapks.saltuk.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class ReleaseInfo(val version: String, val notes: String, val apkUrl: String, val size: Long)

/** يفحص آخر إصدار منشور على GitHub وينزّل ملف APK، عبر HTTPS فقط ودون أي مكتبة خارجية. */
object Updater {
    const val LATEST_URL = "https://api.github.com/repos/zapks-cloud/saltuk/releases/latest"

    /**
     * يستخرج رقم الإصدار من أول مجموعة أرقام في الوسم، فيقرأ v1.7.0 و saltuk-v1.7.0
     * و saltuk-v1.7.0-beta كلها 1.7.0، ويتجاهل لاحقة ما قبل الإصدار بدل عدّها صفراً.
     */
    fun parseVersion(tag: String): List<Int> {
        val m = Regex("""(\d+)\.(\d+)(?:\.(\d+))?""").find(tag.trim()) ?: return listOf(0)
        return listOfNotNull(
            m.groupValues[1].toIntOrNull(),
            m.groupValues[2].toIntOrNull(),
            m.groupValues[3].toIntOrNull()
        ).ifEmpty { listOf(0) }
    }

    /** يقارن أرقام الإصدار مثل 1.2.0 مع 1.10.0 رقماً رقماً. */
    fun isNewer(remote: String, local: String = BuildConfig.VERSION_NAME): Boolean {
        val a = parseVersion(remote); val b = parseVersion(local)
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }; val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }

    suspend fun fetchLatest(): ReleaseInfo? = withContext(Dispatchers.IO) {
        val c = (URL(LATEST_URL).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15000; readTimeout = 15000
            setRequestProperty("Accept", "application/vnd.github+json")
        }
        try {
            if (c.responseCode != 200) throw IllegalStateException("HTTP ${c.responseCode}")
            val j = JSONObject(c.inputStream.bufferedReader().readText())
            val assets = j.getJSONArray("assets")
            for (i in 0 until assets.length()) {
                val a = assets.getJSONObject(i)
                if (a.getString("name").endsWith(".apk")) {
                    return@withContext ReleaseInfo(j.getString("tag_name"), j.optString("body"), a.getString("browser_download_url"), a.optLong("size"))
                }
            }
            null
        } finally { c.disconnect() }
    }

    suspend fun download(ctx: Context, info: ReleaseInfo, onProgress: (Float) -> Unit): File = withContext(Dispatchers.IO) {
        val dir = File(ctx.cacheDir, "updates").apply { mkdirs() }
        val out = File(dir, "saltuk-update.apk")
        val c = URL(info.apkUrl).openConnection() as HttpURLConnection
        c.connectTimeout = 15000; c.readTimeout = 30000
        try {
            val total = c.contentLengthLong.takeIf { it > 0 } ?: info.size
            c.inputStream.use { input ->
                out.outputStream().use { o ->
                    val buf = ByteArray(32 * 1024); var done = 0L
                    while (true) {
                        val n = input.read(buf); if (n < 0) break
                        o.write(buf, 0, n); done += n
                        if (total > 0) onProgress(done.toFloat() / total)
                    }
                }
            }
        } finally { c.disconnect() }
        out
    }
}
