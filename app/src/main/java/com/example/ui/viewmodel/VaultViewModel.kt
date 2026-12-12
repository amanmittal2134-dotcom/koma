package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.KomaDatabase
import com.example.data.local.PreferencesManager
import com.example.data.storage.KomaStorageRepository
import com.example.data.storage.StorageService
import com.example.data.storage.SupabaseClient
import com.example.domain.model.Chapter
import com.example.domain.model.ExtractedPage
import com.example.domain.model.ReadingProgress
import com.example.domain.model.SavedCloudUrl
import com.example.domain.model.Series
import com.example.domain.model.SeriesStatus
import com.example.domain.model.SeriesType
import com.example.domain.model.SupabaseConfig
import com.example.util.ArchiveExtractor
import com.example.util.CloudImporter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class LibraryFilter(val label: String) {
    ALL("All"),
    MANGA("Manga"),
    MANHWA("Manhwa")
}

enum class UploadWorkflowTab(val label: String) {
    CREATE_SERIES("New Series"),
    UPLOAD_CHAPTER("Upload Chapter")
}

data class ContinueReadingItem(
    val series: Series,
    val chapter: Chapter,
    val progress: ReadingProgress
)

data class UploaderUiState(
    val isSheetOpen: Boolean = false,
    val activeTab: UploadWorkflowTab = UploadWorkflowTab.CREATE_SERIES,
    val preselectedSeriesId: String? = null,
    val isExtracting: Boolean = false,
    val isSubmitting: Boolean = false,
    val stagedPages: List<ExtractedPage> = emptyList(),
    val errorMessage: String? = null
)

data class SettingsUiState(
    val isTesting: Boolean = false,
    val isSyncing: Boolean = false,
    val isAuthenticating: Boolean = false,
    val cachedChaptersCount: Int = 0,
    val cachedBytes: Long = 0L,
    val statusBanner: String? = null
)

data class LibraryUiState(
    val isLoading: Boolean = true,
    val filter: LibraryFilter = LibraryFilter.ALL,
    val searchQuery: String = "",
    val allSeries: List<Series> = emptyList(),
    val filteredSeries: List<Series> = emptyList(),
    val continueReading: List<ContinueReadingItem> = emptyList(),
    val chapterCounts: Map<String, Int> = emptyMap(),
    val progressBySeries: Map<String, ReadingProgress> = emptyMap()
)

class VaultViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = KomaDatabase.getInstance(application).komaDao()
    val preferences = PreferencesManager(application)
    private val supabaseClient = SupabaseClient()
    val storage: StorageService = KomaStorageRepository(application, dao, preferences, supabaseClient)

    private val _filter = MutableStateFlow(LibraryFilter.ALL)
    private val _searchQuery = MutableStateFlow("")
    private val _isSeeded = MutableStateFlow(false)
    private val _chapterSortAscending = MutableStateFlow(false)
    val chapterSortAscending: StateFlow<Boolean> = _chapterSortAscending.asStateFlow()

    private val _cachingChapterIds = MutableStateFlow<Set<String>>(emptySet())
    val cachingChapterIds: StateFlow<Set<String>> = _cachingChapterIds.asStateFlow()

    private val _uploaderState = MutableStateFlow(UploaderUiState())
    val uploaderState: StateFlow<UploaderUiState> = _uploaderState.asStateFlow()

    private val _settingsState = MutableStateFlow(SettingsUiState())
    val settingsState: StateFlow<SettingsUiState> = _settingsState.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>()
    val snackbarEvents = _snackbarEvents.asSharedFlow()

    val supabaseConfig: StateFlow<SupabaseConfig> = preferences.supabaseConfig.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SupabaseConfig()
    )

    val savedCloudUrls: StateFlow<List<SavedCloudUrl>> = preferences.savedCloudUrls.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val libraryState: StateFlow<LibraryUiState> = combine(
        storage.observeSeries(),
        storage.observeAllChapters(),
        storage.observeAllProgress(),
        _filter,
        _searchQuery
    ) { seriesList, chaptersList, progressList, filter, query ->
        val chaptersById = chaptersList.associateBy { it.id }
        val chapterCounts = chaptersList.groupingBy { it.seriesId }.eachCount()
        val progressMap = progressList.associateBy { it.seriesId }

        val continueItems = progressList
            .sortedByDescending { it.updatedAt }
            .mapNotNull { prog ->
                val s = seriesList.find { it.id == prog.seriesId } ?: return@mapNotNull null
                val c = chaptersById[prog.chapterId] ?: return@mapNotNull null
                ContinueReadingItem(series = s, chapter = c, progress = prog)
            }

        val normalizedQuery = query.trim().lowercase()
        val filtered = seriesList.filter { s ->
            val matchesType = when (filter) {
                LibraryFilter.ALL -> true
                LibraryFilter.MANGA -> s.type == SeriesType.MANGA
                LibraryFilter.MANHWA -> s.type == SeriesType.MANHWA
            }
            val matchesQuery = normalizedQuery.isBlank() ||
                s.title.lowercase().contains(normalizedQuery) ||
                s.tags.any { it.lowercase().contains(normalizedQuery) }
            matchesType && matchesQuery
        }

        LibraryUiState(
            isLoading = !_isSeeded.value && seriesList.isEmpty(),
            filter = filter,
            searchQuery = query,
            allSeries = seriesList,
            filteredSeries = filtered,
            continueReading = continueItems,
            chapterCounts = chapterCounts,
            progressBySeries = progressMap
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = LibraryUiState()
    )

    init {
        viewModelScope.launch {
            storage.ensureSeeded()
            _isSeeded.value = true
            refreshCacheStats()
        }
    }

    fun setFilter(filter: LibraryFilter) {
        _filter.value = filter
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun toggleChapterSortOrder() {
        _chapterSortAscending.update { !it }
    }

    fun observeSeries(seriesId: String): Flow<Series?> = storage.observeSeriesById(seriesId)

    fun observeChapters(seriesId: String): Flow<List<Chapter>> = storage.observeChapters(seriesId)

    fun observeProgress(seriesId: String): Flow<ReadingProgress?> = storage.observeProgress(seriesId)

    fun openUploaderSheet(
        tab: UploadWorkflowTab = UploadWorkflowTab.CREATE_SERIES,
        preselectedSeriesId: String? = null
    ) {
        _uploaderState.update {
            it.copy(
                isSheetOpen = true,
                activeTab = tab,
                preselectedSeriesId = preselectedSeriesId,
                errorMessage = null
            )
        }
    }

    fun closeUploaderSheet() {
        _uploaderState.update {
            it.copy(isSheetOpen = false, errorMessage = null)
        }
    }

    fun setUploaderTab(tab: UploadWorkflowTab) {
        _uploaderState.update { it.copy(activeTab = tab, errorMessage = null) }
    }

    fun extractArchive(uri: Uri) {
        viewModelScope.launch {
            _uploaderState.update { it.copy(isExtracting = true, errorMessage = null) }
            val result = ArchiveExtractor.extractArchiveOrPdf(getApplication(), uri)
            result.onSuccess { pages ->
                _uploaderState.update {
                    it.copy(isExtracting = false, stagedPages = pages)
                }
            }.onFailure { err ->
                _uploaderState.update {
                    it.copy(
                        isExtracting = false,
                        errorMessage = err.message ?: "Failed to extract file"
                    )
                }
            }
        }
    }

    fun prependFrontImage(uri: Uri) {
        viewModelScope.launch {
            _uploaderState.update { it.copy(isExtracting = true, errorMessage = null) }
            val result = ArchiveExtractor.stagePickedImages(getApplication(), listOf(uri))
            result.onSuccess { staged ->
                val front = staged.firstOrNull()?.copy(fileName = "Front Cover.jpg")
                _uploaderState.update { state ->
                    val combined = if (front != null) listOf(front) + state.stagedPages else state.stagedPages
                    state.copy(
                        isExtracting = false,
                        stagedPages = combined.mapIndexed { idx, p -> p.copy(orderIndex = idx) }
                    )
                }
            }.onFailure { err ->
                _uploaderState.update {
                    it.copy(
                        isExtracting = false,
                        errorMessage = err.message ?: "Failed to load front image"
                    )
                }
            }
        }
    }

    fun stagePickedImages(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _uploaderState.update { it.copy(isExtracting = true, errorMessage = null) }
            val result = ArchiveExtractor.stagePickedImages(getApplication(), uris)
            result.onSuccess { pages ->
                _uploaderState.update {
                    it.copy(isExtracting = false, stagedPages = pages)
                }
            }.onFailure { err ->
                _uploaderState.update {
                    it.copy(
                        isExtracting = false,
                        errorMessage = err.message ?: "Failed to load selected images"
                    )
                }
            }
        }
    }

    fun importFromCloudUrl(rawInput: String) {
        viewModelScope.launch {
            rawInput.split('\n', ',')
                .map { it.trim() }
                .filter { it.startsWith("http://") || it.startsWith("https://") }
                .forEach { url -> preferences.saveCloudUrl(url) }

            _uploaderState.update { it.copy(isExtracting = true, errorMessage = null) }
            val result = CloudImporter.fetchPagesFromCloudInput(getApplication(), rawInput)
            result.onSuccess { pages ->
                _uploaderState.update {
                    it.copy(isExtracting = false, stagedPages = pages)
                }
            }.onFailure { err ->
                _uploaderState.update {
                    it.copy(
                        isExtracting = false,
                        errorMessage = err.message ?: "Failed to fetch from cloud URL"
                    )
                }
            }
        }
    }

    fun saveCloudUrl(rawUrl: String, label: String? = null) {
        val trimmed = rawUrl.trim()
        if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) return
        viewModelScope.launch {
            preferences.saveCloudUrl(trimmed, label)
            _snackbarEvents.emit("Saved URL to your vault")
        }
    }

    fun deleteCloudUrl(id: String) {
        viewModelScope.launch {
            preferences.deleteCloudUrl(id)
            _snackbarEvents.emit("Deleted saved URL")
        }
    }

    fun moveStagedPage(fromIndex: Int, toIndex: Int) {
        _uploaderState.update { state ->
            val current = state.stagedPages.toMutableList()
            if (fromIndex !in current.indices || toIndex !in current.indices) return@update state
            val item = current.removeAt(fromIndex)
            current.add(toIndex, item)
            state.copy(
                stagedPages = current.mapIndexed { idx, p -> p.copy(orderIndex = idx) }
            )
        }
    }

    fun removeStagedPage(index: Int) {
        _uploaderState.update { state ->
            val current = state.stagedPages.toMutableList()
            if (index !in current.indices) return@update state
            current.removeAt(index)
            state.copy(
                stagedPages = current.mapIndexed { idx, p -> p.copy(orderIndex = idx) }
            )
        }
    }

    fun clearStagedPages() {
        _uploaderState.update { it.copy(stagedPages = emptyList(), errorMessage = null) }
    }

    fun createSeries(
        title: String,
        type: SeriesType,
        status: SeriesStatus,
        synopsis: String,
        tagsRaw: String,
        coverUri: Uri?,
        coverUrlInput: String? = null,
        onSuccess: (Series) -> Unit = {}
    ) {
        if (title.isBlank()) {
            _uploaderState.update { it.copy(errorMessage = "Please enter a series title") }
            return
        }
        viewModelScope.launch {
            if (!coverUrlInput.isNullOrBlank()) {
                val trimmed = coverUrlInput.trim()
                if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
                    preferences.saveCloudUrl(trimmed, "$title Cover")
                }
            }
            _uploaderState.update { it.copy(isSubmitting = true, errorMessage = null) }
            val tags = tagsRaw.split(",").map { it.trim() }.filter { it.isNotBlank() }
            val result = storage.createSeries(title, type, status, synopsis, tags, coverUri, coverUrlInput)
            result.onSuccess { series ->
                _uploaderState.update {
                    it.copy(isSubmitting = false, isSheetOpen = false)
                }
                _snackbarEvents.emit("Added \"${series.title}\" to KomaVault")
                onSuccess(series)
            }.onFailure { err ->
                _uploaderState.update {
                    it.copy(
                        isSubmitting = false,
                        errorMessage = err.message ?: "Could not create series"
                    )
                }
            }
        }
    }

    fun updateSeriesCover(seriesId: String, coverUri: Uri?, coverUrlInput: String?) {
        viewModelScope.launch {
            val result = storage.updateSeriesCover(seriesId, coverUri, coverUrlInput)
            result.onSuccess {
                _snackbarEvents.emit("Updated series front image")
            }.onFailure { err ->
                _snackbarEvents.emit(err.message ?: "Could not update front image")
            }
        }
    }

    fun uploadChapter(
        seriesId: String,
        chapterNumberText: String,
        chapterTitle: String,
        setFirstPageAsCover: Boolean = false,
        onSuccess: (Chapter) -> Unit = {}
    ) {
        val number = chapterNumberText.toDoubleOrNull()
        if (seriesId.isBlank()) {
            _uploaderState.update { it.copy(errorMessage = "Choose a series first") }
            return
        }
        if (number == null) {
            _uploaderState.update { it.copy(errorMessage = "Enter a valid chapter number") }
            return
        }
        val pages = _uploaderState.value.stagedPages
        if (pages.isEmpty()) {
            _uploaderState.update { it.copy(errorMessage = "Import a PDF, CBZ/ZIP, images, or Cloud URL first") }
            return
        }

        viewModelScope.launch {
            _uploaderState.update { it.copy(isSubmitting = true, errorMessage = null) }
            val result = storage.uploadChapter(seriesId, number, chapterTitle, pages, setFirstPageAsCover)
            result.onSuccess { chapter ->
                _uploaderState.update {
                    it.copy(
                        isSubmitting = false,
                        isSheetOpen = false,
                        stagedPages = emptyList()
                    )
                }
                refreshCacheStats()
                _snackbarEvents.emit("Uploaded Ch. ${chapter.displayNumber} (${chapter.pageUrls.size} pages)")
                onSuccess(chapter)
            }.onFailure { err ->
                _uploaderState.update {
                    it.copy(
                        isSubmitting = false,
                        errorMessage = err.message ?: "Upload failed"
                    )
                }
            }
        }
    }

    fun toggleOfflineCache(chapter: Chapter) {
        viewModelScope.launch {
            _cachingChapterIds.update { it + chapter.id }
            val result = storage.toggleOfflineCache(chapter)
            _cachingChapterIds.update { it - chapter.id }
            result.onSuccess { cached ->
                refreshCacheStats()
                _snackbarEvents.emit(
                    if (cached) "Ch. ${chapter.displayNumber} saved for offline reading"
                    else "Removed offline cache for Ch. ${chapter.displayNumber}"
                )
            }.onFailure { err ->
                _snackbarEvents.emit(err.message ?: "Offline cache failed")
            }
        }
    }

    fun deleteSeries(seriesId: String, onDone: () -> Unit) {
        viewModelScope.launch {
            storage.deleteSeries(seriesId)
            refreshCacheStats()
            _snackbarEvents.emit("Series deleted from vault")
            onDone()
        }
    }

    fun deleteChapter(chapter: Chapter) {
        viewModelScope.launch {
            storage.deleteChapter(chapter.id)
            refreshCacheStats()
            _snackbarEvents.emit("Deleted Ch. ${chapter.displayNumber}")
        }
    }

    fun saveSupabaseConfig(config: SupabaseConfig) {
        viewModelScope.launch {
            preferences.saveSupabaseConfig(config)
            _settingsState.update { it.copy(statusBanner = "Supabase configuration saved") }
        }
    }

    fun testSupabaseConnection(url: String, anonKey: String) {
        viewModelScope.launch {
            _settingsState.update { it.copy(isTesting = true, statusBanner = null) }
            val result = supabaseClient.testConnection(url, anonKey)
            _settingsState.update {
                it.copy(
                    isTesting = false,
                    statusBanner = result.getOrElse { e -> "Connection failed: ${e.message}" }
                )
            }
        }
    }

    fun signInSupabase(config: SupabaseConfig, email: String, password: String) {
        viewModelScope.launch {
            _settingsState.update { it.copy(isAuthenticating = true, statusBanner = null) }
            val result = supabaseClient.signInWithPassword(config.url, config.anonKey, email, password)
            result.onSuccess { token ->
                preferences.saveSupabaseConfig(config.copy(userEmail = email.trim(), accessToken = token))
                _settingsState.update {
                    it.copy(isAuthenticating = false, statusBanner = "Signed in as $email")
                }
            }.onFailure { err ->
                _settingsState.update {
                    it.copy(isAuthenticating = false, statusBanner = "Sign-in failed: ${err.message}")
                }
            }
        }
    }

    fun syncWithSupabase() {
        viewModelScope.launch {
            _settingsState.update { it.copy(isSyncing = true, statusBanner = null) }
            val result = storage.syncWithSupabase()
            _settingsState.update {
                it.copy(
                    isSyncing = false,
                    statusBanner = result.getOrElse { e -> e.message ?: "Sync failed" }
                )
            }
        }
    }

    fun refreshCacheStats() {
        viewModelScope.launch {
            val (count, bytes) = storage.getOfflineCacheStats()
            _settingsState.update {
                it.copy(cachedChaptersCount = count, cachedBytes = bytes)
            }
        }
    }

    fun clearOfflineCache() {
        viewModelScope.launch {
            val res = storage.clearOfflineCache()
            refreshCacheStats()
            res.onSuccess { cleared ->
                _settingsState.update {
                    it.copy(statusBanner = "Cleared offline cache ($cleared chapters)")
                }
            }
        }
    }
}
