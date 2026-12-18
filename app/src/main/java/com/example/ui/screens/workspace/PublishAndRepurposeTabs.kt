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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.example.data.local.ChecklistItem
import com.example.data.local.JsonListCodec
import com.example.data.local.PublishingPackageEntity
import com.example.data.local.RepurposedItemEntity
import com.example.data.local.VideoProjectEntity
import com.example.data.model.RepurposeType
import com.example.ui.components.AiActionButton
import com.example.ui.components.NoticeBanner
import com.example.ui.components.StatusBadge
import com.example.ui.components.StudioCard
import java.util.UUID

@Composable
fun PublishTab(
    project: VideoProjectEntity,
    pkg: PublishingPackageEntity?,
    activeScriptText: String,
    aiBusyKey: String?,
    onCancelAi: () -> Unit,
    onGenerate: () -> Unit,
    onSave: (PublishingPackageEntity) -> Unit,
    onCopied: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var titleOptions by remember { mutableStateOf(pkg?.titleOptions.orEmpty()) }
    var description by remember { mutableStateOf(pkg?.description.orEmpty()) }
    var keywords by remember { mutableStateOf(pkg?.keywords.orEmpty()) }
    var hashtags by remember { mutableStateOf(pkg?.hashtags.orEmpty()) }
    var thumbnailConcepts by remember { mutableStateOf(pkg?.thumbnailConcepts.orEmpty()) }
    var thumbnailText by remember { mutableStateOf(pkg?.thumbnailText.orEmpty()) }
    var pinnedComment by remember { mutableStateOf(pkg?.pinnedComment.orEmpty()) }
    var checklist by remember {
        mutableStateOf(
            JsonListCodec.decodeChecklist(pkg?.publishingChecklistJson.orEmpty()).ifEmpty {
                listOf(
                    ChecklistItem(UUID.randomUUID().toString(), "Double-check facts, numbers, and names against sources"),
                    ChecklistItem(UUID.randomUUID().toString(), "Upload 1080p MP4 and custom thumbnail"),
                    ChecklistItem(UUID.randomUUID().toString(), "Review auto-captions / upload corrected SRT"),
                    ChecklistItem(UUID.randomUUID().toString(), "Add end screen, cards, and accurate description")
                )
            }
        )
    }

    LaunchedEffect(pkg?.updatedAt) {
        if (pkg != null) {
            titleOptions = pkg.titleOptions
            description = pkg.description
            keywords = pkg.keywords
            hashtags = pkg.hashtags
            thumbnailConcepts = pkg.thumbnailConcepts
            thumbnailText = pkg.thumbnailText
            pinnedComment = pkg.pinnedComment
            val decoded = JsonListCodec.decodeChecklist(pkg.publishingChecklistJson)
            if (decoded.isNotEmpty()) checklist = decoded
        }
    }

    fun current() = PublishingPackageEntity(
        projectId = project.id,
        titleOptions = titleOptions,
        description = description,
        keywords = keywords,
        hashtags = hashtags,
        thumbnailConcepts = thumbnailConcepts,
        thumbnailText = thumbnailText,
        publishingChecklistJson = JsonListCodec.encodeChecklist(checklist),
        pinnedComment = pinnedComment
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            NoticeBanner(
                message = "Titles and tags are editorial suggestions only — they cannot guarantee rankings, views, or virality. Keep claims faithful to the video."
            )
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AiActionButton(
                    label = if (pkg == null) "Generate publishing package" else "Regenerate package",
                    isLoading = aiBusyKey == "publishing",
                    onClick = onGenerate,
                    onCancel = onCancelAi,
                    testTag = "generate_publishing_button"
                )
                IconButton(onClick = {
                    val summary = "TITLES:\n$titleOptions\n\nDESCRIPTION:\n$description\n\nKEYWORDS:\n$keywords\n\nHASHTAGS:\n$hashtags\n\nTHUMBNAIL TEXT:\n$thumbnailText\n\nPINNED COMMENT:\n$pinnedComment"
                    clipboard.setText(AnnotatedString(summary))
                    onCopied("Copied publishing package.")
                }) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy publishing package")
                }
            }
        }
        item {
            StudioCard {
                OutlinedTextField(value = titleOptions, onValueChange = { titleOptions = it }, label = { Text("Title options (one per line)") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Video description") }, minLines = 4, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = keywords, onValueChange = { keywords = it }, label = { Text("Keywords") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = hashtags, onValueChange = { hashtags = it }, label = { Text("Hashtags") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = thumbnailText, onValueChange = { thumbnailText = it }, label = { Text("Thumbnail text options") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = thumbnailConcepts, onValueChange = { thumbnailConcepts = it }, label = { Text("Thumbnail visual concepts") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = pinnedComment, onValueChange = { pinnedComment = it }, label = { Text("Pinned comment idea") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                Button(onClick = { onSave(current()) }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Save publishing package")
                }
            }
        }
        item {
            StudioCard {
                Text("Publishing checklist", style = MaterialTheme.typography.titleMedium)
                checklist.forEach { item ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = item.isChecked,
                            onCheckedChange = { checked ->
                                checklist = checklist.map { if (it.id == item.id) it.copy(isChecked = checked) else it }
                                onSave(current())
                            }
                        )
                        Text(item.label, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

@Composable
fun RepurposeTab(
    project: VideoProjectEntity,
    items: List<RepurposedItemEntity>,
    activeScriptText: String,
    aiBusyKey: String?,
    onCancelAi: () -> Unit,
    onGenerate: (RepurposeType) -> Unit,
    onSave: (RepurposedItemEntity) -> Unit,
    onDelete: (Long) -> Unit,
    onCopied: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var selectedType by remember { mutableStateOf(RepurposeType.SHORT_SCRIPT) }
    var manualTitle by remember { mutableStateOf("") }
    var manualBody by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            StudioCard(containerColor = MaterialTheme.colorScheme.surfaceVariant) {
                Text("Derive content from script", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RepurposeType.entries.forEach { type ->
                        FilterChip(
                            selected = selectedType == type,
                            onClick = { selectedType = type },
                            label = { Text(type.label) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                AiActionButton(
                    label = "Generate 3 ${selectedType.label}s",
                    isLoading = aiBusyKey == "repurpose_${selectedType.name}",
                    enabled = activeScriptText.isNotBlank(),
                    onClick = { onGenerate(selectedType) },
                    onCancel = onCancelAi,
                    testTag = "generate_repurpose_button"
                )
            }
        }

        item {
            StudioCard {
                Text("Add manually", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(value = manualTitle, onValueChange = { manualTitle = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(value = manualBody, onValueChange = { manualBody = it }, label = { Text("Short script / caption") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        onSave(RepurposedItemEntity(projectId = project.id, type = selectedType.name, title = manualTitle.trim(), body = manualBody.trim()))
                        manualTitle = ""
                        manualBody = ""
                    },
                    enabled = manualTitle.isNotBlank()
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save item")
                }
            }
        }

        items(items, key = { it.id }) { item ->
            StudioCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusBadge(label = RepurposeType.fromName(item.type).label)
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = {
                        val txt = buildString {
                            appendLine(item.title)
                            if (item.hook.isNotBlank()) appendLine("Hook: ${item.hook}")
                            if (item.body.isNotBlank()) appendLine(item.body)
                            if (item.ending.isNotBlank()) appendLine("Ending: ${item.ending}")
                        }
                        clipboard.setText(AnnotatedString(txt))
                        onCopied("Copied ${item.title}.")
                    }) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy item", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { onDelete(item.id) }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete item", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                    }
                }
                Text(item.title, style = MaterialTheme.typography.titleMedium)
                if (item.hook.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text("Hook: ${item.hook}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }
                if (item.body.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(item.body, style = MaterialTheme.typography.bodyMedium)
                }
                if (item.ending.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text("Ending: ${item.ending}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
