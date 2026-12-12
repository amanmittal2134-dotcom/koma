package com.example.data.storage

import com.example.domain.model.Chapter
import com.example.domain.model.ReadingProgress
import com.example.domain.model.Series
import com.example.domain.model.SeriesStatus
import com.example.domain.model.SeriesType
import com.example.domain.model.SupabaseConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class SupabaseClient {
    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun testConnection(url: String, anonKey: String): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val base = url.trim().trimEnd('/')
                require(base.startsWith("https://") || base.startsWith("http://")) {
                    "URL must start with https://"
                }
                require(anonKey.isNotBlank()) { "Anon Key cannot be blank" }

                val request = Request.Builder()
                    .url("$base/rest/v1/")
                    .header("apikey", anonKey.trim())
                    .header("Authorization", "Bearer ${anonKey.trim()}")
                    .get()
                    .build()

                http.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException("Supabase responded with HTTP ${response.code}")
                    }
                    "Connected to Supabase REST (${response.code})"
                }
            }
        }

    suspend fun signInWithPassword(
        url: String,
        anonKey: String,
        email: String,
        password: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val base = url.trim().trimEnd('/')
            val payload = JSONObject().apply {
                put("email", email.trim())
                put("password", password)
            }.toString()

            val request = Request.Builder()
                .url("$base/auth/v1/token?grant_type=password")
                .header("apikey", anonKey.trim())
                .header("Content-Type", "application/json")
                .post(payload.toRequestBody(jsonMediaType))
                .build()

            http.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val msg = runCatching { JSONObject(body).optString("error_description") }
                        .getOrNull().orEmpty().ifBlank { "Auth failed (${response.code})" }
                    throw IllegalStateException(msg)
                }
                val token = JSONObject(body).optString("access_token")
                if (token.isBlank()) throw IllegalStateException("No access_token returned")
                token
            }
        }
    }

    suspend fun uploadFileToBucket(
        config: SupabaseConfig,
        remotePath: String,
        bytes: ByteArray,
        mimeType: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val base = config.url.trim().trimEnd('/')
            val bearer = config.accessToken.ifBlank { config.anonKey }
            val cleanPath = remotePath.trimStart('/')
            val uploadUrl = "$base/storage/v1/object/${config.bucketName}/$cleanPath"

            val request = Request.Builder()
                .url(uploadUrl)
                .header("apikey", config.anonKey)
                .header("Authorization", "Bearer $bearer")
                .header("x-upsert", "true")
                .post(bytes.toRequestBody(mimeType.toMediaType()))
                .build()

            http.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val err = response.body?.string().orEmpty()
                    throw IllegalStateException("Bucket upload failed (${response.code}): $err")
                }
            }
            "$base/storage/v1/object/public/${config.bucketName}/$cleanPath"
        }
    }

    suspend fun upsertSeries(config: SupabaseConfig, series: Series): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val base = config.url.trim().trimEnd('/')
                val bearer = config.accessToken.ifBlank { config.anonKey }
                val payload = JSONObject().apply {
                    put("id", series.id)
                    put("title", series.title)
                    put("cover_url", series.coverUrl)
                    put("type", series.type.name.lowercase())
                    put("status", series.status.name.lowercase())
                    put("synopsis", series.synopsis)
                    put("tags", JSONArray(series.tags))
                    put("last_read_chapter_id", series.lastReadChapterId ?: JSONObject.NULL)
                    put("updated_at", series.updatedAt)
                }.toString()

                val request = Request.Builder()
                    .url("$base/rest/v1/series")
                    .header("apikey", config.anonKey)
                    .header("Authorization", "Bearer $bearer")
                    .header("Prefer", "resolution=merge-duplicates")
                    .post(payload.toRequestBody(jsonMediaType))
                    .build()

                http.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException("Series upsert failed (${response.code})")
                    }
                }
            }
        }

    suspend fun upsertChapter(config: SupabaseConfig, chapter: Chapter): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val base = config.url.trim().trimEnd('/')
                val bearer = config.accessToken.ifBlank { config.anonKey }
                val payload = JSONObject().apply {
                    put("id", chapter.id)
                    put("series_id", chapter.seriesId)
                    put("chapter_number", chapter.chapterNumber)
                    put("title", chapter.title)
                    put("page_urls", JSONArray(chapter.pageUrls))
                    put("created_at", chapter.createdAt)
                }.toString()

                val request = Request.Builder()
                    .url("$base/rest/v1/chapters")
                    .header("apikey", config.anonKey)
                    .header("Authorization", "Bearer $bearer")
                    .header("Prefer", "resolution=merge-duplicates")
                    .post(payload.toRequestBody(jsonMediaType))
                    .build()

                http.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException("Chapter upsert failed (${response.code})")
                    }
                }
            }
        }

    suspend fun upsertProgress(config: SupabaseConfig, progress: ReadingProgress): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val base = config.url.trim().trimEnd('/')
                val bearer = config.accessToken.ifBlank { config.anonKey }
                val payload = JSONObject().apply {
                    put("series_id", progress.seriesId)
                    put("chapter_id", progress.chapterId)
                    put("current_page", progress.currentPage)
                    put("scroll_percentage", progress.scrollPercentage.toDouble())
                    put("is_completed", progress.isCompleted)
                    put("updated_at", progress.updatedAt)
                }.toString()

                val request = Request.Builder()
                    .url("$base/rest/v1/reading_progress")
                    .header("apikey", config.anonKey)
                    .header("Authorization", "Bearer $bearer")
                    .header("Prefer", "resolution=merge-duplicates")
                    .post(payload.toRequestBody(jsonMediaType))
                    .build()

                http.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException("Progress upsert failed (${response.code})")
                    }
                }
            }
        }

    suspend fun fetchRemoteSeries(config: SupabaseConfig): Result<List<Series>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val base = config.url.trim().trimEnd('/')
                val bearer = config.accessToken.ifBlank { config.anonKey }
                val request = Request.Builder()
                    .url("$base/rest/v1/series?select=*")
                    .header("apikey", config.anonKey)
                    .header("Authorization", "Bearer $bearer")
                    .get()
                    .build()

                http.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException("Fetch series failed (${response.code})")
                    }
                    val arr = JSONArray(response.body?.string().orEmpty())
                    List(arr.length()) { idx ->
                        val obj = arr.getJSONObject(idx)
                        val tagsArr = obj.optJSONArray("tags") ?: JSONArray()
                        Series(
                            id = obj.getString("id"),
                            title = obj.getString("title"),
                            coverUrl = obj.optString("cover_url", ""),
                            type = runCatching {
                                SeriesType.valueOf(obj.optString("type", "manga").uppercase())
                            }.getOrDefault(SeriesType.MANGA),
                            status = runCatching {
                                SeriesStatus.valueOf(obj.optString("status", "reading").uppercase())
                            }.getOrDefault(SeriesStatus.READING),
                            synopsis = obj.optString("synopsis", ""),
                            tags = List(tagsArr.length()) { t -> tagsArr.getString(t) },
                            lastReadChapterId = obj.optString("last_read_chapter_id")
                                .takeIf { it.isNotBlank() && it != "null" },
                            updatedAt = obj.optLong("updated_at", System.currentTimeMillis())
                        )
                    }
                }
            }
        }

    suspend fun fetchRemoteChapters(config: SupabaseConfig): Result<List<Chapter>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val base = config.url.trim().trimEnd('/')
                val bearer = config.accessToken.ifBlank { config.anonKey }
                val request = Request.Builder()
                    .url("$base/rest/v1/chapters?select=*")
                    .header("apikey", config.anonKey)
                    .header("Authorization", "Bearer $bearer")
                    .get()
                    .build()

                http.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException("Fetch chapters failed (${response.code})")
                    }
                    val arr = JSONArray(response.body?.string().orEmpty())
                    List(arr.length()) { idx ->
                        val obj = arr.getJSONObject(idx)
                        val pagesArr = obj.optJSONArray("page_urls") ?: JSONArray()
                        Chapter(
                            id = obj.getString("id"),
                            seriesId = obj.getString("series_id"),
                            chapterNumber = obj.optDouble("chapter_number", 1.0),
                            title = obj.optString("title", ""),
                            pageUrls = List(pagesArr.length()) { p -> pagesArr.getString(p) },
                            createdAt = obj.optLong("created_at", System.currentTimeMillis()),
                            isOfflineCached = false
                        )
                    }
                }
            }
        }

    suspend fun downloadBytes(url: String): Result<ByteArray> = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder().url(url).get().build()
            http.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IllegalStateException("Download failed (${response.code})")
                }
                response.body?.bytes() ?: throw IllegalStateException("Empty body")
            }
        }
    }
}
