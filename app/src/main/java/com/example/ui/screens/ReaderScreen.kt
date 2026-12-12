package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.ReadingMode
import com.example.domain.model.ScaleMode
import com.example.ui.components.KomaAsyncImage
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.ElevatedSurface
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.InkWhite
import com.example.ui.theme.ModalSurface
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.VoidSurface
import com.example.ui.viewmodel.ReaderUiState
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderScreen(
    uiState: ReaderUiState,
    onBack: () -> Unit,
    onToggleHud: () -> Unit,
    onOpenSettingsSheet: (Boolean) -> Unit,
    onSelectReadingMode: (ReadingMode) -> Unit,
    onSelectScaleMode: (ScaleMode) -> Unit,
    onTogglePageOverlay: (Boolean) -> Unit,
    onSelectChapter: (String) -> Unit,
    onPrevChapter: () -> Unit,
    onNextChapter: () -> Unit,
    onPageChanged: (Int) -> Unit,
    onWebtoonScroll: (Int, Float) -> Unit
) {
    val activeChapter = uiState.activeChapter
    val scope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AmoledBlack)
    ) {
        if (uiState.isLoading || activeChapter == null) {
            CircularProgressIndicator(
                color = CrimsonAccent,
                modifier = Modifier.align(Alignment.Center)
            )
            return@Box
        }

        val pages = activeChapter.pageUrls
        if (pages.isEmpty()) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("This chapter has no pages.", color = MutedSilver)
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Go Back",
                    color = CrimsonAccent,
                    modifier = Modifier.clickable(onClick = onBack)
                )
            }
            return@Box
        }

        val webtoonListState = rememberLazyListState(
            initialFirstVisibleItemIndex = uiState.currentPage.coerceIn(0, pages.lastIndex)
        )
        val pagerState = rememberPagerState(
            initialPage = uiState.currentPage.coerceIn(0, pages.lastIndex),
            pageCount = { pages.size }
        )

        // Sync chapter changes to scroll/pager positions
        LaunchedEffect(activeChapter.id, uiState.readingMode) {
            val target = uiState.currentPage.coerceIn(0, pages.lastIndex)
            if (uiState.readingMode == ReadingMode.WEBTOON_VERTICAL) {
                webtoonListState.scrollToItem(target)
            } else {
                pagerState.scrollToPage(target)
            }
        }

        // Observe Webtoon vertical scroll position
        LaunchedEffect(webtoonListState, activeChapter.id, uiState.readingMode) {
            if (uiState.readingMode == ReadingMode.WEBTOON_VERTICAL) {
                snapshotFlow {
                    val idx = webtoonListState.firstVisibleItemIndex
                    val totalItems = pages.size.coerceAtLeast(1)
                    val firstInfo = webtoonListState.layoutInfo.visibleItemsInfo.firstOrNull()
                    val itemFraction = if (firstInfo != null && firstInfo.size > 0) {
                        (-firstInfo.offset).coerceAtLeast(0).toFloat() / firstInfo.size.toFloat()
                    } else 0f
                    val pct = ((idx + itemFraction) / totalItems.toFloat()).coerceIn(0f, 1f)
                    idx to pct
                }
                    .distinctUntilChanged()
                    .collect { (idx, pct) ->
                        onWebtoonScroll(idx, pct)
                    }
            }
        }

        // Observe Manga HorizontalPager page index
        LaunchedEffect(pagerState, activeChapter.id, uiState.readingMode) {
            if (uiState.readingMode != ReadingMode.WEBTOON_VERTICAL) {
                snapshotFlow { pagerState.currentPage }
                    .distinctUntilChanged()
                    .collect { page ->
                        onPageChanged(page)
                    }
            }
        }

        // MAIN READER CANVAS
        if (uiState.readingMode == ReadingMode.WEBTOON_VERTICAL) {
            var webtoonScale by remember { mutableFloatStateOf(1f) }
            var webtoonOffset by remember { mutableStateOf(Offset.Zero) }
            val transformState = rememberTransformableState { zoomChange, panChange, _ ->
                val nextScale = (webtoonScale * zoomChange).coerceIn(1f, 3f)
                webtoonScale = nextScale
                webtoonOffset = if (nextScale > 1.01f) {
                    Offset(
                        x = (webtoonOffset.x + panChange.x).coerceIn(-400f, 400f),
                        y = (webtoonOffset.y + panChange.y).coerceIn(-400f, 400f)
                    )
                } else {
                    Offset.Zero
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (webtoonScale > 1.01f) Modifier.transformable(transformState)
                        else Modifier
                    )
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onDoubleTap = {
                                if (webtoonScale > 1.05f) {
                                    webtoonScale = 1f
                                    webtoonOffset = Offset.Zero
                                } else {
                                    webtoonScale = 1.85f
                                }
                            },
                            onTap = { onToggleHud() }
                        )
                    },
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    state = webtoonListState,
                    verticalArrangement = Arrangement.spacedBy(0.dp),
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 800.dp)
                        .graphicsLayer {
                            scaleX = webtoonScale
                            scaleY = webtoonScale
                            translationX = webtoonOffset.x
                            translationY = webtoonOffset.y
                        }
                        .testTag("webtoon_vertical_reader")
                ) {
                    itemsIndexed(pages, key = { idx, url -> "${activeChapter.id}_${idx}_$url" }) { idx, pageUrl ->
                        KomaAsyncImage(
                            pathOrUrl = pageUrl,
                            contentDescription = "Page ${idx + 1}",
                            contentScale = ContentScale.FillWidth,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        } else {
            // MANGA MODE (RTL / LTR HorizontalPager with Edge Tap + Pinch Zoom)
            val isRtl = uiState.readingMode == ReadingMode.MANGA_RTL
            HorizontalPager(
                state = pagerState,
                reverseLayout = isRtl,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("manga_horizontal_reader")
            ) { pageIndex ->
                var pageScale by remember(pageIndex, activeChapter.id) { mutableFloatStateOf(1f) }
                var pageOffset by remember(pageIndex, activeChapter.id) { mutableStateOf(Offset.Zero) }
                val transformState = rememberTransformableState { zoomChange, panChange, _ ->
                    val nextScale = (pageScale * zoomChange).coerceIn(1f, 3.5f)
                    pageScale = nextScale
                    pageOffset = if (nextScale > 1.01f) {
                        Offset(
                            x = (pageOffset.x + panChange.x).coerceIn(-500f, 500f),
                            y = (pageOffset.y + panChange.y).coerceIn(-500f, 500f)
                        )
                    } else {
                        Offset.Zero
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (pageScale > 1.01f) Modifier.transformable(transformState)
                            else Modifier
                        )
                        .pointerInput(pageIndex, isRtl) {
                            detectTapGestures(
                                onDoubleTap = {
                                    if (pageScale > 1.05f) {
                                        pageScale = 1f
                                        pageOffset = Offset.Zero
                                    } else {
                                        pageScale = 2f
                                    }
                                },
                                onTap = { tapOffset ->
                                    val width = size.width.toFloat().coerceAtLeast(1f)
                                    val xRatio = tapOffset.x / width
                                    when {
                                        xRatio < 0.25f -> {
                                            // Left edge tap
                                            val target = if (isRtl) pageIndex + 1 else pageIndex - 1
                                            if (target in 0..pages.lastIndex) {
                                                scope.launch { pagerState.animateScrollToPage(target) }
                                            }
                                        }
                                        xRatio > 0.75f -> {
                                            // Right edge tap
                                            val target = if (isRtl) pageIndex - 1 else pageIndex + 1
                                            if (target in 0..pages.lastIndex) {
                                                scope.launch { pagerState.animateScrollToPage(target) }
                                            }
                                        }
                                        else -> onToggleHud()
                                    }
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    val contentScale = when (uiState.scaleMode) {
                        ScaleMode.FIT_WIDTH -> ContentScale.FillWidth
                        ScaleMode.FIT_HEIGHT -> ContentScale.Fit
                    }
                    KomaAsyncImage(
                        pathOrUrl = pages[pageIndex],
                        contentDescription = "Page ${pageIndex + 1}",
                        contentScale = contentScale,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = pageScale
                                scaleY = pageScale
                                translationX = pageOffset.x
                                translationY = pageOffset.y
                            }
                    )
                }
            }
        }

        // Subtle Always-On Corner Page Counter (when enabled & HUD hidden)
        if (uiState.showPageOverlay && !uiState.showHud) {
            Text(
                text = "${uiState.currentPage + 1} / ${pages.size}",
                style = MaterialTheme.typography.labelSmall,
                color = InkWhite.copy(alpha = 0.85f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(14.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.Black.copy(alpha = 0.72f))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }

        // FLOATING TOP BAR
        AnimatedVisibility(
            visible = uiState.showHud,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.88f))
                    .border(0.5.dp, HairlineBorder)
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("reader_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Exit reader",
                        tint = InkWhite
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = uiState.series?.title.orEmpty(),
                        style = MaterialTheme.typography.titleSmall,
                        color = InkWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Ch. ${activeChapter.displayNumber} • ${uiState.readingMode.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (uiState.readingMode == ReadingMode.WEBTOON_VERTICAL) CyanAccent else CrimsonAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = { onOpenSettingsSheet(true) },
                    modifier = Modifier.testTag("reader_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = "Reader settings",
                        tint = InkWhite
                    )
                }
            }
        }

        // FLOATING BOTTOM BAR
        AnimatedVisibility(
            visible = uiState.showHud,
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            var chapterDropdownOpen by remember { mutableStateOf(false) }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.90f))
                    .border(0.5.dp, HairlineBorder)
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                // Page Scrubber Slider
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${uiState.currentPage + 1}",
                        style = MaterialTheme.typography.labelMedium,
                        color = InkWhite,
                        modifier = Modifier.width(30.dp)
                    )
                    Slider(
                        value = uiState.currentPage.toFloat(),
                        onValueChange = { newVal ->
                            val target = newVal.toInt().coerceIn(0, pages.lastIndex)
                            scope.launch {
                                if (uiState.readingMode == ReadingMode.WEBTOON_VERTICAL) {
                                    webtoonListState.scrollToItem(target)
                                } else {
                                    pagerState.scrollToPage(target)
                                }
                            }
                            onPageChanged(target)
                        },
                        valueRange = 0f..pages.lastIndex.coerceAtLeast(1).toFloat(),
                        steps = (pages.size - 2).coerceAtLeast(0),
                        colors = SliderDefaults.colors(
                            thumbColor = CrimsonAccent,
                            activeTrackColor = CrimsonAccent,
                            inactiveTrackColor = ElevatedSurface
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("reader_page_slider")
                    )
                    Text(
                        text = "${pages.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MutedSilver,
                        modifier = Modifier.width(30.dp)
                    )
                }

                // Prev Chapter + Chapter Selector Dropdown + Next Chapter
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onPrevChapter,
                        enabled = uiState.hasPrevChapter,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(VoidSurface)
                            .testTag("reader_prev_chapter")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Previous chapter",
                            tint = if (uiState.hasPrevChapter) InkWhite else MutedSilver.copy(alpha = 0.35f)
                        )
                    }

                    Box {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(VoidSurface)
                                .border(1.dp, HairlineBorder, RoundedCornerShape(10.dp))
                                .clickable { chapterDropdownOpen = true }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                                .testTag("reader_chapter_dropdown"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Ch. ${activeChapter.displayNumber}: ${activeChapter.title}",
                                style = MaterialTheme.typography.labelLarge,
                                color = InkWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 190.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.Filled.ArrowDropDown, contentDescription = null, tint = MutedSilver)
                        }

                        DropdownMenu(
                            expanded = chapterDropdownOpen,
                            onDismissRequest = { chapterDropdownOpen = false },
                            containerColor = ElevatedSurface
                        ) {
                            uiState.chapters.forEach { ch ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "Ch. ${ch.displayNumber} — ${ch.title}",
                                            color = if (ch.id == activeChapter.id) CrimsonAccent else InkWhite,
                                            fontWeight = if (ch.id == activeChapter.id) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    onClick = {
                                        chapterDropdownOpen = false
                                        onSelectChapter(ch.id)
                                    }
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onNextChapter,
                        enabled = uiState.hasNextChapter,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(VoidSurface)
                            .testTag("reader_next_chapter")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Next chapter",
                            tint = if (uiState.hasNextChapter) InkWhite else MutedSilver.copy(alpha = 0.35f)
                        )
                    }
                }
            }
        }
    }

    // READER SETTINGS BOTTOM SHEET
    if (uiState.showSettingsSheet) {
        ModalBottomSheet(
            onDismissRequest = { onOpenSettingsSheet(false) },
            containerColor = ModalSurface,
            contentColor = InkWhite
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
            ) {
                Text(
                    text = "Reader Engine Settings",
                    style = MaterialTheme.typography.headlineSmall,
                    color = InkWhite
                )
                Spacer(modifier = Modifier.height(14.dp))

                Text("Reading Mode", style = MaterialTheme.typography.labelMedium, color = MutedSilver)
                Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReadingMode.entries.forEach { mode ->
                        val selected = uiState.readingMode == mode
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) CrimsonAccent.copy(alpha = 0.16f) else VoidSurface)
                                .border(
                                    1.dp,
                                    if (selected) CrimsonAccent else HairlineBorder,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable { onSelectReadingMode(mode) }
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                .testTag("mode_option_${mode.name.lowercase()}"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(mode.label, style = MaterialTheme.typography.titleSmall, color = InkWhite)
                                Text(mode.subtitle, style = MaterialTheme.typography.bodySmall, color = MutedSilver)
                            }
                            if (selected) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(CrimsonAccent)
                                )
                            }
                        }
                    }
                }

                if (uiState.readingMode != ReadingMode.WEBTOON_VERTICAL) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Page Scaling (Manga)", style = MaterialTheme.typography.labelMedium, color = MutedSilver)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ScaleMode.entries.forEach { scale ->
                            FilterChip(
                                selected = uiState.scaleMode == scale,
                                onClick = { onSelectScaleMode(scale) },
                                label = { Text(scale.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CrimsonAccent,
                                    selectedLabelColor = InkWhite,
                                    containerColor = VoidSurface,
                                    labelColor = MutedSilver
                                )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Page Counter Corner Pill", style = MaterialTheme.typography.titleSmall, color = InkWhite)
                        Text("Show subtle page index while reading", style = MaterialTheme.typography.bodySmall, color = MutedSilver)
                    }
                    Switch(
                        checked = uiState.showPageOverlay,
                        onCheckedChange = onTogglePageOverlay,
                        colors = SwitchDefaults.colors(checkedThumbColor = InkWhite, checkedTrackColor = CrimsonAccent)
                    )
                }
            }
        }
    }
}
