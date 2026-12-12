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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.SavedCloudUrl
import com.example.domain.model.Series
import com.example.domain.model.SeriesStatus
import com.example.domain.model.SeriesType
import com.example.ui.components.KomaAsyncImage
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.ElevatedSurface
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.InkWhite
import com.example.ui.theme.ModalSurface
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.SubtleDim
import com.example.ui.theme.VoidSurface
import com.example.ui.viewmodel.UploadWorkflowTab
import com.example.ui.viewmodel.UploaderUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddContentSheet(
    state: UploaderUiState,
    seriesList: List<Series>,
    savedCloudUrls: List<SavedCloudUrl>,
    onDismiss: () -> Unit,
    onSelectTab: (UploadWorkflowTab) -> Unit,
    onExtractArchive: (Uri) -> Unit,
    onStageImages: (List<Uri>) -> Unit,
    onPrependFrontImage: (Uri) -> Unit,
    onImportFromCloudUrl: (String) -> Unit,
    onSaveCloudUrl: (String) -> Unit,
    onDeleteCloudUrl: (String) -> Unit,
    onMovePage: (Int, Int) -> Unit,
    onRemovePage: (Int) -> Unit,
    onClearPages: () -> Unit,
    onCreateSeries: (
        title: String,
        type: SeriesType,
        status: SeriesStatus,
        synopsis: String,
        tagsRaw: String,
        coverUri: Uri?,
        coverUrlInput: String?
    ) -> Unit,
    onUploadChapter: (
        seriesId: String,
        chapterNumber: String,
        chapterTitle: String,
        setFirstPageAsCover: Boolean
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // Create Series form state
    var seriesTitle by remember { mutableStateOf("") }
    var seriesType by remember { mutableStateOf(SeriesType.MANGA) }
    var seriesStatus by remember { mutableStateOf(SeriesStatus.READING) }
    var seriesTags by remember { mutableStateOf("") }
    var seriesSynopsis by remember { mutableStateOf("") }
    var coverUri by remember { mutableStateOf<Uri?>(null) }
    var coverUrlInput by remember { mutableStateOf("") }

    // Upload Chapter form state
    var selectedSeriesId by remember(state.preselectedSeriesId, seriesList) {
        mutableStateOf(state.preselectedSeriesId ?: seriesList.firstOrNull()?.id.orEmpty())
    }
    var chapterNumber by remember { mutableStateOf("1") }
    var chapterTitle by remember { mutableStateOf("") }
    var seriesDropdownExpanded by remember { mutableStateOf(false) }
    var showCloudUrlBox by remember { mutableStateOf(false) }
    var cloudUrlInput by remember { mutableStateOf("") }
    var setFirstPageAsCover by remember { mutableStateOf(false) }

    LaunchedEffect(state.preselectedSeriesId) {
        state.preselectedSeriesId?.let { selectedSeriesId = it }
    }

    val coverPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) coverUri = uri }

    val frontPagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) onPrependFrontImage(uri) }

    val multiImagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 100)
    ) { uris -> if (uris.isNotEmpty()) onStageImages(uris) }

    val archivePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) onExtractArchive(uri) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ModalSurface,
        contentColor = InkWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Add to KomaVault",
                    style = MaterialTheme.typography.headlineSmall,
                    color = InkWhite
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = MutedSilver)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Workflow Switcher
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(VoidSurface)
                    .border(1.dp, HairlineBorder, RoundedCornerShape(12.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                UploadWorkflowTab.entries.forEach { tab ->
                    val selected = state.activeTab == tab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (selected) CrimsonAccent else Color.Transparent)
                            .clickable { onSelectTab(tab) }
                            .padding(vertical = 10.dp)
                            .testTag("upload_tab_${tab.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) InkWhite else MutedSilver
                        )
                    }
                }
            }

            state.errorMessage?.let { err ->
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(AmberWarn.copy(alpha = 0.14f))
                        .border(1.dp, AmberWarn.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                        .padding(10.dp)
                ) {
                    Text(text = err, style = MaterialTheme.typography.bodySmall, color = AmberWarn)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (state.activeTab == UploadWorkflowTab.CREATE_SERIES) {
                // Cover Picker + Title
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .width(96.dp)
                            .aspectRatio(3f / 4f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(VoidSurface)
                            .border(1.dp, HairlineBorder, RoundedCornerShape(12.dp))
                            .clickable {
                                coverPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                            .testTag("pick_cover_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (coverUri != null) {
                            KomaAsyncImage(
                                pathOrUrl = coverUri.toString(),
                                contentDescription = "Selected cover",
                                modifier = Modifier.fillMaxSize()
                            )
                        } else if (coverUrlInput.trim().startsWith("http")) {
                            KomaAsyncImage(
                                pathOrUrl = coverUrlInput.trim(),
                                contentDescription = "Cloud cover preview",
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Filled.Image, contentDescription = null, tint = MutedSilver)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("Front Image", style = MaterialTheme.typography.labelSmall, color = MutedSilver)
                            }
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        OutlinedTextField(
                            value = seriesTitle,
                            onValueChange = { seriesTitle = it },
                            label = { Text("Series Title") },
                            singleLine = true,
                            colors = komaTextFieldColors(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("series_title_input")
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Format", style = MaterialTheme.typography.labelMedium, color = MutedSilver)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SeriesType.entries.forEach { t ->
                                FilterChip(
                                    selected = seriesType == t,
                                    onClick = { seriesType = t },
                                    label = { Text(t.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = if (t == SeriesType.MANHWA) CyanAccent else CrimsonAccent,
                                        selectedLabelColor = if (t == SeriesType.MANHWA) Color.Black else InkWhite,
                                        containerColor = VoidSurface,
                                        labelColor = MutedSilver
                                    ),
                                    modifier = Modifier.testTag("type_chip_${t.name.lowercase()}")
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text("Reading Status", style = MaterialTheme.typography.labelMedium, color = MutedSilver)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SeriesStatus.entries.forEach { st ->
                        FilterChip(
                            selected = seriesStatus == st,
                            onClick = { seriesStatus = st },
                            label = { Text(st.label, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElevatedSurface,
                                selectedLabelColor = InkWhite,
                                containerColor = VoidSurface,
                                labelColor = MutedSilver
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = coverUrlInput,
                    onValueChange = {
                        coverUrlInput = it
                        if (it.isNotBlank()) coverUri = null
                    },
                    label = { Text("Or Cover Cloud URL (optional)") },
                    placeholder = { Text("https://... (Drive, Dropbox, CDN, S3)", color = SubtleDim) },
                    leadingIcon = { Icon(Icons.Filled.Link, contentDescription = null, tint = MutedSilver) },
                    singleLine = true,
                    colors = komaTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cover_cloud_url_input")
                )

                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = seriesTags,
                    onValueChange = { seriesTags = it },
                    label = { Text("Tags (comma-separated)") },
                    placeholder = { Text("Action, Cyberpunk, Seinen", color = SubtleDim) },
                    singleLine = true,
                    colors = komaTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = seriesSynopsis,
                    onValueChange = { seriesSynopsis = it },
                    label = { Text("Synopsis (optional)") },
                    minLines = 2,
                    maxLines = 4,
                    colors = komaTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(18.dp))
                Button(
                    onClick = {
                        onCreateSeries(
                            seriesTitle,
                            seriesType,
                            seriesStatus,
                            seriesSynopsis,
                            seriesTags,
                            coverUri,
                            coverUrlInput.takeIf { it.isNotBlank() }
                        )
                    },
                    enabled = !state.isSubmitting,
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonAccent, contentColor = InkWhite),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("submit_create_series")
                ) {
                    if (state.isSubmitting) {
                        CircularProgressIndicator(color = InkWhite, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                    } else {
                        Text("Create Series in Vault", style = MaterialTheme.typography.labelLarge)
                    }
                }
            } else {
                // WORKFLOW 2: UPLOAD CHAPTER TO SERIES
                val selectedSeries = seriesList.find { it.id == selectedSeriesId }
                ExposedDropdownMenuBox(
                    expanded = seriesDropdownExpanded,
                    onExpandedChange = { seriesDropdownExpanded = it }
                ) {
                    OutlinedTextField(
                        value = selectedSeries?.title ?: "Select Series",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Target Series") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = seriesDropdownExpanded) },
                        colors = komaTextFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = seriesDropdownExpanded,
                        onDismissRequest = { seriesDropdownExpanded = false },
                        containerColor = ElevatedSurface
                    ) {
                        seriesList.forEach { s ->
                            DropdownMenuItem(
                                text = { Text("${s.title} (${s.type.label})", color = InkWhite) },
                                onClick = {
                                    selectedSeriesId = s.id
                                    seriesDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = chapterNumber,
                        onValueChange = { chapterNumber = it },
                        label = { Text("Ch. #") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        colors = komaTextFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .width(100.dp)
                            .testTag("chapter_number_input")
                    )
                    OutlinedTextField(
                        value = chapterTitle,
                        onValueChange = { chapterTitle = it },
                        label = { Text("Chapter Title (optional)") },
                        singleLine = true,
                        colors = komaTextFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chapter_title_input")
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Import Pages (Auto Natural-Sorted)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MutedSilver
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            multiImagePickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = InkWhite),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("pick_images_button")
                    ) {
                        Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Images", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = {
                            archivePickerLauncher.launch(
                                arrayOf(
                                    "application/pdf",
                                    "application/zip",
                                    "application/x-cbz",
                                    "application/vnd.comicbook+zip",
                                    "application/octet-stream",
                                    "*/*"
                                )
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CyanAccent),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("pick_cbz_button")
                    ) {
                        Icon(Icons.Filled.FolderZip, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("PDF/CBZ", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = { showCloudUrlBox = !showCloudUrlBox },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = if (showCloudUrlBox) CrimsonAccent else InkWhite
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("toggle_cloud_url_button")
                    ) {
                        Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Cloud URL", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        frontPagePickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = InkWhite),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .testTag("add_front_image_button")
                ) {
                    Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("+ Add Front Image (Page 1)", style = MaterialTheme.typography.labelLarge)
                }

                if (showCloudUrlBox) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(VoidSurface)
                            .border(1.dp, HairlineBorder, RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Fetch PDF, CBZ/ZIP, or Images from any Cloud",
                            style = MaterialTheme.typography.labelMedium,
                            color = CyanAccent
                        )
                        OutlinedTextField(
                            value = cloudUrlInput,
                            onValueChange = { cloudUrlInput = it },
                            placeholder = {
                                Text(
                                    "Paste .pdf, .cbz/.zip, .json, or image URLs (one per line)",
                                    color = SubtleDim
                                )
                            },
                            minLines = 2,
                            maxLines = 5,
                            colors = komaTextFieldColors(),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("cloud_chapter_url_input")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onSaveCloudUrl(cloudUrlInput) },
                                enabled = cloudUrlInput.trim().startsWith("http"),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = InkWhite),
                                modifier = Modifier
                                    .height(44.dp)
                                    .testTag("save_cloud_url_button")
                            ) {
                                Icon(Icons.Filled.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Save")
                            }

                            Button(
                                onClick = { onImportFromCloudUrl(cloudUrlInput) },
                                enabled = !state.isExtracting && cloudUrlInput.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(containerColor = CyanAccent, contentColor = Color.Black),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .testTag("fetch_cloud_url_button")
                            ) {
                                Text("Fetch & Sort Pages", fontWeight = FontWeight.Bold)
                            }
                        }

                        if (savedCloudUrls.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Saved URLs (kept until deleted)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedSilver
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                savedCloudUrls.forEach { saved ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(ElevatedSurface)
                                            .border(0.75.dp, HairlineBorder, RoundedCornerShape(8.dp))
                                            .clickable {
                                                cloudUrlInput = saved.url
                                                onImportFromCloudUrl(saved.url)
                                            }
                                            .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = saved.label,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = InkWhite,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = saved.url,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MutedSilver,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        IconButton(
                                            onClick = { onDeleteCloudUrl(saved.id) },
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.DeleteOutline,
                                                contentDescription = "Delete saved URL",
                                                tint = CrimsonAccent,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (state.isExtracting) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(color = CyanAccent, modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Extracting & sorting pages…", style = MaterialTheme.typography.bodyMedium, color = CyanAccent)
                    }
                }

                if (state.stagedPages.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Page Order Preview (${state.stagedPages.size} pages)",
                            style = MaterialTheme.typography.titleSmall,
                            color = InkWhite
                        )
                        Text(
                            text = "Clear",
                            style = MaterialTheme.typography.labelMedium,
                            color = CrimsonAccent,
                            modifier = Modifier.clickable(onClick = onClearPages)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))

                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp)
                    ) {
                        itemsIndexed(state.stagedPages, key = { _, p -> p.id }) { index, page ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(3f / 4f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(VoidSurface)
                                    .border(1.dp, HairlineBorder, RoundedCornerShape(10.dp))
                            ) {
                                KomaAsyncImage(
                                    pathOrUrl = page.localPath,
                                    contentDescription = page.fileName,
                                    modifier = Modifier.fillMaxSize()
                                )

                                // Page Number Badge
                                Text(
                                    text = String.format("%02d", index + 1),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = InkWhite,
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(4.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color.Black.copy(alpha = 0.78f))
                                        .padding(horizontal = 5.dp, vertical = 2.dp)
                                )

                                // Remove button
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.78f))
                                        .clickable { onRemovePage(index) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Filled.Close,
                                        contentDescription = "Remove page",
                                        tint = InkWhite,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }

                                // Reorder Left / Right Controls + Filename
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .background(Color.Black.copy(alpha = 0.80f))
                                        .padding(horizontal = 2.dp, vertical = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                        contentDescription = "Move earlier",
                                        tint = if (index > 0) InkWhite else SubtleDim,
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clickable(enabled = index > 0) {
                                                onMovePage(index, index - 1)
                                            }
                                    )
                                    Text(
                                        text = page.fileName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MutedSilver,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = "Move later",
                                        tint = if (index < state.stagedPages.lastIndex) InkWhite else SubtleDim,
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clickable(enabled = index < state.stagedPages.lastIndex) {
                                                onMovePage(index, index + 1)
                                            }
                                    )
                                }
                            }
                        }
                    }
                }

                if (state.stagedPages.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(VoidSurface)
                            .clickable { setFirstPageAsCover = !setFirstPageAsCover }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Also set Page 1 as Series Front Cover",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkWhite
                        )
                        androidx.compose.material3.Switch(
                            checked = setFirstPageAsCover,
                            onCheckedChange = { setFirstPageAsCover = it },
                            colors = androidx.compose.material3.SwitchDefaults.colors(
                                checkedThumbColor = InkWhite,
                                checkedTrackColor = CrimsonAccent
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = { onUploadChapter(selectedSeriesId, chapterNumber, chapterTitle, setFirstPageAsCover) },
                    enabled = !state.isSubmitting && !state.isExtracting && state.stagedPages.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonAccent, contentColor = InkWhite),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("submit_upload_chapter")
                ) {
                    if (state.isSubmitting) {
                        CircularProgressIndicator(color = InkWhite, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                    } else {
                        Text(
                            text = "Upload Chapter (${state.stagedPages.size} pages)",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun komaTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = CrimsonAccent,
    unfocusedBorderColor = HairlineBorder,
    focusedContainerColor = VoidSurface,
    unfocusedContainerColor = VoidSurface,
    focusedTextColor = InkWhite,
    unfocusedTextColor = InkWhite,
    focusedLabelColor = CrimsonAccent,
    unfocusedLabelColor = MutedSilver
)
