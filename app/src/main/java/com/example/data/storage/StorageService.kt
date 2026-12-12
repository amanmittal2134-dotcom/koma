package com.example.data.storage

import android.net.Uri
import com.example.domain.model.Chapter
import com.example.domain.model.ExtractedPage
import com.example.domain.model.ReadingProgress
import com.example.domain.model.Series
import com.example.domain.model.SeriesStatus
import com.example.domain.model.SeriesType
import kotlinx.coroutines.flow.Flow

interface StorageService {
    fun observeSeries(): Flow<List<Series>>
    fun observeSeriesById(seriesId: String): Flow<Series?>
    fun observeChapters(seriesId: String): Flow<List<Chapter>>
    fun observeAllChapters(): Flow<List<Chapter>>
    fun observeAllProgress(): Flow<List<ReadingProgress>>
    fun observeProgress(seriesId: String): Flow<ReadingProgress?>

    suspend fun ensureSeeded()

    suspend fun createSeries(
        title: String,
        type: SeriesType,
        status: SeriesStatus,
        synopsis: String,
        tags: List<String>,
        coverUri: Uri?,
        coverUrlInput: String? = null
    ): Result<Series>

    suspend fun updateSeriesCover(
        seriesId: String,
        coverUri: Uri? = null,
        coverUrlInput: String? = null
    ): Result<Series>

    suspend fun uploadChapter(
        seriesId: String,
        chapterNumber: Double,
        title: String,
        orderedPages: List<ExtractedPage>,
        setFirstPageAsCover: Boolean = false
    ): Result<Chapter>

    suspend fun saveReadingProgress(progress: ReadingProgress)

    suspend fun toggleOfflineCache(chapter: Chapter): Result<Boolean>

    suspend fun clearOfflineCache(): Result<Int>

    suspend fun getOfflineCacheStats(): Pair<Int, Long>

    suspend fun deleteChapter(chapterId: String)

    suspend fun deleteSeries(seriesId: String)

    suspend fun syncWithSupabase(): Result<String>
}
