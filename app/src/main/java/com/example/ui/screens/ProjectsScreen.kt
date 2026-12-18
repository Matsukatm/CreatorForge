package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.VideoProjectEntity
import com.example.data.model.ProjectStatus
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.StatusBadge
import com.example.ui.components.StudioCard
import com.example.ui.components.formatShortDate

@Composable
fun ProjectsScreen(
    projects: List<VideoProjectEntity>,
    onOpenProject: (Long) -> Unit,
    onCreateNew: () -> Unit,
    onDuplicateProject: (Long) -> Unit,
    onUpdateProject: (VideoProjectEntity) -> Unit,
    onDeleteProject: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf<String?>(null) }
    var showArchived by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<VideoProjectEntity?>(null) }

    val filtered = remember(projects, query, statusFilter, showArchived) {
        projects.filter { p ->
            val archiveMatch = if (showArchived) p.isArchived else !p.isArchived
            val statusMatch = statusFilter == null || p.status == statusFilter
            val queryMatch = query.isBlank() ||
                p.title.contains(query, ignoreCase = true) ||
                p.summary.contains(query, ignoreCase = true) ||
                p.pillar.contains(query, ignoreCase = true)
            archiveMatch && statusMatch && queryMatch
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = "Projects",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search projects by title, topic, or pillar") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("projects_search_input")
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = statusFilter == null && !showArchived,
                        onClick = { statusFilter = null; showArchived = false },
                        label = { Text("All active") }
                    )
                    FilterChip(
                        selected = showArchived,
                        onClick = { showArchived = !showArchived; statusFilter = null },
                        label = { Text("Archived") }
                    )
                    ProjectStatus.entries.forEach { st ->
                        FilterChip(
                            selected = statusFilter == st.name && !showArchived,
                            onClick = {
                                showArchived = false
                                statusFilter = if (statusFilter == st.name) null else st.name
                            },
                            label = { Text(st.label) }
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Outlined.FolderOpen,
                        title = if (showArchived) "No archived projects" else "No matching projects",
                        description = if (projects.isEmpty()) {
                            "Create your first video project to organize research, scripts, storyboards, and publishing assets in one place."
                        } else {
                            "Try clearing your search or status filter."
                        },
                        primaryActionLabel = if (!showArchived) "New project" else null,
                        onPrimaryAction = if (!showArchived) onCreateNew else null
                    )
                }
            } else {
                items(filtered, key = { it.id }) { project ->
                    ProjectListCard(
                        project = project,
                        onOpen = { onOpenProject(project.id) },
                        onDuplicate = { onDuplicateProject(project.id) },
                        onToggleArchive = { onUpdateProject(project.copy(isArchived = !project.isArchived)) },
                        onDelete = { pendingDelete = project }
                    )
                }
            }
        }

        FloatingActionButton(
            onClick = onCreateNew,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("projects_add_fab")
        ) {
            Icon(Icons.Outlined.Add, contentDescription = "Create new project")
        }
    }

    pendingDelete?.let { target ->
        ConfirmActionDialog(
            title = "Delete project?",
            message = "This permanently removes \"${target.title}\" and all connected research, scripts, storyboard scenes, tasks, and repurposed items.",
            confirmLabel = "Delete",
            onConfirm = {
                onDeleteProject(target.id)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null }
        )
    }
}

@Composable
private fun ProjectListCard(
    project: VideoProjectEntity,
    onOpen: () -> Unit,
    onDuplicate: () -> Unit,
    onToggleArchive: () -> Unit,
    onDelete: () -> Unit
) {
    val status = ProjectStatus.fromName(project.status)
    val progress = ((status.stepIndex + 1).toFloat() / ProjectStatus.entries.size.toFloat()).coerceIn(0f, 1f)
    var menuExpanded by remember { mutableStateOf(false) }

    StudioCard(onClick = onOpen) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = project.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusBadge(
                        label = status.label,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    StatusBadge(label = project.pillar)
                    if (project.isSample) {
                        StatusBadge(
                            label = "Sample",
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            }
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(Icons.Outlined.MoreVert, contentDescription = "Project actions")
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    DropdownMenuItem(
                        text = { Text("Duplicate") },
                        leadingIcon = { Icon(Icons.Outlined.ContentCopy, contentDescription = null) },
                        onClick = { menuExpanded = false; onDuplicate() }
                    )
                    DropdownMenuItem(
                        text = { Text(if (project.isArchived) "Unarchive" else "Archive") },
                        leadingIcon = {
                            Icon(
                                if (project.isArchived) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                                contentDescription = null
                            )
                        },
                        onClick = { menuExpanded = false; onToggleArchive() }
                    )
                    DropdownMenuItem(
                        text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                        leadingIcon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                        onClick = { menuExpanded = false; onDelete() }
                    )
                }
            }
        }
        if (project.summary.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = project.summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.height(10.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxWidth().height(4.dp),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.outlineVariant
        )
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Target ~${project.targetDurationMinutes} min",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Edited ${formatShortDate(project.updatedAt)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
