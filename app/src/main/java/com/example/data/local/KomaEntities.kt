package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import com.example.domain.model.Chapter
import com.example.domain.model.ReadingProgress
import com.example.domain.model.Series
import com.example.domain.model.SeriesStatus
import com.example.domain.model.SeriesType
import org.json.JSONArray

class KomaTypeConverters {
    @TypeConverter
    fun fromStringList(value: List<String>): String {
        val array = JSONArray()
        value.forEach { array.put(it) }
        return array.toString()
    }

    @TypeConverter
    fun toStringList(value: String): List<String> {
        if (value.isBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(value)
            List(array.length()) { index -> array.getString(index) }
        }.getOrDefault(emptyList())
    }
}

@Entity(tableName = "series")
data class SeriesEntity(
    @PrimaryKey val id: String,
    val title: String,
    val coverUrl: String,
    val type: String,
    val status: String,
    val synopsis: String,
    val tags: List<String>,
    val lastReadChapterId: String?,
    val updatedAt: Long
) {
    fun toDomain(): Series = Series(
        id = id,
        title = title,
        coverUrl = coverUrl,
        type = runCatching { SeriesType.valueOf(type) }.getOrDefault(SeriesType.MANGA),
        status = runCatching { SeriesStatus.valueOf(status) }.getOrDefault(SeriesStatus.READING),
        synopsis = synopsis,
        tags = tags,
        lastReadChapterId = lastReadChapterId,
        updatedAt = updatedAt
    )

    companion object {
        fun fromDomain(s: Series): SeriesEntity = SeriesEntity(
            id = s.id,
            title = s.title,
            coverUrl = s.coverUrl,
            type = s.type.name,
            status = s.status.name,
            synopsis = s.synopsis,
            tags = s.tags,
            lastReadChapterId = s.lastReadChapterId,
            updatedAt = s.updatedAt
        )
    }
}

@Entity(tableName = "chapters")
data class ChapterEntity(
    @PrimaryKey val id: String,
    val seriesId: String,
    val chapterNumber: Double,
    val title: String,
    val pageUrls: List<String>,
    val createdAt: Long,
    val isOfflineCached: Boolean
) {
    fun toDomain(): Chapter = Chapter(
        id = id,
        seriesId = seriesId,
        chapterNumber = chapterNumber,
        title = title,
        pageUrls = pageUrls,
        createdAt = createdAt,
        isOfflineCached = isOfflineCached
    )

    companion object {
        fun fromDomain(c: Chapter): ChapterEntity = ChapterEntity(
            id = c.id,
            seriesId = c.seriesId,
            chapterNumber = c.chapterNumber,
            title = c.title,
            pageUrls = c.pageUrls,
            createdAt = c.createdAt,
            isOfflineCached = c.isOfflineCached
        )
    }
}

@Entity(tableName = "reading_progress")
data class ReadingProgressEntity(
    @PrimaryKey val seriesId: String,
    val chapterId: String,
    val currentPage: Int,
    val scrollPercentage: Float,
    val isCompleted: Boolean,
    val updatedAt: Long
) {
    fun toDomain(): ReadingProgress = ReadingProgress(
        seriesId = seriesId,
        chapterId = chapterId,
        currentPage = currentPage,
        scrollPercentage = scrollPercentage,
        isCompleted = isCompleted,
        updatedAt = updatedAt
    )

    companion object {
        fun fromDomain(p: ReadingProgress): ReadingProgressEntity = ReadingProgressEntity(
            seriesId = p.seriesId,
            chapterId = p.chapterId,
            currentPage = p.currentPage,
            scrollPercentage = p.scrollPercentage,
            isCompleted = p.isCompleted,
            updatedAt = p.updatedAt
        )
    }
}
