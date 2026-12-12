package com.example

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.screens.AddContentSheet
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.ReaderScreen
import com.example.ui.screens.SeriesDetailScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.ElevatedSurface
import com.example.ui.theme.InkWhite
import com.example.ui.theme.KomaVaultTheme
import com.example.ui.viewmodel.ReaderViewModel
import com.example.ui.viewmodel.UploadWorkflowTab
import com.example.ui.viewmodel.VaultViewModel

object Routes {
    const val LIBRARY = "library"
    const val DETAIL = "detail/{seriesId}"
    const val READER = "reader/{seriesId}/{chapterId}"
    const val SETTINGS = "settings"

    fun detail(seriesId: String) = "detail/${Uri.encode(seriesId)}"
    fun reader(seriesId: String, chapterId: String) =
        "reader/${Uri.encode(seriesId)}/${Uri.encode(chapterId)}"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            KomaVaultTheme {
                KomaVaultApp()
            }
        }
    }
}

@Composable
fun KomaVaultApp(
    vaultViewModel: VaultViewModel = viewModel()
) {
    val navController = rememberNavController()
    val libraryState by vaultViewModel.libraryState.collectAsStateWithLifecycle()
    val uploaderState by vaultViewModel.uploaderState.collectAsStateWithLifecycle()
    val supabaseConfig by vaultViewModel.supabaseConfig.collectAsStateWithLifecycle()
    val savedCloudUrls by vaultViewModel.savedCloudUrls.collectAsStateWithLifecycle()
    val settingsState by vaultViewModel.settingsState.collectAsStateWithLifecycle()
    val sortAscending by vaultViewModel.chapterSortAscending.collectAsStateWithLifecycle()
    val cachingIds by vaultViewModel.cachingChapterIds.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        vaultViewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = Routes.LIBRARY
        ) {
            composable(Routes.LIBRARY) {
                LibraryScreen(
                    uiState = libraryState,
                    supabaseConfig = supabaseConfig,
                    onSelectFilter = vaultViewModel::setFilter,
                    onSearchQueryChange = vaultViewModel::setSearchQuery,
                    onSeriesClick = { seriesId ->
                        navController.navigate(Routes.detail(seriesId))
                    },
                    onContinueReadingClick = { seriesId, chapterId ->
                        navController.navigate(Routes.reader(seriesId, chapterId))
                    },
                    onOpenAddContent = {
                        vaultViewModel.openUploaderSheet(UploadWorkflowTab.CREATE_SERIES)
                    },
                    onOpenSettings = {
                        vaultViewModel.refreshCacheStats()
                        navController.navigate(Routes.SETTINGS)
                    }
                )
            }

            composable(
                route = Routes.DETAIL,
                arguments = listOf(navArgument("seriesId") { type = NavType.StringType })
            ) { backStackEntry ->
                val seriesId = backStackEntry.arguments?.getString("seriesId").orEmpty()
                val series by vaultViewModel.observeSeries(seriesId).collectAsStateWithLifecycle(initialValue = null)
                val chapters by vaultViewModel.observeChapters(seriesId).collectAsStateWithLifecycle(initialValue = emptyList())
                val progress by vaultViewModel.observeProgress(seriesId).collectAsStateWithLifecycle(initialValue = null)

                SeriesDetailScreen(
                    series = series,
                    chapters = chapters,
                    progress = progress,
                    sortAscending = sortAscending,
                    cachingChapterIds = cachingIds,
                    onBack = { navController.popBackStack() },
                    onToggleSortOrder = vaultViewModel::toggleChapterSortOrder,
                    onOpenReader = { chapterId ->
                        navController.navigate(Routes.reader(seriesId, chapterId))
                    },
                    onAddChapter = {
                        vaultViewModel.openUploaderSheet(
                            tab = UploadWorkflowTab.UPLOAD_CHAPTER,
                            preselectedSeriesId = seriesId
                        )
                    },
                    onChangeCover = { coverUri ->
                        vaultViewModel.updateSeriesCover(seriesId, coverUri, null)
                    },
                    onToggleOfflineCache = vaultViewModel::toggleOfflineCache,
                    onDeleteSeries = {
                        vaultViewModel.deleteSeries(seriesId) {
                            navController.popBackStack()
                        }
                    }
                )
            }

            composable(
                route = Routes.READER,
                arguments = listOf(
                    navArgument("seriesId") { type = NavType.StringType },
                    navArgument("chapterId") { type = NavType.StringType }
                )
            ) { backStackEntry ->
                val seriesId = backStackEntry.arguments?.getString("seriesId").orEmpty()
                val chapterId = backStackEntry.arguments?.getString("chapterId").orEmpty()
                val readerViewModel: ReaderViewModel = viewModel(backStackEntry)
                val readerState by readerViewModel.uiState.collectAsStateWithLifecycle()

                LaunchedEffect(seriesId, chapterId) {
                    readerViewModel.load(seriesId, chapterId)
                }

                ReaderScreen(
                    uiState = readerState,
                    onBack = { navController.popBackStack() },
                    onToggleHud = readerViewModel::toggleHud,
                    onOpenSettingsSheet = readerViewModel::setSettingsSheetOpen,
                    onSelectReadingMode = readerViewModel::setReadingMode,
                    onSelectScaleMode = readerViewModel::setScaleMode,
                    onTogglePageOverlay = readerViewModel::setShowPageOverlay,
                    onSelectChapter = readerViewModel::selectChapter,
                    onPrevChapter = readerViewModel::prevChapter,
                    onNextChapter = readerViewModel::nextChapter,
                    onPageChanged = readerViewModel::onPageChanged,
                    onWebtoonScroll = readerViewModel::onWebtoonScroll
                )
            }

            composable(Routes.SETTINGS) {
                SettingsScreen(
                    config = supabaseConfig,
                    savedCloudUrls = savedCloudUrls,
                    settingsState = settingsState,
                    onBack = { navController.popBackStack() },
                    onSaveConfig = vaultViewModel::saveSupabaseConfig,
                    onTestConnection = vaultViewModel::testSupabaseConnection,
                    onSignInSupabase = vaultViewModel::signInSupabase,
                    onSyncNow = vaultViewModel::syncWithSupabase,
                    onSaveCloudUrl = vaultViewModel::saveCloudUrl,
                    onDeleteCloudUrl = vaultViewModel::deleteCloudUrl,
                    onClearOfflineCache = vaultViewModel::clearOfflineCache
                )
            }
        }

        if (uploaderState.isSheetOpen) {
            AddContentSheet(
                state = uploaderState,
                seriesList = libraryState.allSeries,
                savedCloudUrls = savedCloudUrls,
                onDismiss = vaultViewModel::closeUploaderSheet,
                onSelectTab = vaultViewModel::setUploaderTab,
                onExtractArchive = vaultViewModel::extractArchive,
                onStageImages = vaultViewModel::stagePickedImages,
                onPrependFrontImage = vaultViewModel::prependFrontImage,
                onImportFromCloudUrl = vaultViewModel::importFromCloudUrl,
                onSaveCloudUrl = { url -> vaultViewModel.saveCloudUrl(url) },
                onDeleteCloudUrl = vaultViewModel::deleteCloudUrl,
                onMovePage = vaultViewModel::moveStagedPage,
                onRemovePage = vaultViewModel::removeStagedPage,
                onClearPages = vaultViewModel::clearStagedPages,
                onCreateSeries = { title, type, status, synopsis, tagsRaw, coverUri, coverUrlInput ->
                    vaultViewModel.createSeries(title, type, status, synopsis, tagsRaw, coverUri, coverUrlInput)
                },
                onUploadChapter = { seriesId, chNum, chTitle, setFirstAsCover ->
                    vaultViewModel.uploadChapter(seriesId, chNum, chTitle, setFirstAsCover)
                }
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(16.dp)
        ) { data ->
            Snackbar(
                snackbarData = data,
                containerColor = ElevatedSurface,
                contentColor = InkWhite,
                actionColor = CrimsonAccent
            )
        }
    }
}
