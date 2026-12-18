package com.example.ui.screens.workspace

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.local.ProductionTaskEntity
import com.example.data.local.StoryboardSceneEntity
import com.example.data.local.VideoProjectEntity
import com.example.data.model.ProductionStage
import com.example.domain.ScriptMetrics
import com.example.ui.components.AiActionButton
import com.example.ui.components.NoticeBanner
import com.example.ui.components.StatusBadge
import com.example.ui.components.StudioCard

@Composable
fun StoryboardTab(
    project: VideoProjectEntity,
    scenes: List<StoryboardSceneEntity>,
    activeScriptText: String,
    aiBusyKey: String?,
    onCancelAi: () -> Unit,
    onGenerate: () -> Unit,
    onSaveScene: (StoryboardSceneEntity) -> Unit,
    onDeleteScene: (Long) -> Unit,
    onMoveScene: (Long, Int) -> Unit,
    onRegenerateScene: (StoryboardSceneEntity) -> Unit,
    onExportMd: () -> Unit
) {
    var editingScene by remember { mutableStateOf<StoryboardSceneEntity?>(null) }
    var showAddScene by remember { mutableStateOf(false) }
    val totalSeconds = scenes.sumOf { it.estimatedSeconds }
    val acquiredCount = scenes.count { it.isAssetAcquired }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            NoticeBanner(
                message = "Visual suggestions only — CreatorForge does not generate or fetch video footage/images. Check off each asset once you source it for editing on PC."
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AiActionButton(
                    label = if (scenes.isEmpty()) "Generate storyboard" else "Regenerate all",
                    isLoading = aiBusyKey == "storyboard",
                    enabled = activeScriptText.isNotBlank(),
                    onClick = onGenerate,
                    onCancel = onCancelAi,
                    testTag = "generate_storyboard_button"
                )
                OutlinedButton(onClick = { showAddScene = true }) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Scene")
                }
                if (scenes.isNotEmpty()) {
                    IconButton(onClick = onExportMd) {
                        Icon(Icons.Outlined.Download, contentDescription = "Export storyboard markdown")
                    }
                }
            }
            if (scenes.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    "${scenes.size} scenes • Est. ~${ScriptMetrics.formatDuration(totalSeconds)} • Assets sourced: $acquiredCount/${scenes.size}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        itemsIndexed(scenes, key = { _, sc -> sc.id }) { index, scene ->
            StudioCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusBadge(
                        label = "SCENE ${scene.sceneNumber} • ~${scene.estimatedSeconds}s",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = { onMoveScene(scene.id, -1) }, enabled = index > 0) {
                        Icon(Icons.Outlined.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { onMoveScene(scene.id, 1) }, enabled = index < scenes.lastIndex) {
                        Icon(Icons.Outlined.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { onRegenerateScene(scene) }, enabled = aiBusyKey == null) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "Regenerate scene", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { editingScene = scene }) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Edit scene", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { onDeleteScene(scene.id) }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete scene", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                    }
                }
                if (scene.purpose.isNotBlank()) {
                    Text(scene.purpose, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                }
                if (scene.narrationExcerpt.isNotBlank()) {
                    Text("Narration: \"${scene.narrationExcerpt}\"", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(4.dp))
                Text("Suggested visual: ${scene.visualContent}", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Type: ${scene.assetType}  •  Motion: ${scene.cameraMotion.ifBlank { "Static" }}  •  Transition: ${scene.transition}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (scene.onScreenText.isNotBlank()) {
                    Text("On-screen text: ${scene.onScreenText}", style = MaterialTheme.typography.bodySmall)
                }
                if (scene.audioSuggestion.isNotBlank()) {
                    Text("Audio / SFX: ${scene.audioSuggestion}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
                    Checkbox(
                        checked = scene.isAssetAcquired,
                        onCheckedChange = { onSaveScene(scene.copy(isAssetAcquired = it)) }
                    )
                    Text(
                        if (scene.isAssetAcquired) "Visual asset acquired" else "Suggested only — not yet sourced",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }

    editingScene?.let { sc ->
        EditSceneDialog(
            scene = sc,
            onSave = { onSaveScene(it); editingScene = null },
            onDismiss = { editingScene = null }
        )
    }

    if (showAddScene) {
        EditSceneDialog(
            scene = StoryboardSceneEntity(projectId = project.id, sceneNumber = scenes.size + 1),
            onSave = { onSaveScene(it); showAddScene = false },
            onDismiss = { showAddScene = false }
        )
    }
}

@Composable
private fun EditSceneDialog(
    scene: StoryboardSceneEntity,
    onSave: (StoryboardSceneEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var purpose by remember { mutableStateOf(scene.purpose) }
    var excerpt by remember { mutableStateOf(scene.narrationExcerpt) }
    var visual by remember { mutableStateOf(scene.visualContent) }
    var assetType by remember { mutableStateOf(scene.assetType) }
    var text by remember { mutableStateOf(scene.onScreenText) }
    var motion by remember { mutableStateOf(scene.cameraMotion) }
    var transition by remember { mutableStateOf(scene.transition) }
    var audio by remember { mutableStateOf(scene.audioSuggestion) }
    var secs by remember { mutableIntStateOf(scene.estimatedSeconds) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Scene ${scene.sceneNumber}") },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.height(340.dp)) {
                item { OutlinedTextField(value = purpose, onValueChange = { purpose = it }, label = { Text("Purpose") }, singleLine = true) }
                item { OutlinedTextField(value = excerpt, onValueChange = { excerpt = it }, label = { Text("Narration excerpt") }, minLines = 2) }
                item { OutlinedTextField(value = visual, onValueChange = { visual = it }, label = { Text("Suggested visual") }, minLines = 2) }
                item { OutlinedTextField(value = assetType, onValueChange = { assetType = it }, label = { Text("Asset type") }, singleLine = true) }
                item { OutlinedTextField(value = text, onValueChange = { text = it }, label = { Text("On-screen text") }, singleLine = true) }
                item { OutlinedTextField(value = motion, onValueChange = { motion = it }, label = { Text("Camera / motion") }, singleLine = true) }
                item { OutlinedTextField(value = transition, onValueChange = { transition = it }, label = { Text("Transition") }, singleLine = true) }
                item { OutlinedTextField(value = audio, onValueChange = { audio = it }, label = { Text("Audio / SFX") }, singleLine = true) }
                item {
                    OutlinedTextField(
                        value = secs.toString(),
                        onValueChange = { secs = it.toIntOrNull()?.coerceIn(1, 300) ?: secs },
                        label = { Text("Duration (seconds)") },
                        singleLine = true
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    scene.copy(
                        purpose = purpose.trim(),
                        narrationExcerpt = excerpt.trim(),
                        visualContent = visual.trim(),
                        assetType = assetType.trim(),
                        onScreenText = text.trim(),
                        cameraMotion = motion.trim(),
                        transition = transition.trim(),
                        audioSuggestion = audio.trim(),
                        estimatedSeconds = secs
                    )
                )
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun ProductionTab(
    project: VideoProjectEntity,
    tasks: List<ProductionTaskEntity>,
    onUpdateProject: (VideoProjectEntity) -> Unit,
    onGenerateChecklist: () -> Unit,
    onSaveTask: (ProductionTaskEntity) -> Unit,
    onDeleteTask: (Long) -> Unit
) {
    var newTaskTitle by remember { mutableStateOf("") }
    var newTaskStage by remember { mutableStateOf(ProductionStage.EDITING) }

    val doneCount = tasks.count { it.isCompleted }
    val progress = if (tasks.isEmpty()) 0f else doneCount.toFloat() / tasks.size.toFloat()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            StudioCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Production progress", style = MaterialTheme.typography.titleLarge)
                    StatusBadge(label = "$doneCount / ${tasks.size}")
                }
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().height(6.dp),
                    color = MaterialTheme.colorScheme.secondary,
                    trackColor = MaterialTheme.colorScheme.outlineVariant
                )
                if (tasks.isEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Button(onClick = onGenerateChecklist, modifier = Modifier.fillMaxWidth()) {
                        Text("Create checklist from storyboard (Local, 0 AI quota)")
                    }
                }
            }
        }

        item {
            StudioCard {
                Text("Add custom task", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = newTaskTitle,
                    onValueChange = { newTaskTitle = it },
                    label = { Text("Task title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        onSaveTask(
                            ProductionTaskEntity(
                                projectId = project.id,
                                stage = newTaskStage.name,
                                title = newTaskTitle.trim(),
                                sortOrder = tasks.size
                            )
                        )
                        newTaskTitle = ""
                    },
                    enabled = newTaskTitle.isNotBlank()
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add task")
                }
            }
        }

        ProductionStage.entries.forEach { stage ->
            val group = tasks.filter { it.stage == stage.name }
            if (group.isNotEmpty()) {
                item(key = "stage_${stage.name}") {
                    StudioCard {
                        Text(stage.label, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(4.dp))
                        group.forEach { task ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = task.isCompleted,
                                    onCheckedChange = { onSaveTask(task.copy(isCompleted = it)) }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(task.title, style = MaterialTheme.typography.bodyMedium)
                                    if (task.notes.isNotBlank()) {
                                        Text(task.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                IconButton(onClick = { onDeleteTask(task.id) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete task", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
