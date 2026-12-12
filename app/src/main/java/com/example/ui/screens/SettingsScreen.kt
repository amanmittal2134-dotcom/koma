package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.SavedCloudUrl
import com.example.domain.model.SupabaseConfig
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
import com.example.ui.viewmodel.SettingsUiState

@Composable
fun SettingsScreen(
    config: SupabaseConfig,
    savedCloudUrls: List<SavedCloudUrl>,
    settingsState: SettingsUiState,
    onBack: () -> Unit,
    onSaveConfig: (SupabaseConfig) -> Unit,
    onTestConnection: (url: String, anonKey: String) -> Unit,
    onSignInSupabase: (config: SupabaseConfig, email: String, password: String) -> Unit,
    onSyncNow: () -> Unit,
    onSaveCloudUrl: (url: String, label: String?) -> Unit,
    onDeleteCloudUrl: (id: String) -> Unit,
    onClearOfflineCache: () -> Unit
) {
    var enabled by remember(config.isEnabled) { mutableStateOf(config.isEnabled) }
    var url by remember(config.url) { mutableStateOf(config.url) }
    var anonKey by remember(config.anonKey) { mutableStateOf(config.anonKey) }
    var bucketName by remember(config.bucketName) { mutableStateOf(config.bucketName) }
    var email by remember(config.userEmail) { mutableStateOf(config.userEmail) }
    var password by remember { mutableStateOf("") }
    var showSqlHelper by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = AmoledBlack,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(AmoledBlack)
                .padding(innerPadding)
                .windowInsetsPadding(WindowInsets.statusBars)
                .navigationBarsPadding()
        ) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("settings_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = InkWhite
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Vault Settings",
                    style = MaterialTheme.typography.headlineSmall,
                    color = InkWhite
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                settingsState.statusBanner?.let { banner ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(ElevatedSurface)
                            .border(1.dp, CyanAccent.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                            .padding(12.dp)
                    ) {
                        Text(text = banner, style = MaterialTheme.typography.bodySmall, color = CyanAccent)
                    }
                }

                // SUPABASE BACKEND PANEL
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(VoidSurface)
                        .border(1.dp, HairlineBorder, RoundedCornerShape(16.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.CloudQueue, contentDescription = null, tint = CyanAccent)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Supabase Cloud Backend",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = InkWhite
                                )
                                Text(
                                    text = "Auth + Postgres + Storage Bucket",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedSilver
                                )
                            }
                        }
                        Switch(
                            checked = enabled,
                            onCheckedChange = {
                                enabled = it
                                onSaveConfig(
                                    config.copy(
                                        url = url,
                                        anonKey = anonKey,
                                        bucketName = bucketName,
                                        isEnabled = it
                                    )
                                )
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = InkWhite,
                                checkedTrackColor = CrimsonAccent
                            ),
                            modifier = Modifier.testTag("supabase_enable_switch")
                        )
                    }

                    OutlinedTextField(
                        value = url,
                        onValueChange = { url = it },
                        label = { Text("Supabase Project URL") },
                        placeholder = { Text("https://yourproject.supabase.co", color = SubtleDim) },
                        singleLine = true,
                        colors = settingsFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("supabase_url_input")
                    )

                    OutlinedTextField(
                        value = anonKey,
                        onValueChange = { anonKey = it },
                        label = { Text("Supabase Anon Key") },
                        placeholder = { Text("eyJhbGciOiJIUzI1NiIs...", color = SubtleDim) },
                        singleLine = true,
                        colors = settingsFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("supabase_key_input")
                    )

                    OutlinedTextField(
                        value = bucketName,
                        onValueChange = { bucketName = it },
                        label = { Text("Storage Bucket Name") },
                        placeholder = { Text("komavault-pages", color = SubtleDim) },
                        singleLine = true,
                        colors = settingsFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onTestConnection(url, anonKey) },
                            enabled = !settingsState.isTesting,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CyanAccent),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("test_supabase_button")
                        ) {
                            if (settingsState.isTesting) {
                                CircularProgressIndicator(color = CyanAccent, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                            } else {
                                Text("Test")
                            }
                        }

                        Button(
                            onClick = {
                                onSaveConfig(
                                    config.copy(
                                        url = url,
                                        anonKey = anonKey,
                                        bucketName = bucketName,
                                        isEnabled = enabled
                                    )
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonAccent, contentColor = InkWhite),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("save_supabase_button")
                        ) {
                            Text("Save Config")
                        }
                    }

                    // Auth Section
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Optional User Auth (GoTrue)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MutedSilver
                    )
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Account Email") },
                        singleLine = true,
                        colors = settingsFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        colors = settingsFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                onSignInSupabase(
                                    config.copy(url = url, anonKey = anonKey, bucketName = bucketName, isEnabled = enabled),
                                    email,
                                    password
                                )
                            },
                            enabled = !settingsState.isAuthenticating && url.isNotBlank() && anonKey.isNotBlank(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = InkWhite),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                        ) {
                            Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (config.accessToken.isNotBlank()) "Signed In" else "Sign In")
                        }

                        Button(
                            onClick = onSyncNow,
                            enabled = !settingsState.isSyncing && enabled && url.isNotBlank() && anonKey.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldCached, contentColor = AmoledBlack),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("sync_now_button")
                        ) {
                            if (settingsState.isSyncing) {
                                CircularProgressIndicator(color = AmoledBlack, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                            } else {
                                Icon(Icons.Filled.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Sync Now", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Expandable Postgres SQL Schema Helper
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(ElevatedSurface)
                            .clickable { showSqlHelper = !showSqlHelper }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Postgres Schema & Storage Bucket Setup",
                            style = MaterialTheme.typography.labelLarge,
                            color = InkWhite
                        )
                        Icon(
                            imageVector = if (showSqlHelper) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = null,
                            tint = MutedSilver
                        )
                    }

                    AnimatedVisibility(visible = showSqlHelper) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(AmoledBlack)
                                .border(1.dp, HairlineBorder, RoundedCornerShape(10.dp))
                                .padding(12.dp)
                        ) {
                            Text(
                                text = """
                                    CREATE TABLE series (
                                      id TEXT PRIMARY KEY,
                                      title TEXT NOT NULL,
                                      cover_url TEXT,
                                      type TEXT NOT NULL,
                                      status TEXT NOT NULL,
                                      synopsis TEXT,
                                      tags JSONB DEFAULT '[]',
                                      last_read_chapter_id TEXT,
                                      updated_at BIGINT
                                    );
                                    CREATE TABLE chapters (
                                      id TEXT PRIMARY KEY,
                                      series_id TEXT REFERENCES series(id) ON DELETE CASCADE,
                                      chapter_number DOUBLE PRECISION,
                                      title TEXT,
                                      page_urls JSONB DEFAULT '[]',
                                      created_at BIGINT
                                    );
                                    CREATE TABLE reading_progress (
                                      series_id TEXT PRIMARY KEY REFERENCES series(id) ON DELETE CASCADE,
                                      chapter_id TEXT,
                                      current_page INT,
                                      scroll_percentage DOUBLE PRECISION,
                                      is_completed BOOLEAN,
                                      updated_at BIGINT
                                    );
                                """.trimIndent(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedSilver
                            )
                        }
                    }
                }

                // SAVED CLOUD URLS PANEL
                var newUrlText by remember { mutableStateOf("") }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(VoidSurface)
                        .border(1.dp, HairlineBorder, RoundedCornerShape(16.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Link, contentDescription = null, tint = CyanAccent)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Saved Cloud URLs (${savedCloudUrls.size})",
                                style = MaterialTheme.typography.titleMedium,
                                color = InkWhite
                            )
                            Text(
                                text = "Stored permanently until you delete them",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedSilver
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = newUrlText,
                            onValueChange = { newUrlText = it },
                            placeholder = { Text("https://...", color = SubtleDim) },
                            singleLine = true,
                            colors = settingsFieldColors(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                onSaveCloudUrl(newUrlText, null)
                                newUrlText = ""
                            },
                            enabled = newUrlText.trim().startsWith("http"),
                            colors = ButtonDefaults.buttonColors(containerColor = CyanAccent, contentColor = AmoledBlack),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(52.dp)
                        ) {
                            Text("Save", fontWeight = FontWeight.Bold)
                        }
                    }

                    if (savedCloudUrls.isEmpty()) {
                        Text(
                            text = "No cloud URLs saved yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SubtleDim
                        )
                    } else {
                        savedCloudUrls.forEach { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(ElevatedSurface)
                                    .border(0.75.dp, HairlineBorder, RoundedCornerShape(10.dp))
                                    .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = InkWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = item.url,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MutedSilver,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(onClick = { onDeleteCloudUrl(item.id) }) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = "Delete saved URL",
                                        tint = CrimsonAccent
                                    )
                                }
                            }
                        }
                    }
                }

                // OFFLINE STORAGE PANEL
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(VoidSurface)
                        .border(1.dp, HairlineBorder, RoundedCornerShape(16.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Storage, contentDescription = null, tint = EmeraldCached)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Offline Chapter Cache",
                                style = MaterialTheme.typography.titleMedium,
                                color = InkWhite
                            )
                            val mb = String.format("%.2f MB", settingsState.cachedBytes / (1024.0 * 1024.0))
                            Text(
                                text = "${settingsState.cachedChaptersCount} chapters cached locally ($mb)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedSilver
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onClearOfflineCache,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonAccent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .testTag("clear_offline_cache_button")
                    ) {
                        Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Clear Offline Chapter Cache")
                    }
                }
            }
        }
    }
}

@Composable
private fun settingsFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = CyanAccent,
    unfocusedBorderColor = HairlineBorder,
    focusedContainerColor = ElevatedSurface,
    unfocusedContainerColor = ElevatedSurface,
    focusedTextColor = InkWhite,
    unfocusedTextColor = InkWhite,
    focusedLabelColor = CyanAccent,
    unfocusedLabelColor = MutedSilver
)
