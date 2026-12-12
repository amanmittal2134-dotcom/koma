package com.example.data.storage

import android.content.Context
import android.net.Uri
import com.example.data.local.ChapterEntity
import com.example.data.local.KomaDao
import com.example.data.local.PreferencesManager
import com.example.data.local.ReadingProgressEntity
import com.example.data.local.SeriesEntity
import com.example.domain.model.Chapter
import com.example.domain.model.ExtractedPage
import com.example.domain.model.ReadingProgress
import com.example.domain.model.Series
import com.example.domain.model.SeriesStatus
import com.example.domain.model.SeriesType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

class KomaStorageRepository(
    private val context: Context,
    private val dao: KomaDao,
    private val preferences: PreferencesManager,
    private val supabase: SupabaseClient = SupabaseClient()
) : StorageService {

    override fun observeSeries(): Flow<List<Series>> =
        dao.observeAllSeries().map { list -> list.map { it.toDomain() } }

    override fun observeSeriesById(seriesId: String): Flow<Series?> =
        dao.observeSeriesById(seriesId).map { it?.toDomain() }

    override fun observeChapters(seriesId: String): Flow<List<Chapter>> =
        dao.observeChaptersForSeries(seriesId).map { list -> list.map { it.toDomain() } }

    override fun observeAllChapters(): Flow<List<Chapter>> =
        dao.observeAllChapters().map { list -> list.map { it.toDomain() } }

    override fun observeAllProgress(): Flow<List<ReadingProgress>> =
        dao.observeAllProgress().map { list -> list.map { it.toDomain() } }

    override fun observeProgress(seriesId: String): Flow<ReadingProgress?> =
        dao.observeProgressForSeries(seriesId).map { it?.toDomain() }

    override suspend fun ensureSeeded() {
        withContext(Dispatchers.IO) {
            val demoIds = listOf(
                "series-neon-kensei",
                "series-abyss-ascendant",
                "series-crimson-lotus",
                "series-starlight-echo"
            )
            demoIds.forEach { demoId ->
                if (dao.getSeriesById(demoId) != null) {
                    dao.deleteChaptersForSeries(demoId)
                    dao.deleteProgressForSeries(demoId)
                    dao.deleteSeries(demoId)
                }
            }
            listOf("ch-nk-1", "ch-nk-2", "ch-aa-1", "ch-aa-2", "ch-cl-1", "ch-se-1").forEach { chId ->
                File(context.filesDir, "chapters/$chId").deleteRecursively()
            }
        }
    }

    override suspend fun createSeries(
        title: String,
        type: SeriesType,
        status: SeriesStatus,
        synopsis: String,
        tags: List<String>,
        coverUri: Uri?,
        coverUrlInput: String?
    ): Result<Series> = withContext(Dispatchers.IO) {
        runCatching {
            val seriesId = "series-${UUID.randomUUID().toString().take(8)}"
            val coversDir = File(context.filesDir, "covers").apply { mkdirs() }
            var finalCoverUrl = ""

            val normalizedRemoteCover = coverUrlInput?.trim()
                ?.takeIf { it.startsWith("http://") || it.startsWith("https://") }
                ?.let { com.example.util.CloudImporter.normalizeCloudUrl(it) }

            if (coverUri != null) {
                val localCoverFile = File(coversDir, "$seriesId.jpg")
                context.contentResolver.openInputStream(coverUri)?.use { input ->
                    FileOutputStream(localCoverFile).use { output -> input.copyTo(output) }
                }
                if (localCoverFile.exists() && localCoverFile.length() > 0L) {
                    finalCoverUrl = localCoverFile.absolutePath

                    val cfg = preferences.supabaseConfig.first()
                    if (cfg.isConfigured) {
                        val uploaded = supabase.uploadFileToBucket(
                            config = cfg,
                            remotePath = "covers/$seriesId.jpg",
                            bytes = localCoverFile.readBytes(),
                            mimeType = "image/jpeg"
                        )
                        uploaded.onSuccess { publicUrl -> finalCoverUrl = publicUrl }
                    }
                }
            } else if (normalizedRemoteCover != null) {
                finalCoverUrl = normalizedRemoteCover
            }

            val newSeries = Series(
                id = seriesId,
                title = title.trim(),
                coverUrl = finalCoverUrl,
                type = type,
                status = status,
                synopsis = synopsis.trim(),
                tags = tags.map { it.trim() }.filter { it.isNotBlank() }.distinct(),
                lastReadChapterId = null,
                updatedAt = System.currentTimeMillis()
            )
            dao.upsertSeries(SeriesEntity.fromDomain(newSeries))

            val cfg = preferences.supabaseConfig.first()
            if (cfg.isConfigured) {
                supabase.upsertSeries(cfg, newSeries)
            }
            newSeries
        }
    }

    override suspend fun updateSeriesCover(
        seriesId: String,
        coverUri: Uri?,
        coverUrlInput: String?
    ): Result<Series> = withContext(Dispatchers.IO) {
        runCatching {
            val existing = dao.getSeriesById(seriesId)
                ?: throw IllegalStateException("Series not found")
            val coversDir = File(context.filesDir, "covers").apply { mkdirs() }
            val normalizedRemote = coverUrlInput?.trim()
                ?.takeIf { it.startsWith("http://") || it.startsWith("https://") }
                ?.let { com.example.util.CloudImporter.normalizeCloudUrl(it) }

            var newCoverUrl = existing.coverUrl
            if (coverUri != null) {
                val localCoverFile = File(coversDir, "${seriesId}_${System.currentTimeMillis()}.jpg")
                context.contentResolver.openInputStream(coverUri)?.use { input ->
                    FileOutputStream(localCoverFile).use { output -> input.copyTo(output) }
                }
                if (localCoverFile.exists() && localCoverFile.length() > 0L) {
                    newCoverUrl = localCoverFile.absolutePath
                    val cfg = preferences.supabaseConfig.first()
                    if (cfg.isConfigured) {
                        supabase.uploadFileToBucket(
                            config = cfg,
                            remotePath = "covers/${localCoverFile.name}",
                            bytes = localCoverFile.readBytes(),
                            mimeType = "image/jpeg"
                        ).onSuccess { publicUrl -> newCoverUrl = publicUrl }
                    }
                }
            } else if (normalizedRemote != null) {
                newCoverUrl = normalizedRemote
            }

            val updated = existing.copy(
                coverUrl = newCoverUrl,
                updatedAt = System.currentTimeMillis()
            )
            dao.upsertSeries(updated)
            val domain = updated.toDomain()
            val cfg = preferences.supabaseConfig.first()
            if (cfg.isConfigured) {
                supabase.upsertSeries(cfg, domain)
            }
            domain
        }
    }

    override suspend fun uploadChapter(
        seriesId: String,
        chapterNumber: Double,
        title: String,
        orderedPages: List<ExtractedPage>,
        setFirstPageAsCover: Boolean
    ): Result<Chapter> = withContext(Dispatchers.IO) {
        runCatching {
            require(orderedPages.isNotEmpty()) { "Select at least one page image" }
            val chapterId = "ch-${UUID.randomUUID().toString().take(8)}"
            val chapterDir = File(context.filesDir, "chapters/$chapterId").apply { mkdirs() }
            val cfg = preferences.supabaseConfig.first()

            var hasRemoteOnlyPages = false
            val storedUrls = orderedPages.mapIndexed { idx, page ->
                if (page.localPath.startsWith("http://") || page.localPath.startsWith("https://")) {
                    hasRemoteOnlyPages = true
                    page.localPath
                } else {
                    val srcFile = File(page.localPath)
                    val ext = srcFile.extension.lowercase().ifBlank { "jpg" }
                    val destFile = File(chapterDir, "page_${String.format("%03d", idx + 1)}.$ext")
                    srcFile.copyTo(destFile, overwrite = true)

                    if (cfg.isConfigured) {
                        val mime = when (ext) {
                            "png" -> "image/png"
                            "webp" -> "image/webp"
                            else -> "image/jpeg"
                        }
                        val remoteResult = supabase.uploadFileToBucket(
                            config = cfg,
                            remotePath = "chapters/$seriesId/$chapterId/${destFile.name}",
                            bytes = destFile.readBytes(),
                            mimeType = mime
                        )
                        remoteResult.getOrDefault(destFile.absolutePath)
                    } else {
                        destFile.absolutePath
                    }
                }
            }

            val chapter = Chapter(
                id = chapterId,
                seriesId = seriesId,
                chapterNumber = chapterNumber,
                title = title.trim().ifBlank { "Chapter ${if (chapterNumber % 1.0 == 0.0) chapterNumber.toInt() else chapterNumber}" },
                pageUrls = storedUrls,
                createdAt = System.currentTimeMillis(),
                isOfflineCached = !hasRemoteOnlyPages
            )
            dao.upsertChapter(ChapterEntity.fromDomain(chapter))

            dao.getSeriesById(seriesId)?.let { existing ->
                val updatedSeries = existing.copy(
                    coverUrl = if (setFirstPageAsCover && storedUrls.isNotEmpty()) storedUrls.first() else existing.coverUrl,
                    updatedAt = System.currentTimeMillis()
                )
                dao.upsertSeries(updatedSeries)
                if (cfg.isConfigured) {
                    supabase.upsertSeries(cfg, updatedSeries.toDomain())
                }
            }

            if (cfg.isConfigured) {
                supabase.upsertChapter(cfg, chapter)
            }
            chapter
        }
    }

    override suspend fun saveReadingProgress(progress: ReadingProgress) {
        withContext(Dispatchers.IO) {
            dao.upsertProgress(ReadingProgressEntity.fromDomain(progress))
            dao.getSeriesById(progress.seriesId)?.let { seriesEntity ->
                dao.upsertSeries(
                    seriesEntity.copy(
                        lastReadChapterId = progress.chapterId,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
            val cfg = preferences.supabaseConfig.first()
            if (cfg.isConfigured) {
                supabase.upsertProgress(cfg, progress)
            }
        }
    }

    override suspend fun toggleOfflineCache(chapter: Chapter): Result<Boolean> =
        withContext(Dispatchers.IO) {
            runCatching {
                val cacheDir = File(context.filesDir, "offline_cache/${chapter.id}")
                if (chapter.isOfflineCached) {
                    if (cacheDir.exists()) cacheDir.deleteRecursively()
                    dao.upsertChapter(ChapterEntity.fromDomain(chapter.copy(isOfflineCached = false)))
                    false
                } else {
                    cacheDir.mkdirs()
                    val cachedPaths = chapter.pageUrls.mapIndexed { index, url ->
                        if (url.startsWith("http://") || url.startsWith("https://")) {
                            val bytes = supabase.downloadBytes(url).getOrThrow()
                            val ext = url.substringAfterLast('.', "jpg").substringBefore('?').take(4)
                            val file = File(cacheDir, "page_${String.format("%03d", index + 1)}.$ext")
                            file.writeBytes(bytes)
                            file.absolutePath
                        } else {
                            val src = File(url)
                            if (src.exists()) {
                                val dest = File(cacheDir, src.name)
                                if (src.absolutePath != dest.absolutePath) {
                                    src.copyTo(dest, overwrite = true)
                                }
                                dest.absolutePath
                            } else url
                        }
                    }
                    dao.upsertChapter(
                        ChapterEntity.fromDomain(
                            chapter.copy(pageUrls = cachedPaths, isOfflineCached = true)
                        )
                    )
                    true
                }
            }
        }

    override suspend fun clearOfflineCache(): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val cacheRoot = File(context.filesDir, "offline_cache")
            if (cacheRoot.exists()) cacheRoot.deleteRecursively()
            val allChapters = dao.observeAllChapters().first()
            var count = 0
            allChapters.forEach { entity ->
                if (entity.isOfflineCached) {
                    dao.upsertChapter(entity.copy(isOfflineCached = false))
                    count++
                }
            }
            count
        }
    }

    override suspend fun getOfflineCacheStats(): Pair<Int, Long> = withContext(Dispatchers.IO) {
        val allChapters = dao.observeAllChapters().first()
        val cachedChapters = allChapters.filter { it.isOfflineCached }
        var totalBytes = 0L
        cachedChapters.forEach { ch ->
            ch.pageUrls.forEach { path ->
                val f = File(path)
                if (f.exists()) totalBytes += f.length()
            }
        }
        cachedChapters.size to totalBytes
    }

    override suspend fun deleteChapter(chapterId: String) {
        withContext(Dispatchers.IO) {
            File(context.filesDir, "chapters/$chapterId").deleteRecursively()
            File(context.filesDir, "offline_cache/$chapterId").deleteRecursively()
            dao.deleteChapter(chapterId)
        }
    }

    override suspend fun deleteSeries(seriesId: String) {
        withContext(Dispatchers.IO) {
            dao.deleteChaptersForSeries(seriesId)
            dao.deleteProgressForSeries(seriesId)
            dao.deleteSeries(seriesId)
        }
    }

    override suspend fun syncWithSupabase(): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val cfg = preferences.supabaseConfig.first()
            require(cfg.isConfigured) { "Configure and enable Supabase URL & Anon Key in Settings first." }

            // Push local series & chapters first
            val localSeries = dao.observeAllSeries().first().map { it.toDomain() }
            localSeries.forEach { s -> supabase.upsertSeries(cfg, s).getOrThrow() }

            val localChapters = dao.observeAllChapters().first().map { it.toDomain() }
            localChapters.forEach { c -> supabase.upsertChapter(cfg, c).getOrThrow() }

            val localProgress = dao.observeAllProgress().first().map { it.toDomain() }
            localProgress.forEach { p -> supabase.upsertProgress(cfg, p).getOrThrow() }

            // Pull remote updates
            val remoteSeries = supabase.fetchRemoteSeries(cfg).getOrThrow()
            if (remoteSeries.isNotEmpty()) {
                dao.upsertAllSeries(remoteSeries.map { SeriesEntity.fromDomain(it) })
            }
            val remoteChapters = supabase.fetchRemoteChapters(cfg).getOrThrow()
            if (remoteChapters.isNotEmpty()) {
                dao.upsertAllChapters(remoteChapters.map { ChapterEntity.fromDomain(it) })
            }

            "Synced ${localSeries.size} series & ${localChapters.size} chapters with Supabase"
        }
    }
}
