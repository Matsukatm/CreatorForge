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
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.LibraryBooks
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.IdeaEntity
import com.example.data.local.RepurposedItemEntity
import com.example.data.local.ResearchBriefEntity
import com.example.data.local.ScriptRevisionEntity
import com.example.data.local.StoryboardSceneEntity
import com.example.data.local.VideoProjectEntity
import com.example.data.model.WorkspaceTab
import com.example.domain.ProjectExporter
import com.example.domain.ScriptMetrics
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.StatusBadge
import com.example.ui.components.StudioCard

private data class LibraryEntry(
    val key: String,
    val type: String,
    val title: String,
    val subtitle: String,
    val bodyPreview: String,
    val copyText: String,
    val pillar: String,
    val status: String,
    val projectId: Long? = null,
    val targetTab: WorkspaceTab = WorkspaceTab.OVERVIEW
)

@Composable
fun LibraryScreen(
    projects: List<VideoProjectEntity>,
    ideas: List<IdeaEntity>,
    researchBriefs: List<ResearchBriefEntity>,
    scripts: List<ScriptRevisionEntity>,
    scenes: List<StoryboardSceneEntity>,
    repurposedItems: List<RepurposedItemEntity>,
    onOpenProject: (Long, WorkspaceTab) -> Unit,
    onCopied: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboardManager.current
    var query by remember { mutableStateOf("") }
    var typeFilter by remember { mutableStateOf("All") }

    val projectMap = remember(projects) { projects.associateBy { it.id } }

    val entries = remember(projectMap, ideas, researchBriefs, scripts, scenes, repurposedItems) {
        val list = mutableListOf<LibraryEntry>()
        ideas.filter { !it.isArchived }.forEach { idea ->
            list += LibraryEntry(
                key = "idea_${idea.id}",
                type = "Idea",
                title = idea.title,
                subtitle = "${idea.pillar} • ${idea.status}",
                bodyPreview = idea.description.ifBlank { idea.hookIdeas },
                copyText = buildString {
                    appendLine(idea.title)
                    if (idea.description.isNotBlank()) appendLine(idea.description)
                    if (idea.hookIdeas.isNotBlank()) appendLine("\nHooks:\n${idea.hookIdeas}")
                },
                pillar = idea.pillar,
                status = idea.status,
                projectId = idea.linkedProjectId,
                targetTab = WorkspaceTab.OVERVIEW
            )
        }
        researchBriefs.forEach { brief ->
            val p = projectMap[brief.projectId] ?: return@forEach
            list += LibraryEntry(
                key = "research_${brief.projectId}",
                type = "Research",
                title = "Research: ${p.title}",
                subtitle = "${p.pillar} • ${if (brief.isApproved) "Approved" else "Draft"}",
                bodyPreview = brief.background.ifBlank { brief.keyQuestions },
                copyText = ProjectExporter.formatResearchMarkdown(p.title, brief),
                pillar = p.pillar,
                status = if (brief.isApproved) "Approved" else "Draft",
                projectId = p.id,
                targetTab = WorkspaceTab.RESEARCH
            )
        }
        scripts.forEach { rev ->
            val p = projectMap[rev.projectId] ?: return@forEach
            val words = ScriptMetrics.countWords(rev.content)
            list += LibraryEntry(
                key = "script_${rev.id}",
                type = "Script",
                title = "${p.title} (${rev.versionLabel})",
                subtitle = "${p.pillar} • $words words • ~${ScriptMetrics.formatDuration(ScriptMetrics.estimateDurationSeconds(words))}",
                bodyPreview = rev.hook.ifBlank { rev.content },
                copyText = ProjectExporter.formatScriptTxt(p.title, rev),
                pillar = p.pillar,
                status = if (rev.isApproved) "Approved" else "Draft",
                projectId = p.id,
                targetTab = WorkspaceTab.SCRIPT
            )
        }
        scenes.groupBy { it.projectId }.forEach { (pid, sceneList) ->
            val p = projectMap[pid] ?: return@forEach
            list += LibraryEntry(
                key = "sb_$pid",
                type = "Storyboard",
                title = "Storyboard: ${p.title}",
                subtitle = "${sceneList.size} scenes • ~${ScriptMetrics.formatDuration(sceneList.sumOf { it.estimatedSeconds })}",
                bodyPreview = sceneList.firstOrNull()?.visualContent.orEmpty(),
                copyText = ProjectExporter.formatStoryboardMarkdown(p.title, sceneList),
                pillar = p.pillar,
                status = "Storyboard",
                projectId = p.id,
                targetTab = WorkspaceTab.STORYBOARD
            )
        }
        repurposedItems.forEach { item ->
            val p = projectMap[item.projectId] ?: return@forEach
            list += LibraryEntry(
                key = "rep_${item.id}",
                type = "Repurposed",
                title = item.title,
                subtitle = "${item.type} • From: ${p.title}",
                bodyPreview = item.hook.ifBlank { item.body },
                copyText = buildString {
                    appendLine(item.title)
                    if (item.hook.isNotBlank()) appendLine("Hook: ${item.hook}")
                    if (item.body.isNotBlank()) appendLine(item.body)
                    if (item.ending.isNotBlank()) appendLine("Ending: ${item.ending}")
                },
                pillar = p.pillar,
                status = item.type,
                projectId = p.id,
                targetTab = WorkspaceTab.REPURPOSE
            )
        }
        list
    }

    val filtered = remember(entries, query, typeFilter) {
        entries.filter { e ->
            val typeOk = typeFilter == "All" || e.type == typeFilter
            val queryOk = query.isBlank() ||
                e.title.contains(query, ignoreCase = true) ||
                e.bodyPreview.contains(query, ignoreCase = true) ||
                e.pillar.contains(query, ignoreCase = true)
            typeOk && queryOk
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Library", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                "Browse, search, and copy saved ideas, research, scripts, storyboards, and Shorts.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search library by title, pillar, or text") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("library_search_input")
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("All", "Idea", "Research", "Script", "Storyboard", "Repurposed").forEach { t ->
                    FilterChip(
                        selected = typeFilter == t,
                        onClick = { typeFilter = t },
                        label = { Text(t) }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Outlined.LibraryBooks,
                    title = "Library is empty",
                    description = "As you save ideas, research briefs, scripts, storyboards, and repurposed clips, they appear here for quick search and copy."
                )
            }
        } else {
            items(filtered, key = { it.key }) { entry ->
                StudioCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusBadge(
                                    label = entry.type,
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                StatusBadge(label = entry.pillar)
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = entry.title,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = entry.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = {
                            clipboard.setText(AnnotatedString(entry.copyText))
                            onCopied("Copied ${entry.type.lowercase()} to clipboard.")
                        }) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy item", modifier = Modifier.size(20.dp))
                        }
                        if (entry.projectId != null) {
                            IconButton(onClick = { onOpenProject(entry.projectId, entry.targetTab) }) {
                                Icon(Icons.Outlined.OpenInNew, contentDescription = "Open in project", modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                    if (entry.bodyPreview.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = entry.bodyPreview,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
