package com.example.util

import android.content.Context
import com.example.domain.model.ExtractedPage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.util.UUID
import java.util.concurrent.TimeUnit

object CloudImporter {
    private val http = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    fun normalizeCloudUrl(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return trimmed

        // Google Drive share link -> direct download URL
        val driveFileRegex = Regex("https?://drive\\.google\\.com/file/d/([^/]+)")
        driveFileRegex.find(trimmed)?.let { match ->
            val fileId = match.groupValues[1]
            return "https://drive.google.com/uc?export=download&id=$fileId"
        }
        val driveOpenRegex = Regex("https?://drive\\.google\\.com/open\\?id=([^&]+)")
        driveOpenRegex.find(trimmed)?.let { match ->
            val fileId = match.groupValues[1]
            return "https://drive.google.com/uc?export=download&id=$fileId"
        }

        // Dropbox share link -> direct download
        if (trimmed.contains("dropbox.com")) {
            return when {
                trimmed.contains("dl=0") -> trimmed.replace("dl=0", "dl=1")
                trimmed.contains("?") && !trimmed.contains("dl=1") -> "$trimmed&dl=1"
                !trimmed.contains("?") -> "$trimmed?dl=1"
                else -> trimmed
            }
        }

        // GitHub blob link -> raw content
        if (trimmed.contains("github.com") && trimmed.contains("/blob/")) {
            return trimmed
                .replace("https://github.com/", "https://raw.githubusercontent.com/")
                .replace("/blob/", "/")
        }

        return trimmed
    }

    suspend fun fetchPagesFromCloudInput(
        context: Context,
        rawInput: String
    ): Result<List<ExtractedPage>> = withContext(Dispatchers.IO) {
        runCatching {
            val lines = rawInput
                .split('\n', ',')
                .map { normalizeCloudUrl(it) }
                .filter { it.startsWith("http://") || it.startsWith("https://") }
                .distinct()

            require(lines.isNotEmpty()) {
                "Enter at least one valid https:// URL (CBZ/ZIP link, JSON list, or image URLs)"
            }

            // Multiple image URLs pasted directly
            if (lines.size > 1) {
                return@runCatching lines.sortedWith(NaturalSort.comparator).mapIndexed { index, url ->
                    ExtractedPage(
                        id = UUID.randomUUID().toString(),
                        fileName = url.substringAfterLast('/').substringBefore('?').ifBlank { "page_${index + 1}.jpg" },
                        localPath = url,
                        orderIndex = index
                    )
                }
            }

            // Single URL: detect archive (.cbz/.zip), JSON manifest, or single image
            val url = lines.first()
            val lowerPath = url.substringBefore('?').lowercase()
            if (lowerPath.endsWith(".jpg") || lowerPath.endsWith(".jpeg") ||
                lowerPath.endsWith(".png") || lowerPath.endsWith(".webp")
            ) {
                return@runCatching listOf(
                    ExtractedPage(
                        id = UUID.randomUUID().toString(),
                        fileName = url.substringAfterLast('/').substringBefore('?'),
                        localPath = url,
                        orderIndex = 0
                    )
                )
            }

            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "KomaVault-Android/1.0")
                .get()
                .build()

            http.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IllegalStateException("Cloud server returned HTTP ${response.code}")
                }
                val contentType = response.header("Content-Type")?.lowercase().orEmpty()
                val bytes = response.body?.bytes() ?: throw IllegalStateException("Empty response from cloud URL")

                val isZipMagic = bytes.size >= 4 &&
                    bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte()
                val isPdfMagic = bytes.size >= 4 &&
                    bytes[0] == 0x25.toByte() &&
                    bytes[1] == 0x50.toByte() &&
                    bytes[2] == 0x44.toByte() &&
                    bytes[3] == 0x46.toByte()

                when {
                    isPdfMagic || lowerPath.endsWith(".pdf") || contentType.contains("pdf") -> {
                        val tmpPdf = java.io.File(context.cacheDir, "cloud_pdf_${UUID.randomUUID()}.pdf")
                        try {
                            tmpPdf.writeBytes(bytes)
                            ArchiveExtractor.extractPdfFile(context, tmpPdf)
                        } finally {
                            tmpPdf.delete()
                        }
                    }
                    isZipMagic || lowerPath.endsWith(".cbz") || lowerPath.endsWith(".zip") ||
                        contentType.contains("zip") || contentType.contains("comicbook") -> {
                        ArchiveExtractor.extractFromStream(context, ByteArrayInputStream(bytes))
                    }
                    contentType.contains("json") || lowerPath.endsWith(".json") -> {
                        val text = bytes.toString(Charsets.UTF_8).trim()
                        val urls = parseJsonPageList(text)
                        require(urls.isNotEmpty()) { "JSON manifest contained no image URLs" }
                        urls.map { normalizeCloudUrl(it) }
                            .sortedWith(NaturalSort.comparator)
                            .mapIndexed { idx, pageUrl ->
                                ExtractedPage(
                                    id = UUID.randomUUID().toString(),
                                    fileName = pageUrl.substringAfterLast('/').substringBefore('?')
                                        .ifBlank { "page_${idx + 1}.jpg" },
                                    localPath = pageUrl,
                                    orderIndex = idx
                                )
                            }
                    }
                    contentType.startsWith("image/") -> {
                        listOf(
                            ExtractedPage(
                                id = UUID.randomUUID().toString(),
                                fileName = url.substringAfterLast('/').substringBefore('?')
                                    .ifBlank { "page_01.jpg" },
                                localPath = url,
                                orderIndex = 0
                            )
                        )
                    }
                    else -> {
                        throw IllegalStateException(
                            "URL did not return a .cbz/.zip archive, JSON page list, or image (Content-Type: $contentType)"
                        )
                    }
                }
            }
        }
    }

    private fun parseJsonPageList(jsonText: String): List<String> {
        return if (jsonText.startsWith("[")) {
            val arr = JSONArray(jsonText)
            List(arr.length()) { idx -> arr.optString(idx) }.filter { it.startsWith("http") }
        } else {
            val obj = JSONObject(jsonText)
            val arr = obj.optJSONArray("pages")
                ?: obj.optJSONArray("pageUrls")
                ?: obj.optJSONArray("page_urls")
                ?: obj.optJSONArray("images")
                ?: JSONArray()
            List(arr.length()) { idx -> arr.optString(idx) }.filter { it.startsWith("http") }
        }
    }
}
