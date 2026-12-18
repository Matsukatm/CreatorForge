package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.MovieCreation
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.ChannelProfileEntity
import com.example.data.local.IdeaEntity
import com.example.data.model.IdeaStatus
import com.example.ui.components.AiActionButton
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.StatusBadge
import com.example.ui.components.StudioCard

@Composable
fun CreateScreen(
    profile: ChannelProfileEntity,
    ideas: List<IdeaEntity>,
    aiBusyKey: String?,
    onCancelAi: () -> Unit,
    onCreateProject: (title: String, summary: String, pillar: String, duration: Int) -> Unit,
    onSaveIdea: (IdeaEntity) -> Unit,
    onDeleteIdea: (Long) -> Unit,
    onConvertIdea: (IdeaEntity) -> Unit,
    onGenerateIdeas: (topic: String, pillar: String) -> Unit,
    onDevelopIdea: (IdeaEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val pillars = remember(profile.contentPillars) { profile.pillarsList().ifEmpty { listOf("Science") } }
    var mode by remember { mutableIntStateOf(0) } // 0 = Idea Lab, 1 = New Project

    // New Project form state
    var projectTitle by remember { mutableStateOf("") }
    var projectSummary by remember { mutableStateOf("") }
    var projectPillar by remember(pillars) { mutableStateOf(pillars.first()) }
    var projectDuration by remember(profile.typicalDurationMinutes) { mutableIntStateOf(profile.typicalDurationMinutes) }

    // Idea Lab form state
    var ideaTopic by remember { mutableStateOf("") }
    var ideaPillar by remember(pillars) { mutableStateOf(pillars.first()) }
    var manualIdeaTitle by remember { mutableStateOf("") }
    var manualIdeaDesc by remember { mutableStateOf("") }
    var manualIdeaTags by remember { mutableStateOf("") }
    var showArchivedIdeas by remember { mutableStateOf(false) }
    var editingIdea by remember { mutableStateOf<IdeaEntity?>(null) }
    var deletingIdea by remember { mutableStateOf<IdeaEntity?>(null) }

    val visibleIdeas = remember(ideas, showArchivedIdeas) {
        ideas.filter { if (showArchivedIdeas) it.isArchived else !it.isArchived }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Create Studio",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(10.dp))
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = mode == 0,
                    onClick = { mode = 0 },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                    modifier = Modifier.testTag("create_tab_idealab")
                ) { Text("Idea Lab") }
                SegmentedButton(
                    selected = mode == 1,
                    onClick = { mode = 1 },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                    modifier = Modifier.testTag("create_tab_project")
                ) { Text("New Project") }
            }
        }

        if (mode == 1) {
            item {
                StudioCard {
                    Text("Start a video project", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Create a project directly and move through Research, Creative, Script, Storyboard, Production, and Publishing.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = projectTitle,
                        onValueChange = { projectTitle = it },
                        label = { Text("Working video title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("new_project_title_input")
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = projectSummary,
                        onValueChange = { projectSummary = it },
                        label = { Text("Rough premise or summary") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("new_project_summary_input")
                    )
                    Spacer(Modifier.height(12.dp))
                    Text("Content pillar", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pillars.forEach { p ->
                            FilterChip(
                                selected = projectPillar == p,
                                onClick = { projectPillar = p },
                                label = { Text(p) }
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("Target duration", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(2, 3, 5, 7).forEach { min ->
                            FilterChip(
                                selected = projectDuration == min,
                                onClick = { projectDuration = min },
                                label = { Text("$min min") }
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = {
                            onCreateProject(projectTitle, projectSummary, projectPillar, projectDuration)
                            projectTitle = ""
                            projectSummary = ""
                        },
                        enabled = projectTitle.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().testTag("create_project_submit_button")
                    ) {
                        Icon(Icons.Outlined.MovieCreation, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Create & Open Workspace")
                    }
                }
            }
        } else {
            // Manual Idea Capture
            item {
                StudioCard {
                    Text("Capture idea manually", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = manualIdeaTitle,
                        onValueChange = { manualIdeaTitle = it },
                        label = { Text("Idea title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("manual_idea_title_input")
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = manualIdeaDesc,
                        onValueChange = { manualIdeaDesc = it },
                        label = { Text("Rough description (optional)") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = manualIdeaTags,
                        onValueChange = { manualIdeaTags = it },
                        label = { Text("Tags (comma-separated)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pillars.forEach { p ->
                            FilterChip(selected = ideaPillar == p, onClick = { ideaPillar = p }, label = { Text(p) })
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                onSaveIdea(
                                    IdeaEntity(
                                        title = manualIdeaTitle.trim(),
                                        description = manualIdeaDesc.trim(),
                                        pillar = ideaPillar,
                                        tags = manualIdeaTags.trim()
                                    )
                                )
                                manualIdeaTitle = ""
                                manualIdeaDesc = ""
                                manualIdeaTags = ""
                            },
                            enabled = manualIdeaTitle.isNotBlank(),
                            modifier = Modifier.testTag("save_manual_idea_button")
                        ) {
                            Text("Save idea")
                        }
                    }
                }
            }

            // AI Idea Generator
            item {
                StudioCard(containerColor = MaterialTheme.colorScheme.surfaceVariant) {
                    Text("Brainstorm ideas with AI", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Only calls Gemini when you tap Generate. Uses your channel profile and avoids titles already saved.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = ideaTopic,
                        onValueChange = { ideaTopic = it },
                        label = { Text("Topic or prompt (optional)") },
                        placeholder = { Text("e.g., geothermal energy in Kenya, overlooked inventions") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("ai_idea_topic_input")
                    )
                    Spacer(Modifier.height(10.dp))
                    AiActionButton(
                        label = "Generate 5 ideas ($ideaPillar)",
                        isLoading = aiBusyKey == "idea_gen",
                        onClick = { onGenerateIdeas(ideaTopic, ideaPillar) },
                        onCancel = onCancelAi,
                        testTag = "generate_ideas_button"
                    )
                }
            }

            // Saved Ideas List
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (showArchivedIdeas) "Archived ideas (${visibleIdeas.size})" else "Saved ideas (${visibleIdeas.size})",
                        style = MaterialTheme.typography.titleLarge
                    )
                    FilterChip(
                        selected = showArchivedIdeas,
                        onClick = { showArchivedIdeas = !showArchivedIdeas },
                        label = { Text(if (showArchivedIdeas) "Show active" else "Archived") }
                    )
                }
            }

            if (visibleIdeas.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Outlined.Lightbulb,
                        title = "No ideas here yet",
                        description = "Save a rough title manually or generate a batch of video ideas for $ideaPillar."
                    )
                }
            } else {
                items(visibleIdeas, key = { it.id }) { idea ->
                    val st = IdeaStatus.fromName(idea.status)
                    StudioCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(idea.title, style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(4.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StatusBadge(label = st.label)
                                    StatusBadge(label = idea.pillar)
                                }
                            }
                            IconButton(onClick = { editingIdea = idea }) {
                                Icon(Icons.Outlined.Edit, contentDescription = "Edit idea", modifier = Modifier.size(20.dp))
                            }
                            IconButton(onClick = { onSaveIdea(idea.copy(isArchived = !idea.isArchived)) }) {
                                Icon(Icons.Outlined.Archive, contentDescription = "Archive idea", modifier = Modifier.size(20.dp))
                            }
                            IconButton(onClick = { deletingIdea = idea }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete idea", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                            }
                        }
                        if (idea.description.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(idea.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (idea.tags.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text("Tags: ${idea.tags}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (idea.alternativeAngles.isNotBlank() || idea.hookIdeas.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            if (idea.alternativeAngles.isNotBlank()) {
                                Text("Angles", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                Text(idea.alternativeAngles, style = MaterialTheme.typography.bodySmall)
                            }
                            if (idea.audienceQuestions.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text("Audience Questions", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                Text(idea.audienceQuestions, style = MaterialTheme.typography.bodySmall)
                            }
                            if (idea.hookIdeas.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text("Hook Ideas", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                Text(idea.hookIdeas, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AiActionButton(
                                label = "Angles & hooks",
                                isLoading = aiBusyKey == "idea_dev_${idea.id}",
                                onClick = { onDevelopIdea(idea) },
                                onCancel = onCancelAi,
                                outlined = true,
                                testTag = "develop_idea_${idea.id}"
                            )
                            if (idea.status != "CONVERTED") {
                                OutlinedButton(onClick = { onConvertIdea(idea) }) {
                                    Icon(Icons.Outlined.RocketLaunch, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Start project")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingIdea?.let { target ->
        EditIdeaDialog(
            idea = target,
            onSave = { onSaveIdea(it); editingIdea = null },
            onDismiss = { editingIdea = null }
        )
    }

    deletingIdea?.let { target ->
        ConfirmActionDialog(
            title = "Delete idea?",
            message = "Remove \"${target.title}\" from Idea Lab?",
            onConfirm = { onDeleteIdea(target.id); deletingIdea = null },
            onDismiss = { deletingIdea = null }
        )
    }
}

@Composable
private fun EditIdeaDialog(
    idea: IdeaEntity,
    onSave: (IdeaEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf(idea.title) }
    var desc by remember { mutableStateOf(idea.description) }
    var tags by remember { mutableStateOf(idea.tags) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Idea") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true)
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, minLines = 3)
                OutlinedTextField(value = tags, onValueChange = { tags = it }, label = { Text("Tags") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(idea.copy(title = title.trim(), description = desc.trim(), tags = tags.trim())) },
                enabled = title.isNotBlank()
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
