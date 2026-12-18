package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.ai.MODEL_FLASH_LITE
import com.example.ai.MODEL_HYDROGEN
import com.example.data.local.ChannelProfileEntity
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.NoticeBanner
import com.example.ui.components.StudioCard

@Composable
fun SettingsScreen(
    profile: ChannelProfileEntity,
    onSaveProfile: (ChannelProfileEntity) -> Unit,
    onToggleDarkMode: (Boolean) -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onClearAllData: () -> Unit,
    modifier: Modifier = Modifier
) {
    var channelName by remember { mutableStateOf(profile.channelName) }
    var positioning by remember { mutableStateOf(profile.positioning) }
    var audience by remember { mutableStateOf(profile.audience) }
    var language by remember { mutableStateOf(profile.language) }
    var contentPillars by remember { mutableStateOf(profile.contentPillars) }
    var storytellingStyles by remember { mutableStateOf(profile.storytellingStyles) }
    var typicalDuration by remember { mutableIntStateOf(profile.typicalDurationMinutes) }
    var formatPreferences by remember { mutableStateOf(profile.formatPreferences) }
    var toneAndVocabulary by remember { mutableStateOf(profile.toneAndVocabulary) }
    var visualStylePreferences by remember { mutableStateOf(profile.visualStylePreferences) }
    var extraInstructions by remember { mutableStateOf(profile.extraInstructions) }
    var defaultModel by remember { mutableStateOf(profile.defaultModel) }
    var showClearConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(profile.updatedAt) {
        channelName = profile.channelName
        positioning = profile.positioning
        audience = profile.audience
        language = profile.language
        contentPillars = profile.contentPillars
        storytellingStyles = profile.storytellingStyles
        typicalDuration = profile.typicalDurationMinutes
        formatPreferences = profile.formatPreferences
        toneAndVocabulary = profile.toneAndVocabulary
        visualStylePreferences = profile.visualStylePreferences
        extraInstructions = profile.extraInstructions
        defaultModel = profile.defaultModel
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Settings & Channel Profile", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                "Stored locally on this device and sent concisely as context for AI tasks.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Appearance
        item {
            StudioCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Dark studio theme", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Optimized for focused long-form writing and editing.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = profile.darkModeEnabled,
                        onCheckedChange = onToggleDarkMode,
                        modifier = Modifier.testTag("settings_dark_mode_switch")
                    )
                }
            }
        }

        // Channel Profile Editor
        item {
            StudioCard {
                Text("Channel Profile", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = channelName,
                    onValueChange = { channelName = it },
                    label = { Text("Channel name (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = positioning,
                    onValueChange = { positioning = it },
                    label = { Text("Channel positioning & description") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = audience,
                    onValueChange = { audience = it },
                    label = { Text("Target audience") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = language,
                    onValueChange = { language = it },
                    label = { Text("Language") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = contentPillars,
                    onValueChange = { contentPillars = it },
                    label = { Text("Content pillars (comma-separated)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = storytellingStyles,
                    onValueChange = { storytellingStyles = it },
                    label = { Text("Preferred storytelling styles") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Text("Typical video duration", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(2, 3, 5, 7).forEach { m ->
                        FilterChip(
                            selected = typicalDuration == m,
                            onClick = { typicalDuration = m },
                            label = { Text("$m min") }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = formatPreferences,
                    onValueChange = { formatPreferences = it },
                    label = { Text("Long-form & Shorts preferences") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = toneAndVocabulary,
                    onValueChange = { toneAndVocabulary = it },
                    label = { Text("Tone & vocabulary preferences") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = visualStylePreferences,
                    onValueChange = { visualStylePreferences = it },
                    label = { Text("Visual style preferences") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = extraInstructions,
                    onValueChange = { extraInstructions = it },
                    label = { Text("Extra instructions for AI") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        onSaveProfile(
                            profile.copy(
                                channelName = channelName.trim(),
                                positioning = positioning.trim(),
                                audience = audience.trim(),
                                language = language.trim().ifBlank { "English" },
                                contentPillars = contentPillars.trim(),
                                storytellingStyles = storytellingStyles.trim(),
                                typicalDurationMinutes = typicalDuration,
                                formatPreferences = formatPreferences.trim(),
                                toneAndVocabulary = toneAndVocabulary.trim(),
                                visualStylePreferences = visualStylePreferences.trim(),
                                extraInstructions = extraInstructions.trim(),
                                defaultModel = defaultModel
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth().testTag("save_channel_profile_button")
                ) {
                    Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Save channel profile")
                }
            }
        }

        // AI Configuration & Usage Guidance
        item {
            StudioCard {
                Text("AI Configuration (Firebase AI Logic)", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                NoticeBanner(
                    message = "Gemini runs through Firebase AI Logic with App Check. No private API key is stored in this app or exported in backups. AI is only called when you tap a Generate action."
                )
                Spacer(Modifier.height(10.dp))
                Text("Preferred model", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = defaultModel == MODEL_HYDROGEN,
                        onClick = { defaultModel = MODEL_HYDROGEN },
                        label = { Text("Hydrogen (Balanced)") }
                    )
                    FilterChip(
                        selected = defaultModel == MODEL_FLASH_LITE,
                        onClick = { defaultModel = MODEL_FLASH_LITE },
                        label = { Text("Flash-Lite (Fast)") }
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Automatic fallback switches to $MODEL_FLASH_LITE only on timeouts, 429 quota limits, or 503 overload. Live web search is not included; always verify factual claims before publishing.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Data Backup & Reset
        item {
            StudioCard {
                Text("Local Data & Backups", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(4.dp))
                Text(
                    "All projects, scripts, storyboards, and settings are stored on this device with Room. Use JSON backup to move data to a PC or restore later.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onExportBackup,
                        modifier = Modifier.weight(1f).testTag("export_backup_button")
                    ) {
                        Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Export JSON")
                    }
                    OutlinedButton(
                        onClick = onImportBackup,
                        modifier = Modifier.weight(1f).testTag("import_backup_button")
                    ) {
                        Icon(Icons.Outlined.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Import JSON")
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { showClearConfirm = true },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth().testTag("clear_all_data_button")
                ) {
                    Icon(Icons.Outlined.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Clear all local data")
                }
            }
        }

        // App Info
        item {
            StudioCard {
                Text("About CreatorForge", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Version ${BuildConfig.VERSION_NAME} • Single-user local-first studio prototype\nNo accounts, ads, subscriptions, or forced cloud sync.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (showClearConfirm) {
        ConfirmActionDialog(
            title = "Clear all local data?",
            message = "This permanently deletes every project, idea, research brief, script, storyboard, task, and resets your channel profile on this device.",
            confirmLabel = "Clear everything",
            onConfirm = {
                onClearAllData()
                showClearConfirm = false
            },
            onDismiss = { showClearConfirm = false }
        )
    }
}
