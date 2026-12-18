package com.example.ui.screens.workspace

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.example.data.local.CreativeBriefEntity
import com.example.data.local.ScriptRevisionEntity
import com.example.data.local.VideoProjectEntity
import com.example.data.model.StorytellingStyle
import com.example.domain.ProjectExporter
import com.example.domain.ScriptMetrics
import com.example.ui.components.AiActionButton
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.NoticeBanner
import com.example.ui.components.StatusBadge
import com.example.ui.components.StudioCard

@Composable
fun CreativeTab(
    project: VideoProjectEntity,
    brief: CreativeBriefEntity?,
    aiBusyKey: String?,
    onCancelAi: () -> Unit,
    onGenerateFull: (StorytellingStyle) -> Unit,
    onRegenerateSection: (StorytellingStyle, String) -> Unit,
    onSave: (CreativeBriefEntity) -> Unit
) {
    var selectedStyle by remember { mutableStateOf(StorytellingStyle.fromName(brief?.storytellingStyle ?: "EXPLANATORY")) }
    var centralAngle by remember { mutableStateOf(brief?.centralAngle.orEmpty()) }
    var intendedAudience by remember { mutableStateOf(brief?.intendedAudience.orEmpty()) }
    var narrativeStructure by remember { mutableStateOf(brief?.narrativeStructure.orEmpty()) }
    var openingHook by remember { mutableStateOf(brief?.openingHook.orEmpty()) }
    var keyQuestions by remember { mutableStateOf(brief?.keyQuestions.orEmpty()) }
    var transitions by remember { mutableStateOf(brief?.transitions.orEmpty()) }
    var conclusion by remember { mutableStateOf(brief?.conclusion.orEmpty()) }
    var isApproved by remember { mutableStateOf(brief?.isApproved == true) }

    LaunchedEffect(brief?.updatedAt) {
        selectedStyle = StorytellingStyle.fromName(brief?.storytellingStyle ?: "EXPLANATORY")
        centralAngle = brief?.centralAngle.orEmpty()
        intendedAudience = brief?.intendedAudience.orEmpty()
        narrativeStructure = brief?.narrativeStructure.orEmpty()
        openingHook = brief?.openingHook.orEmpty()
        keyQuestions = brief?.keyQuestions.orEmpty()
        transitions = brief?.transitions.orEmpty()
        conclusion = brief?.conclusion.orEmpty()
        isApproved = brief?.isApproved == true
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            StudioCard {
                Text("Storytelling approach", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StorytellingStyle.entries.forEach { style ->
                        FilterChip(
                            selected = selectedStyle == style,
                            onClick = { selectedStyle = style },
                            label = { Text(style.label) }
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(selectedStyle.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                AiActionButton(
                    label = if (brief == null) "Generate creative brief" else "Regenerate full brief",
                    isLoading = aiBusyKey == "creative",
                    onClick = { onGenerateFull(selectedStyle) },
                    onCancel = onCancelAi,
                    testTag = "generate_creative_button"
                )
            }
        }

        item {
            StudioCard {
                EditableAiSection("Central angle", centralAngle, { centralAngle = it }, "central angle", aiBusyKey, { onRegenerateSection(selectedStyle, "central angle") }, minLines = 2)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = intendedAudience, onValueChange = { intendedAudience = it }, label = { Text("Intended audience") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                EditableAiSection("Opening hook", openingHook, { openingHook = it }, "opening hook", aiBusyKey, { onRegenerateSection(selectedStyle, "opening hook") }, minLines = 2)
                Spacer(Modifier.height(8.dp))
                EditableAiSection("Narrative structure", narrativeStructure, { narrativeStructure = it }, "narrative structure", aiBusyKey, { onRegenerateSection(selectedStyle, "narrative structure") }, minLines = 4)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = keyQuestions, onValueChange = { keyQuestions = it }, label = { Text("Key questions") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                EditableAiSection("Transitions", transitions, { transitions = it }, "transitions", aiBusyKey, { onRegenerateSection(selectedStyle, "transitions") }, minLines = 2)
                Spacer(Modifier.height(8.dp))
                EditableAiSection("Conclusion", conclusion, { conclusion = it }, "conclusion", aiBusyKey, { onRegenerateSection(selectedStyle, "conclusion") }, minLines = 2)
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Approve creative brief", style = MaterialTheme.typography.titleSmall)
                    Switch(checked = isApproved, onCheckedChange = { isApproved = it })
                }
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        onSave(
                            CreativeBriefEntity(
                                projectId = project.id,
                                centralAngle = centralAngle,
                                intendedAudience = intendedAudience,
                                storytellingStyle = selectedStyle.name,
                                narrativeStructure = narrativeStructure,
                                openingHook = openingHook,
                                keyQuestions = keyQuestions,
                                transitions = transitions,
                                conclusion = conclusion,
                                isApproved = isApproved
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Save creative brief")
                }
            }
        }
    }
}

@Composable
private fun EditableAiSection(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    sectionKey: String,
    aiBusyKey: String?,
    onRegenerate: () -> Unit,
    minLines: Int
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            TextButton(
                onClick = onRegenerate,
                enabled = aiBusyKey == null
            ) {
                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (aiBusyKey == "creative_$sectionKey") "Updating…" else "Redo")
            }
        }
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            minLines = minLines,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun ScriptTab(
    project: VideoProjectEntity,
    revisions: List<ScriptRevisionEntity>,
    aiBusyKey: String?,
    onCancelAi: () -> Unit,
    onGenerateFull: (Int) -> Unit,
    onRewrite: (String, String, (String) -> Unit) -> Unit,
    onSaveNew: (projectId: Long, label: String, hook: String, content: String, targetMin: Int, notes: String, approve: Boolean) -> Unit,
    onUpdate: (ScriptRevisionEntity) -> Unit,
    onApprove: (ScriptRevisionEntity) -> Unit,
    onDelete: (Long) -> Unit,
    onExportTxt: (ScriptRevisionEntity) -> Unit,
    onCopied: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var targetMinutes by remember(project.id) { mutableIntStateOf(project.targetDurationMinutes) }
    var selectedRevId by remember(revisions) { mutableStateOf(revisions.firstOrNull { it.isApproved }?.id ?: revisions.firstOrNull()?.id) }
    val selectedRev = revisions.firstOrNull { it.id == selectedRevId } ?: revisions.firstOrNull()

    var hook by remember(selectedRev?.id) { mutableStateOf(selectedRev?.hook.orEmpty()) }
    var body by remember(selectedRev?.id) { mutableStateOf(selectedRev?.content.orEmpty()) }
    var notes by remember(selectedRev?.id) { mutableStateOf(selectedRev?.notes.orEmpty()) }
    var rewritePreview by remember { mutableStateOf<String?>(null) }
    var customRewrite by remember { mutableStateOf("") }
    var pendingDelete by remember { mutableStateOf<ScriptRevisionEntity?>(null) }

    val wordCount = remember(hook, body) { ScriptMetrics.countWords("$hook $body") }
    val estDuration = remember(wordCount) { ScriptMetrics.formatDuration(ScriptMetrics.estimateDurationSeconds(wordCount)) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            StudioCard(containerColor = MaterialTheme.colorScheme.surfaceVariant) {
                Text("Target duration", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(2, 3, 5, 7).forEach { m ->
                        FilterChip(selected = targetMinutes == m, onClick = { targetMinutes = m }, label = { Text("$m min") })
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AiActionButton(
                        label = "Generate script (~${targetMinutes}m)",
                        isLoading = aiBusyKey == "script_gen",
                        onClick = { onGenerateFull(targetMinutes) },
                        onCancel = onCancelAi,
                        testTag = "generate_script_button"
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Estimates: $wordCount words • ~$estDuration spoken (at ~${ScriptMetrics.DEFAULT_WORDS_PER_MINUTE} wpm, local estimate only).",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        if (revisions.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    revisions.forEach { rev ->
                        FilterChip(
                            selected = selectedRev?.id == rev.id,
                            onClick = { selectedRevId = rev.id },
                            label = { Text(if (rev.isApproved) "★ ${rev.versionLabel}" else rev.versionLabel) }
                        )
                    }
                }
            }
        }

        item {
            StudioCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusBadge(
                        label = if (selectedRev?.isApproved == true) "APPROVED VERSION" else "DRAFT REVISION",
                        containerColor = if (selectedRev?.isApproved == true) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = if (selectedRev?.isApproved == true) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row {
                        if (selectedRev != null) {
                            IconButton(onClick = {
                                clipboard.setText(AnnotatedString(ProjectExporter.formatScriptTxt(project.title, selectedRev.copy(hook = hook, content = body))))
                                onCopied("Copied narration script.")
                            }) {
                                Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy script")
                            }
                            IconButton(onClick = { onExportTxt(selectedRev.copy(hook = hook, content = body)) }) {
                                Icon(Icons.Outlined.Download, contentDescription = "Export script TXT")
                            }
                            IconButton(onClick = { pendingDelete = selectedRev }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete revision", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = hook, onValueChange = { hook = it }, label = { Text("Opening hook") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Narration script") }, minLines = 10, modifier = Modifier.fillMaxWidth().testTag("script_body_input"))
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Revision notes") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            if (selectedRev != null && !selectedRev.isApproved) {
                                onUpdate(selectedRev.copy(hook = hook, content = body, notes = notes, targetDurationMinutes = targetMinutes))
                            } else {
                                onSaveNew(project.id, "v${revisions.size + 1}", hook, body, targetMinutes, notes, false)
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (selectedRev != null && !selectedRev.isApproved) "Save draft" else "Save as new rev")
                    }
                    if (selectedRev != null && !selectedRev.isApproved) {
                        OutlinedButton(onClick = { onApprove(selectedRev.copy(hook = hook, content = body, notes = notes)) }) {
                            Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Approve")
                        }
                    }
                }
            }
        }

        // Quick rewrite tools
        item {
            StudioCard {
                Text("Refine or rewrite draft", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "Tighten pacing" to "Tighten pacing for better retention without dropping factual nuance.",
                        "Simpler language" to "Rewrite using simpler, clearer spoken English.",
                        "3 alt hooks" to "Provide 3 alternative opening hooks based only on this script.",
                        "Stronger ending" to "Rewrite the closing section for a thoughtful, memorable finish."
                    ).forEach { (chipLabel, instruction) ->
                        FilterChip(
                            selected = false,
                            onClick = {
                                if (body.isNotBlank()) {
                                    onRewrite(body, instruction) { rewritePreview = it }
                                }
                            },
                            label = { Text(chipLabel) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = customRewrite,
                    onValueChange = { customRewrite = it },
                    label = { Text("Custom rewrite instruction") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                AiActionButton(
                    label = "Run rewrite",
                    isLoading = aiBusyKey == "script_rewrite",
                    enabled = body.isNotBlank() && customRewrite.isNotBlank(),
                    onClick = { onRewrite(body, customRewrite) { rewritePreview = it } },
                    onCancel = onCancelAi,
                    outlined = true
                )
                rewritePreview?.let { preview ->
                    Spacer(Modifier.height(10.dp))
                    NoticeBanner(message = "AI rewrite preview — saving creates a new revision so your approved script stays intact.")
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(value = preview, onValueChange = { rewritePreview = it }, minLines = 5, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            onSaveNew(project.id, "Rewrite v${revisions.size + 1}", hook, preview, targetMinutes, "Saved from rewrite tool", false)
                            rewritePreview = null
                        }) { Text("Save as new revision") }
                        TextButton(onClick = { rewritePreview = null }) { Text("Discard") }
                    }
                }
            }
        }
    }

    pendingDelete?.let { rev ->
        ConfirmActionDialog(
            title = "Delete revision?",
            message = "Delete \"${rev.versionLabel}\"?",
            onConfirm = { onDelete(rev.id); pendingDelete = null },
            onDismiss = { pendingDelete = null }
        )
    }
}
