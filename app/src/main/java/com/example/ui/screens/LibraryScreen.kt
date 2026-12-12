package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.Series
import com.example.domain.model.SupabaseConfig
import com.example.ui.components.KomaAsyncImage
import com.example.ui.components.TypeBadge
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.ElevatedSurface
import com.example.ui.theme.EmeraldCached
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.InkWhite
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.SubtleDim
import com.example.ui.theme.VoidSurface
import com.example.ui.viewmodel.ContinueReadingItem
import com.example.ui.viewmodel.LibraryFilter
import com.example.ui.viewmodel.LibraryUiState

@Composable
fun LibraryScreen(
    uiState: LibraryUiState,
    supabaseConfig: SupabaseConfig,
    onSelectFilter: (LibraryFilter) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSeriesClick: (String) -> Unit,
    onContinueReadingClick: (seriesId: String, chapterId: String) -> Unit,
    onOpenAddContent: () -> Unit,
    onOpenSettings: () -> Unit
) {
    var searchExpanded by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        containerColor = AmoledBlack,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            FloatingActionButton(
                onClick = onOpenAddContent,
                containerColor = CrimsonAccent,
                contentColor = InkWhite,
                shape = RoundedCornerShape(16.dp),
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp),
                modifier = Modifier
                    .navigationBarsPadding()
                    .testTag("add_content_fab")
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = stringResource(R.string.add_content)
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(AmoledBlack)
                .padding(innerPadding)
                .windowInsetsPadding(WindowInsets.statusBars)
        ) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_komavault_mark_1797074226363),
                    contentDescription = "KomaVault emblem",
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .border(1.dp, HairlineBorder, RoundedCornerShape(9.dp)),
                    contentScale = ContentScale.Crop
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineSmall,
                        color = InkWhite
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (supabaseConfig.isConfigured) {
                                Icons.Outlined.CloudDone
                            } else {
                                Icons.Outlined.CloudOff
                            },
                            contentDescription = null,
                            tint = if (supabaseConfig.isConfigured) EmeraldCached else MutedSilver,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (supabaseConfig.isConfigured) "Supabase Connected" else "Local Vault",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (supabaseConfig.isConfigured) EmeraldCached else MutedSilver
                        )
                    }
                }

                IconButton(
                    onClick = {
                        searchExpanded = !searchExpanded
                        if (!searchExpanded) onSearchQueryChange("")
                    },
                    modifier = Modifier.testTag("toggle_search_button")
                ) {
                    Icon(
                        imageVector = if (searchExpanded) Icons.Filled.Close else Icons.Filled.Search,
                        contentDescription = "Search library",
                        tint = InkWhite
                    )
                }

                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("open_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = "Vault Settings",
                        tint = InkWhite
                    )
                }
            }

            AnimatedVisibility(visible = searchExpanded) {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.search_placeholder),
                            color = SubtleDim
                        )
                    },
                    singleLine = true,
                    leadingIcon = {
                        Icon(Icons.Filled.Search, contentDescription = null, tint = MutedSilver)
                    },
                    trailingIcon = {
                        if (uiState.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear search", tint = MutedSilver)
                            }
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CrimsonAccent,
                        unfocusedBorderColor = HairlineBorder,
                        focusedContainerColor = VoidSurface,
                        unfocusedContainerColor = VoidSurface,
                        focusedTextColor = InkWhite,
                        unfocusedTextColor = InkWhite
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .testTag("library_search_input")
                )
            }

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 152.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                // Continue Reading Carousel
                if (uiState.continueReading.isNotEmpty() && uiState.searchQuery.isBlank()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp, bottom = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.continue_reading),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = InkWhite
                                )
                                Text(
                                    text = "${uiState.continueReading.size} ACTIVE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CrimsonAccent
                                )
                            }

                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                contentPadding = PaddingValues(end = 8.dp)
                            ) {
                                items(uiState.continueReading, key = { it.series.id }) { item ->
                                    ContinueReadingCard(
                                        item = item,
                                        onClick = {
                                            onContinueReadingClick(item.series.id, item.chapter.id)
                                        }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                        }
                    }
                }

                // Filter bar + Vault header
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.your_vault),
                                style = MaterialTheme.typography.titleLarge,
                                color = InkWhite
                            )
                            Text(
                                text = "${uiState.filteredSeries.size} TITLES",
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedSilver
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            LibraryFilter.entries.forEach { filter ->
                                val selected = uiState.filter == filter
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectFilter(filter) },
                                    label = {
                                        Text(
                                            text = filter.label,
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = VoidSurface,
                                        labelColor = MutedSilver,
                                        selectedContainerColor = CrimsonAccent,
                                        selectedLabelColor = InkWhite
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = HairlineBorder,
                                        selectedBorderColor = CrimsonAccent
                                    ),
                                    modifier = Modifier.testTag("filter_chip_${filter.name.lowercase()}")
                                )
                            }
                        }
                    }
                }

                if (uiState.filteredSeries.isEmpty() && !uiState.isLoading) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        EmptyVaultView(
                            isSearchActive = uiState.searchQuery.isNotBlank(),
                            onAddClick = onOpenAddContent
                        )
                    }
                } else {
                    items(uiState.filteredSeries, key = { it.id }) { series ->
                        val chapterCount = uiState.chapterCounts[series.id] ?: 0
                        val hasProgress = uiState.progressBySeries.containsKey(series.id)
                        SeriesGridCard(
                            series = series,
                            chapterCount = chapterCount,
                            hasActiveProgress = hasProgress,
                            onClick = { onSeriesClick(series.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ContinueReadingCard(
    item: ContinueReadingItem,
    onClick: () -> Unit
) {
    val totalPages = item.chapter.pageUrls.size.coerceAtLeast(1)
    val pct = if (item.progress.isCompleted) {
        1f
    } else if (item.progress.scrollPercentage > 0f) {
        item.progress.scrollPercentage.coerceIn(0.05f, 1f)
    } else {
        ((item.progress.currentPage + 1).toFloat() / totalPages.toFloat()).coerceIn(0.05f, 1f)
    }

    Row(
        modifier = Modifier
            .width(276.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(VoidSurface)
            .border(1.dp, HairlineBorder, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(10.dp)
            .testTag("continue_card_${item.series.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        KomaAsyncImage(
            pathOrUrl = item.series.coverUrl,
            contentDescription = item.series.title,
            modifier = Modifier
                .width(64.dp)
                .height(88.dp)
                .clip(RoundedCornerShape(10.dp))
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            TypeBadge(type = item.series.type)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = item.series.title,
                style = MaterialTheme.typography.titleSmall,
                color = InkWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "CH. ${item.chapter.displayNumber} • Page ${item.progress.currentPage + 1}/$totalPages",
                style = MaterialTheme.typography.labelMedium,
                color = MutedSilver,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { pct },
                color = if (item.series.type.name == "MANHWA") CyanAccent else CrimsonAccent,
                trackColor = ElevatedSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape)
            )
        }
    }
}

@Composable
private fun SeriesGridCard(
    series: Series,
    chapterCount: Int,
    hasActiveProgress: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(VoidSurface)
            .border(1.dp, HairlineBorder, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("series_card_${series.id}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(3f / 4f)
                .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
        ) {
            KomaAsyncImage(
                pathOrUrl = series.coverUrl,
                contentDescription = "${series.title} cover",
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f)),
                            startY = 180f
                        )
                    )
            )
            TypeBadge(
                type = series.type,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
            )
            if (hasActiveProgress) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(CrimsonAccent)
                )
            }
            Text(
                text = "$chapterCount CH",
                style = MaterialTheme.typography.labelSmall,
                color = InkWhite,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(Color.Black.copy(alpha = 0.72f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }

        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)) {
            Text(
                text = series.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = InkWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (series.tags.isNotEmpty()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = series.tags.take(2).joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSilver,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun EmptyVaultView(
    isSearchActive: Boolean,
    onAddClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Outlined.MenuBook,
            contentDescription = null,
            tint = SubtleDim,
            modifier = Modifier.size(56.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = if (isSearchActive) "No matching titles" else stringResource(R.string.empty_library_title),
            style = MaterialTheme.typography.titleMedium,
            color = InkWhite
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = if (isSearchActive) {
                "Try a different title, tag, or clear the search filter."
            } else {
                stringResource(R.string.empty_library_hint)
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MutedSilver
        )
        if (!isSearchActive) {
            Spacer(modifier = Modifier.height(16.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(CrimsonAccent)
                    .clickable(onClick = onAddClick)
                    .padding(horizontal = 18.dp, vertical = 10.dp)
            ) {
                Text(
                    text = stringResource(R.string.add_content),
                    style = MaterialTheme.typography.labelLarge,
                    color = InkWhite
                )
            }
        }
    }
}
