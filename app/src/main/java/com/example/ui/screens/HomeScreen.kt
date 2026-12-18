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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.MovieCreation
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ChannelProfileEntity
import com.example.data.local.IdeaEntity
import com.example.data.local.VideoProjectEntity
import com.example.data.model.ProjectStatus
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.StudioCard
import com.example.ui.components.formatShortDate

@Composable
fun HomeScreen(
    profile: ChannelProfileEntity,
    projects: List<VideoProjectEntity>,
    ideas: List<IdeaEntity>,
    onStartVideo: () -> Unit,
    onOpenProject: (Long) -> Unit,
    onViewAllProjects: () -> Unit,
    onOpenIdeas: () -> Unit,
    onLoadSample: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeProjects = projects.filter { !it.isArchived }
    val mostRecent = activeProjects.firstOrNull()
    val draftIdeas = ideas.filter { !it.isArchived && it.status != "CONVERTED" }

    val researchingCount = activeProjects.count { it.status == ProjectStatus.RESEARCHING.name }
    val scriptingCount = activeProjects.count { it.status == ProjectStatus.SCRIPTING.name }
    val productionCount = activeProjects.count {
        it.status == ProjectStatus.STORYBOARDING.name || it.status == ProjectStatus.IN_PRODUCTION.name
    }
    val readyCount = activeProjects.count { it.status == ProjectStatus.READY_TO_PUBLISH.name }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = if (profile.channelName.isNotBlank()) profile.channelName else "CreatorForge",
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Your ideas. Your stories. Your production studio.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onStartVideo,
                    modifier = Modifier.weight(1f).testTag("home_start_video_button")
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Start a video")
                }
                OutlinedButton(
                    onClick = onOpenIdeas,
                    modifier = Modifier.testTag("home_idea_lab_button")
                ) {
                    Icon(Icons.Outlined.Lightbulb, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Ideas")
                }
            }
        }

        if (mostRecent != null) {
            item {
                val status = ProjectStatus.fromName(mostRecent.status)
                val progress = ((status.stepIndex + 1).toFloat() / ProjectStatus.entries.size.toFloat()).coerceIn(0f, 1f)
                StudioCard(
                    onClick = { onOpenProject(mostRecent.id) },
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                    modifier = Modifier.testTag("home_continue_project_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusBadge(
                            label = "CONTINUE EDITING",
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        StatusBadge(label = status.label.uppercase())
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = mostRecent.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (mostRecent.summary.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = mostRecent.summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth().height(5.dp),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.outlineVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${mostRecent.pillar} • ~${mostRecent.targetDurationMinutes}m • Edited ${formatShortDate(mostRecent.updatedAt)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Icon(
                            imageVector = Icons.Outlined.PlayArrow,
                            contentDescription = "Resume project",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Honest work-in-progress counts derived strictly from local Room data
        item {
            SectionHeader(
                title = "Work in progress",
                subtitle = "Live local project counts — no external analytics"
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StageCountTile("Research", researchingCount, Modifier.weight(1f))
                StageCountTile("Script", scriptingCount, Modifier.weight(1f))
                StageCountTile("Produce", productionCount, Modifier.weight(1f))
                StageCountTile("Ready", readyCount, Modifier.weight(1f))
            }
        }

        item {
            SectionHeader(
                title = "Recent projects",
                trailing = if (activeProjects.isNotEmpty()) {
                    {
                        TextButton(onClick = onViewAllProjects) {
                            Text("View all")
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    }
                } else null
            )
        }

        if (activeProjects.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Outlined.MovieCreation,
                    title = "Your studio is ready",
                    description = "Start a video project from scratch, capture ideas in Idea Lab, or load a clearly labelled sample project to explore the workflow.",
                    primaryActionLabel = "Start a video",
                    onPrimaryAction = onStartVideo,
                    secondaryActionLabel = "Load sample project",
                    onSecondaryAction = onLoadSample
                )
            }
        } else {
            items(activeProjects.take(4), key = { it.id }) { project ->
                val st = ProjectStatus.fromName(project.status)
                StudioCard(onClick = { onOpenProject(project.id) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = project.title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        StatusBadge(label = st.label)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${project.pillar} • ~${project.targetDurationMinutes}m • Updated ${formatShortDate(project.updatedAt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            SectionHeader(
                title = "Saved ideas",
                subtitle = if (draftIdeas.isEmpty()) "Capture sparks before they slip away" else "${draftIdeas.size} active idea(s)",
                trailing = {
                    TextButton(onClick = onOpenIdeas) {
                        Text("Idea Lab")
                    }
                }
            )
        }

        if (draftIdeas.isEmpty()) {
            item {
                StudioCard {
                    Text(
                        text = "No unstarted ideas yet. Head to Create → Idea Lab to jot down a title manually or brainstorm with Gemini.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(draftIdeas.take(3), key = { "idea_${it.id}" }) { idea ->
                StudioCard(onClick = onOpenIdeas) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = idea.title,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        StatusBadge(label = idea.pillar)
                    }
                    if (idea.description.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = idea.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(8.dp)) }
    }
}

@Composable
private fun StageCountTile(label: String, count: Int, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.headlineSmall,
                color = if (count > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}
