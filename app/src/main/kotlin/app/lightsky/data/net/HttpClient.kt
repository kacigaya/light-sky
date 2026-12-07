package app.lightsky.data.net

import android.net.http.HttpResponseCache
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

fun interface httpClient {
    suspend fun Get(url: String): String
}

fun interface binaryClient {
    suspend fun GetBytes(url: String): ByteArray
}

class httpException(val code: Int) : IOException("HTTP $code")

class urlConnectionClient(private val userAgent: String) : httpClient, binaryClient {
    override suspend fun Get(url: String): String = String(GetBytes(url), Charsets.UTF_8)

    override suspend fun GetBytes(url: String): ByteArray = withContext(Dispatchers.IO) {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 10_000
            connection.readTimeout = 15_000
            connection.setRequestProperty("User-Agent", userAgent)
            val code = connection.responseCode
            if (code !in 200..299) throw httpException(code)
            connection.inputStream.use { it.readBytes() }
        } finally {
            connection.disconnect()
        }
    }
}

fun InstallHttpCache(cacheDir: File) {
    if (HttpResponseCache.getInstalled() == null) {
        runCatching { HttpResponseCache.install(File(cacheDir, "http"), 20L * 1024 * 1024) }
    }
}
