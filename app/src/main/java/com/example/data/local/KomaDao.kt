package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface KomaDao {
    @Query("SELECT * FROM series ORDER BY updatedAt DESC")
    fun observeAllSeries(): Flow<List<SeriesEntity>>

    @Query("SELECT * FROM series WHERE id = :seriesId LIMIT 1")
    fun observeSeriesById(seriesId: String): Flow<SeriesEntity?>

    @Query("SELECT * FROM series WHERE id = :seriesId LIMIT 1")
    suspend fun getSeriesById(seriesId: String): SeriesEntity?

    @Query("SELECT COUNT(*) FROM series")
    suspend fun getSeriesCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSeries(series: SeriesEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllSeries(series: List<SeriesEntity>)

    @Query("DELETE FROM series WHERE id = :seriesId")
    suspend fun deleteSeries(seriesId: String)

    @Query("SELECT * FROM chapters WHERE seriesId = :seriesId ORDER BY chapterNumber ASC")
    fun observeChaptersForSeries(seriesId: String): Flow<List<ChapterEntity>>

    @Query("SELECT * FROM chapters ORDER BY seriesId ASC, chapterNumber ASC")
    fun observeAllChapters(): Flow<List<ChapterEntity>>

    @Query("SELECT * FROM chapters WHERE id = :chapterId LIMIT 1")
    suspend fun getChapterById(chapterId: String): ChapterEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChapter(chapter: ChapterEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllChapters(chapters: List<ChapterEntity>)

    @Query("DELETE FROM chapters WHERE id = :chapterId")
    suspend fun deleteChapter(chapterId: String)

    @Query("DELETE FROM chapters WHERE seriesId = :seriesId")
    suspend fun deleteChaptersForSeries(seriesId: String)

    @Query("SELECT * FROM reading_progress ORDER BY updatedAt DESC")
    fun observeAllProgress(): Flow<List<ReadingProgressEntity>>

    @Query("SELECT * FROM reading_progress WHERE seriesId = :seriesId LIMIT 1")
    fun observeProgressForSeries(seriesId: String): Flow<ReadingProgressEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProgress(progress: ReadingProgressEntity)

    @Query("DELETE FROM reading_progress WHERE seriesId = :seriesId")
    suspend fun deleteProgressForSeries(seriesId: String)
}
