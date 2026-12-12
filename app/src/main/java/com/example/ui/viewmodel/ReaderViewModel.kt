package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.KomaDatabase
import com.example.data.local.PreferencesManager
import com.example.data.storage.KomaStorageRepository
import com.example.data.storage.StorageService
import com.example.data.storage.SupabaseClient
import com.example.domain.model.Chapter
import com.example.domain.model.ReadingMode
import com.example.domain.model.ReadingProgress
import com.example.domain.model.ScaleMode
import com.example.domain.model.Series
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ReaderUiState(
    val isLoading: Boolean = true,
    val series: Series? = null,
    val chapters: List<Chapter> = emptyList(),
    val activeChapter: Chapter? = null,
    val readingMode: ReadingMode = ReadingMode.WEBTOON_VERTICAL,
    val scaleMode: ScaleMode = ScaleMode.FIT_WIDTH,
    val currentPage: Int = 0,
    val scrollPercentage: Float = 0f,
    val showHud: Boolean = false,
    val showSettingsSheet: Boolean = false,
    val showPageOverlay: Boolean = true
) {
    val totalPages: Int get() = activeChapter?.pageUrls?.size ?: 0
    val activeChapterIndex: Int
        get() = chapters.indexOfFirst { it.id == activeChapter?.id }
    val hasNextChapter: Boolean
        get() = activeChapterIndex in 0 until (chapters.size - 1)
    val hasPrevChapter: Boolean
        get() = activeChapterIndex > 0
}

class ReaderViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = KomaDatabase.getInstance(application).komaDao()
    private val preferences = PreferencesManager(application)
    private val storage: StorageService = KomaStorageRepository(application, dao, preferences, SupabaseClient())

    private val _uiState = MutableStateFlow(ReaderUiState())
    val uiState: StateFlow<ReaderUiState> = _uiState.asStateFlow()

    private var saveJob: Job? = null
    private var loadedKey: String? = null

    fun load(seriesId: String, chapterId: String) {
        val key = "$seriesId:$chapterId"
        if (loadedKey == key) return
        loadedKey = key

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val series = storage.observeSeriesById(seriesId).first()
            val chapters = storage.observeChapters(seriesId).first().sortedBy { it.chapterNumber }
            val targetChapter = chapters.find { it.id == chapterId } ?: chapters.firstOrNull()
            val savedProgress = storage.observeProgress(seriesId).first()
            val defaultScale = preferences.defaultScaleMode.first()
            val showOverlay = preferences.showPageOverlay.first()

            val initialPage = if (savedProgress?.chapterId == targetChapter?.id) {
                savedProgress?.currentPage?.coerceIn(0, maxOf(0, (targetChapter?.pageUrls?.size ?: 1) - 1)) ?: 0
            } else 0

            val initialScroll = if (savedProgress?.chapterId == targetChapter?.id) {
                savedProgress?.scrollPercentage ?: 0f
            } else 0f

            val mode = series?.type?.defaultReadingMode() ?: ReadingMode.WEBTOON_VERTICAL

            _uiState.update {
                it.copy(
                    isLoading = false,
                    series = series,
                    chapters = chapters,
                    activeChapter = targetChapter,
                    readingMode = mode,
                    scaleMode = defaultScale,
                    currentPage = initialPage,
                    scrollPercentage = initialScroll,
                    showHud = false,
                    showPageOverlay = showOverlay
                )
            }
        }
    }

    fun selectChapter(chapterId: String) {
        val chapters = _uiState.value.chapters
        val next = chapters.find { it.id == chapterId } ?: return
        _uiState.update {
            it.copy(
                activeChapter = next,
                currentPage = 0,
                scrollPercentage = 0f
            )
        }
        persistProgress(page = 0, scrollPct = 0f, immediate = true)
    }

    fun nextChapter() {
        val state = _uiState.value
        val idx = state.activeChapterIndex
        if (idx in 0 until state.chapters.lastIndex) {
            selectChapter(state.chapters[idx + 1].id)
        }
    }

    fun prevChapter() {
        val state = _uiState.value
        val idx = state.activeChapterIndex
        if (idx > 0) {
            selectChapter(state.chapters[idx - 1].id)
        }
    }

    fun toggleHud() {
        _uiState.update { it.copy(showHud = !it.showHud) }
    }

    fun setSettingsSheetOpen(open: Boolean) {
        _uiState.update { it.copy(showSettingsSheet = open) }
    }

    fun setReadingMode(mode: ReadingMode) {
        _uiState.update { it.copy(readingMode = mode) }
    }

    fun setScaleMode(mode: ScaleMode) {
        _uiState.update { it.copy(scaleMode = mode) }
        viewModelScope.launch { preferences.setDefaultScaleMode(mode) }
    }

    fun setShowPageOverlay(show: Boolean) {
        _uiState.update { it.copy(showPageOverlay = show) }
        viewModelScope.launch { preferences.setShowPageOverlay(show) }
    }

    fun onPageChanged(pageIndex: Int) {
        val total = _uiState.value.totalPages.coerceAtLeast(1)
        val clamped = pageIndex.coerceIn(0, total - 1)
        val pct = if (total <= 1) 1f else clamped.toFloat() / (total - 1).toFloat()
        _uiState.update { it.copy(currentPage = clamped, scrollPercentage = pct) }
        persistProgress(page = clamped, scrollPct = pct, immediate = false)
    }

    fun onWebtoonScroll(firstVisibleIndex: Int, progressFraction: Float) {
        val total = _uiState.value.totalPages.coerceAtLeast(1)
        val clampedPage = firstVisibleIndex.coerceIn(0, total - 1)
        val clampedPct = progressFraction.coerceIn(0f, 1f)
        _uiState.update { it.copy(currentPage = clampedPage, scrollPercentage = clampedPct) }
        persistProgress(page = clampedPage, scrollPct = clampedPct, immediate = false)
    }

    private fun persistProgress(page: Int, scrollPct: Float, immediate: Boolean) {
        val state = _uiState.value
        val series = state.series ?: return
        val chapter = state.activeChapter ?: return
        val total = chapter.pageUrls.size.coerceAtLeast(1)
        val completed = page >= total - 1 || scrollPct >= 0.95f

        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            if (!immediate) delay(350)
            storage.saveReadingProgress(
                ReadingProgress(
                    seriesId = series.id,
                    chapterId = chapter.id,
                    currentPage = page,
                    scrollPercentage = scrollPct,
                    isCompleted = completed,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }
}
