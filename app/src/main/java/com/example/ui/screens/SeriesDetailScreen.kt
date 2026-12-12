package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.Chapter
import com.example.domain.model.ReadingProgress
import com.example.domain.model.Series
import com.example.ui.components.KomaAsyncImage
import com.example.ui.components.StatusPill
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SeriesDetailScreen(
    series: Series?,
    chapters: List<Chapter>,
    progress: ReadingProgress?,
    sortAscending: Boolean,
    cachingChapterIds: Set<String>,
    onBack: () -> Unit,
    onToggleSortOrder: () -> Unit,
    onOpenReader: (chapterId: String) -> Unit,
    onAddChapter: () -> Unit,
    onChangeCover: (Uri) -> Unit,
    onToggleOfflineCache: (Chapter) -> Unit,
    onDeleteSeries: () -> Unit
) {
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val coverPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) onChangeCover(uri) }

    if (series == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(AmoledBlack),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = CrimsonAccent)
        }
        return
    }

    val sortedChapters = remember(chapters, sortAscending) {
        if (sortAscending) chapters.sortedBy { it.chapterNumber }
        else chapters.sortedByDescending { it.chapterNumber }
    }

    val resumeChapter = remember(chapters, progress) {
        chapters.find { it.id == progress?.chapterId } ?: chapters.minByOrNull { it.chapterNumber }
    }

    Scaffold(
        containerColor = AmoledBlack,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(AmoledBlack)
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(bottom = 36.dp)
        ) {
            // Cover Banner + Header
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(330.dp)
                ) {
                    KomaAsyncImage(
                        pathOrUrl = series.coverUrl,
                        contentDescription = null,
                        modifier = Modifier
                            .fillMaxSize()
                            .alpha(0.32f)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Black.copy(alpha = 0.45f),
                                        Color.Black.copy(alpha = 0.65f),
                                        AmoledBlack
                                    )
                                )
                            )
                    )

                    // Top Navigation Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.55f))
                                .testTag("detail_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to library",
                                tint = InkWhite
                            )
                        }

                        IconButton(
                            onClick = { showDeleteConfirm = true },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.55f))
                                .testTag("delete_series_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "Delete series",
                                tint = MutedSilver
                            )
                        }
                    }

                    // Cover Poster + Title Block
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Box(
                            modifier = Modifier
                                .width(116.dp)
                                .aspectRatio(3f / 4f)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, HairlineBorder, RoundedCornerShape(12.dp))
                                .clickable {
                                    coverPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                                .testTag("edit_series_front_image")
                        ) {
                            KomaAsyncImage(
                                pathOrUrl = series.coverUrl,
                                contentDescription = "${series.title} cover",
                                modifier = Modifier.fillMaxSize()
                            )
                            Text(
                                text = "EDIT",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkWhite,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(6.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color.Black.copy(alpha = 0.78f))
                                    .padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TypeBadge(type = series.type)
                                StatusPill(status = series.status)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = series.title,
                                style = MaterialTheme.typography.headlineMedium,
                                color = InkWhite,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${chapters.size} Chapters • ${series.type.defaultReadingMode().label}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MutedSilver
                            )
                        }
                    }
                }
            }

            // Synopsis, Tags & Primary CTAs
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    if (series.synopsis.isNotBlank()) {
                        Text(
                            text = series.synopsis,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedSilver
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    if (series.tags.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            series.tags.forEach { tag ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(VoidSurface)
                                        .border(0.75.dp, HairlineBorder, RoundedCornerShape(8.dp))
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "#$tag",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MutedSilver
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { resumeChapter?.let { onOpenReader(it.id) } },
                            enabled = resumeChapter != null,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CrimsonAccent,
                                contentColor = InkWhite,
                                disabledContainerColor = ElevatedSurface
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("resume_cta_button")
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (progress != null && resumeChapter != null) {
                                    "Resume Ch. ${resumeChapter.displayNumber}"
                                } else if (resumeChapter != null) {
                                    "Start Ch. ${resumeChapter.displayNumber}"
                                } else {
                                    "No Chapters"
                                },
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        OutlinedButton(
                            onClick = onAddChapter,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = InkWhite),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("detail_add_chapter_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Chapter", style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    Spacer(modifier = Modifier.height(22.dp))

                    // Chapters Header + Sort Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Chapters (${chapters.size})",
                            style = MaterialTheme.typography.titleLarge,
                            color = InkWhite
                        )
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(VoidSurface)
                                .border(1.dp, HairlineBorder, RoundedCornerShape(10.dp))
                                .clickable(onClick = onToggleSortOrder)
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("sort_chapters_button"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (sortAscending) Icons.Filled.ArrowUpward else Icons.Filled.ArrowDownward,
                                contentDescription = "Sort chapters",
                                tint = CyanAccent,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (sortAscending) "Asc" else "Desc",
                                style = MaterialTheme.typography.labelMedium,
                                color = InkWhite
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }

            if (sortedChapters.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 24.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(VoidSurface)
                            .border(1.dp, HairlineBorder, RoundedCornerShape(14.dp))
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No chapters uploaded yet. Tap + Chapter to import images or a .CBZ/.ZIP archive.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedSilver
                        )
                    }
                }
            } else {
                items(sortedChapters, key = { it.id }) { chapter ->
                    val isCurrent = progress?.chapterId == chapter.id
                    val isRead = isCurrent && progress?.isCompleted == true
                    val isCaching = chapter.id in cachingChapterIds

                    ChapterRow(
                        chapter = chapter,
                        isCurrent = isCurrent,
                        isRead = isRead,
                        isCaching = isCaching,
                        onClick = { onOpenReader(chapter.id) },
                        onToggleOffline = { onToggleOfflineCache(chapter) }
                    )
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = ElevatedSurface,
            title = { Text("Delete Series?", color = InkWhite) },
            text = {
                Text(
                    "Remove \"${series.title}\" and all local chapter files from your vault?",
                    color = MutedSilver
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteSeries()
                    }
                ) {
                    Text("Delete", color = CrimsonAccent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel", color = MutedSilver)
                }
            }
        )
    }
}

@Composable
private fun ChapterRow(
    chapter: Chapter,
    isCurrent: Boolean,
    isRead: Boolean,
    isCaching: Boolean,
    onClick: () -> Unit,
    onToggleOffline: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 5.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (isCurrent) Color(0xFF13131C) else VoidSurface)
            .border(
                width = 1.dp,
                color = if (isCurrent) CrimsonAccent.copy(alpha = 0.55f) else HairlineBorder,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("chapter_row_${chapter.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Read / Unread / In-Progress Indicator Dot
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(
                    when {
                        isRead -> SubtleDim
                        isCurrent -> CrimsonAccent
                        else -> CyanAccent
                    }
                )
        )
        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Ch. ${chapter.displayNumber}",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isRead) MutedSilver else InkWhite,
                    fontWeight = FontWeight.Bold
                )
                if (chapter.title.isNotBlank()) {
                    Text(
                        text = " — ${chapter.title}",
                        style = MaterialTheme.typography.titleSmall,
                        color = if (isRead) MutedSilver else InkWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = "${chapter.pageUrls.size} pages" + if (chapter.isOfflineCached) " • Offline Ready" else "",
                style = MaterialTheme.typography.bodySmall,
                color = if (chapter.isOfflineCached) EmeraldCached else SubtleDim
            )
        }

        IconButton(
            onClick = onToggleOffline,
            enabled = !isCaching,
            modifier = Modifier.testTag("offline_toggle_${chapter.id}")
        ) {
            if (isCaching) {
                CircularProgressIndicator(
                    color = CyanAccent,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(20.dp)
                )
            } else {
                Icon(
                    imageVector = if (chapter.isOfflineCached) {
                        Icons.Outlined.CloudDone
                    } else {
                        Icons.Outlined.CloudDownload
                    },
                    contentDescription = if (chapter.isOfflineCached) "Remove offline cache" else "Save for offline reading",
                    tint = if (chapter.isOfflineCached) EmeraldCached else MutedSilver
                )
            }
        }
    }
}
