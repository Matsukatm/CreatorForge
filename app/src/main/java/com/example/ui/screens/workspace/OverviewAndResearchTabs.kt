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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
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
import com.example.data.local.ChannelProfileEntity
import com.example.data.local.JsonListCodec
import com.example.data.local.ResearchBriefEntity
import com.example.data.local.ResearchSource
import com.example.data.local.VideoProjectEntity
import com.example.data.model.ProjectStatus
import com.example.data.model.WorkspaceTab
import com.example.domain.ProjectExporter
import com.example.ui.WorkspaceData
import com.example.ui.components.AiActionButton
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.NoticeBanner
import com.example.ui.components.StatusBadge
import com.example.ui.components.StudioCard
import java.util.UUID

@Composable
fun OverviewTab(
    project: VideoProjectEntity,
    profile: ChannelProfileEntity,
    data: WorkspaceData,
    onUpdateProject: (VideoProjectEntity) -> Unit,
    onDeleteProject: (Long) -> Unit,
    onJumpToTab: (WorkspaceTab) -> Unit,
    onExportZip: () -> Unit
) {
    var title by remember(project.id) { mutableStateOf(project.title) }
    var summary by remember(project.id) { mutableStateOf(project.summary) }
    var pillar by remember(project.id) { mutableStateOf(project.pillar) }
    var duration by remember(project.id) { mutableIntStateOf(project.targetDurationMinutes) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val pillars = remember(profile.contentPillars) { profile.pillarsList().ifEmpty { listOf("Science") } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (project.isSample) {
            item {
                NoticeBanner(
                    message = "Sample Project — provided only to demonstrate the CreatorForge workflow. Verify any dates or figures before recording.",
                    isWarning = true
                )
            }
        }

        item {
            StudioCard {
                Text("Project details", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = summary,
                    onValueChange = { summary = it },
                    label = { Text("Summary / core premise") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Text("Content pillar", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pillars.forEach { p ->
                        FilterChip(selected = pillar == p, onClick = { pillar = p }, label = { Text(p) })
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text("Target duration", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(2, 3, 5, 7).forEach { m ->
                        FilterChip(selected = duration == m, onClick = { duration = m }, label = { Text("$m min") })
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text("Workflow status", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ProjectStatus.entries.forEach { st ->
                        FilterChip(
                            selected = project.status == st.name,
                            onClick = { onUpdateProject(project.copy(status = st.name)) },
                            label = { Text(st.label) }
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        onUpdateProject(
                            project.copy(
                                title = title.trim().ifBlank { project.title },
                                summary = summary.trim(),
                                pillar = pillar,
                                targetDurationMinutes = duration
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Save details")
                }
            }
        }

        item {
            StudioCard {
                Text("Pipeline progress", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                val completedTasks = data.tasks.count { it.isCompleted }
                val stageRows = listOf(
                    Triple("Research Brief", data.research?.isApproved == true, WorkspaceTab.RESEARCH),
                    Triple("Creative Development", data.creative?.isApproved == true, WorkspaceTab.CREATIVE),
                    Triple("Narration Script (${data.scripts.size})", data.scripts.any { it.isApproved }, WorkspaceTab.SCRIPT),
                    Triple("Storyboard (${data.scenes.size} scenes)", data.scenes.isNotEmpty(), WorkspaceTab.STORYBOARD),
                    Triple("Production ($completedTasks/${data.tasks.size})", data.tasks.isNotEmpty() && completedTasks == data.tasks.size, WorkspaceTab.PRODUCTION),
                    Triple("YouTube Package", data.publishing != null, WorkspaceTab.PUBLISH),
                    Triple("Repurposed (${data.repurposed.size})", data.repurposed.isNotEmpty(), WorkspaceTab.REPURPOSE)
                )
                stageRows.forEach { (label, done, tab) ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = if (done) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(label, style = MaterialTheme.typography.bodyMedium)
                        }
                        TextButton(onClick = { onJumpToTab(tab) }) {
                            Text("Open")
                        }
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onExportZip, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.FolderZip, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Export ZIP")
                }
                OutlinedButton(
                    onClick = { onUpdateProject(project.copy(isArchived = !project.isArchived)) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.Archive, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (project.isArchived) "Unarchive" else "Archive")
                }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = { showDeleteConfirm = true },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Delete project")
            }
        }
    }

    if (showDeleteConfirm) {
        ConfirmActionDialog(
            title = "Delete project?",
            message = "Permanently remove \"${project.title}\" and all connected stages?",
            onConfirm = { onDeleteProject(project.id); showDeleteConfirm = false },
            onDismiss = { showDeleteConfirm = false }
        )
    }
}

@Composable
fun ResearchTab(
    project: VideoProjectEntity,
    brief: ResearchBriefEntity?,
    aiBusyKey: String?,
    onCancelAi: () -> Unit,
    onGenerate: () -> Unit,
    onSave: (ResearchBriefEntity) -> Unit,
    onCopied: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var background by remember { mutableStateOf(brief?.background.orEmpty()) }
    var keyQuestions by remember { mutableStateOf(brief?.keyQuestions.orEmpty()) }
    var relevantContext by remember { mutableStateOf(brief?.relevantContext.orEmpty()) }
    var importantClaims by remember { mutableStateOf(brief?.importantClaims.orEmpty()) }
    var counterpoints by remember { mutableStateOf(brief?.counterpoints.orEmpty()) }
    var storyAngles by remember { mutableStateOf(brief?.storyAngles.orEmpty()) }
    var interpretationNote by remember { mutableStateOf(brief?.interpretationNote.orEmpty()) }
    var userNotes by remember { mutableStateOf(brief?.userNotes.orEmpty()) }
    var isApproved by remember { mutableStateOf(brief?.isApproved == true) }
    var sources by remember { mutableStateOf(JsonListCodec.decodeSources(brief?.sourcesJson.orEmpty())) }
    var showAddSource by remember { mutableStateOf(false) }

    LaunchedEffect(brief?.updatedAt) {
        background = brief?.background.orEmpty()
        keyQuestions = brief?.keyQuestions.orEmpty()
        relevantContext = brief?.relevantContext.orEmpty()
        importantClaims = brief?.importantClaims.orEmpty()
        counterpoints = brief?.counterpoints.orEmpty()
        storyAngles = brief?.storyAngles.orEmpty()
        interpretationNote = brief?.interpretationNote.orEmpty()
        userNotes = brief?.userNotes.orEmpty()
        isApproved = brief?.isApproved == true
        sources = JsonListCodec.decodeSources(brief?.sourcesJson.orEmpty())
    }

    fun currentEntity(): ResearchBriefEntity = ResearchBriefEntity(
        projectId = project.id,
        background = background,
        keyQuestions = keyQuestions,
        relevantContext = relevantContext,
        importantClaims = importantClaims,
        counterpoints = counterpoints,
        storyAngles = storyAngles,
        interpretationNote = interpretationNote,
        sourcesJson = JsonListCodec.encodeSources(sources),
        userNotes = userNotes,
        isLiveWebResearched = brief?.isLiveWebResearched == true,
        isApproved = isApproved
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            NoticeBanner(
                message = "Live web search is unavailable in this prototype. AI generates a preliminary research plan only — never treat it as verified evidence. Add and review real primary sources below.",
                isWarning = true
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AiActionButton(
                    label = if (brief == null) "Generate research plan" else "Regenerate plan",
                    isLoading = aiBusyKey == "research",
                    onClick = onGenerate,
                    onCancel = onCancelAi,
                    testTag = "generate_research_button"
                )
                IconButton(onClick = {
                    clipboard.setText(AnnotatedString(ProjectExporter.formatResearchMarkdown(project.title, currentEntity())))
                    onCopied("Copied research brief markdown.")
                }) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy research brief")
                }
            }
        }

        item {
            StudioCard {
                OutlinedTextField(value = background, onValueChange = { background = it }, label = { Text("Background context") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = keyQuestions, onValueChange = { keyQuestions = it }, label = { Text("Key questions to answer") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = relevantContext, onValueChange = { relevantContext = it }, label = { Text("Kenya / Africa / global context") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = importantClaims, onValueChange = { importantClaims = it }, label = { Text("Important claims requiring verification") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = counterpoints, onValueChange = { counterpoints = it }, label = { Text("Counterpoints & nuance") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = storyAngles, onValueChange = { storyAngles = it }, label = { Text("Story angles") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = interpretationNote, onValueChange = { interpretationNote = it }, label = { Text("AI interpretation & assumptions") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = userNotes, onValueChange = { userNotes = it }, label = { Text("Your personal research notes") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Approve research for scripting", style = MaterialTheme.typography.titleSmall)
                    Switch(checked = isApproved, onCheckedChange = { isApproved = it })
                }
                Spacer(Modifier.height(10.dp))
                Button(onClick = { onSave(currentEntity()) }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Save research brief")
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Sources (${sources.size})", style = MaterialTheme.typography.titleLarge)
                OutlinedButton(onClick = { showAddSource = true }) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add source")
                }
            }
        }

        items(sources, key = { it.id }) { source ->
            StudioCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = source.isReviewed,
                        onCheckedChange = { checked ->
                            sources = sources.map { if (it.id == source.id) it.copy(isReviewed = checked, verificationStatus = if (checked) "Reviewed" else "Unverified") else it }
                            onSave(currentEntity())
                        }
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(source.title, style = MaterialTheme.typography.titleSmall)
                        if (source.url.isNotBlank()) {
                            Text(source.url, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        if (source.claimSupported.isNotBlank()) {
                            Text("Supports: ${source.claimSupported}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.height(4.dp))
                        StatusBadge(
                            label = if (source.isReviewed) "Reviewed" else source.verificationStatus,
                            containerColor = if (source.isReviewed) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = if (source.isReviewed) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                    IconButton(onClick = {
                        sources = sources.filterNot { it.id == source.id }
                        onSave(currentEntity())
                    }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove source", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }

    if (showAddSource) {
        AddSourceDialog(
            onAdd = { title, url, claim ->
                sources = sources + ResearchSource(
                    id = UUID.randomUUID().toString(),
                    title = title,
                    url = url,
                    claimSupported = claim,
                    verificationStatus = "Needs Verification",
                    isReviewed = false
                )
                onSave(currentEntity())
                showAddSource = false
            },
            onDismiss = { showAddSource = false }
        )
    }
}

@Composable
private fun AddSourceDialog(
    onAdd: (title: String, url: String, claim: String) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var claim by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Verified Source") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Source title / publication") }, singleLine = true)
                OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("URL (optional)") }, singleLine = true)
                OutlinedTextField(value = claim, onValueChange = { claim = it }, label = { Text("Claim supported") }, minLines = 2)
            }
        },
        confirmButton = {
            Button(
                onClick = { onAdd(title.trim(), url.trim(), claim.trim()) },
                enabled = title.isNotBlank()
            ) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
