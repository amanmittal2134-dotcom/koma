package com.example.domain.model

enum class SeriesType(val label: String) {
    MANGA("Manga"),
    MANHWA("Manhwa");

    fun defaultReadingMode(): ReadingMode = when (this) {
        MANGA -> ReadingMode.MANGA_RTL
        MANHWA -> ReadingMode.WEBTOON_VERTICAL
    }
}

enum class SeriesStatus(val label: String) {
    READING("Reading"),
    COMPLETED("Completed"),
    PLAN_TO_READ("Plan to Read")
}

enum class ReadingMode(val label: String, val subtitle: String) {
    WEBTOON_VERTICAL("Webtoon Scroll", "Zero-gap continuous vertical strip"),
    MANGA_RTL("Manga (RTL)", "Right-to-left paginated pages"),
    MANGA_LTR("Manga (LTR)", "Left-to-right paginated pages")
}

enum class ScaleMode(val label: String) {
    FIT_WIDTH("Fit Width"),
    FIT_HEIGHT("Fit Height")
}

data class Series(
    val id: String,
    val title: String,
    val coverUrl: String,
    val type: SeriesType,
    val status: SeriesStatus,
    val synopsis: String = "",
    val tags: List<String> = emptyList(),
    val lastReadChapterId: String? = null,
    val updatedAt: Long = System.currentTimeMillis()
)

data class Chapter(
    val id: String,
    val seriesId: String,
    val chapterNumber: Double,
    val title: String,
    val pageUrls: List<String>,
    val createdAt: Long = System.currentTimeMillis(),
    val isOfflineCached: Boolean = false
) {
    val displayNumber: String
        get() = if (chapterNumber % 1.0 == 0.0) {
            chapterNumber.toInt().toString()
        } else {
            chapterNumber.toString()
        }
}

data class ReadingProgress(
    val seriesId: String,
    val chapterId: String,
    val currentPage: Int = 0,
    val scrollPercentage: Float = 0f,
    val isCompleted: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

data class ExtractedPage(
    val id: String,
    val fileName: String,
    val localPath: String,
    val orderIndex: Int
)

data class SupabaseConfig(
    val url: String = "",
    val anonKey: String = "",
    val bucketName: String = "komavault-pages",
    val userEmail: String = "",
    val accessToken: String = "",
    val isEnabled: Boolean = false
) {
    val isConfigured: Boolean
        get() = isEnabled && url.isNotBlank() && anonKey.isNotBlank()
}

data class SavedCloudUrl(
    val id: String,
    val label: String,
    val url: String,
    val createdAt: Long = System.currentTimeMillis()
)
