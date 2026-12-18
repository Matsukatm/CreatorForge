package com.example.ui.screens.workspace

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.ViewCarousel
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ChannelProfileEntity
import com.example.data.local.CreativeBriefEntity
import com.example.data.local.ProductionTaskEntity
import com.example.data.local.PublishingPackageEntity
import com.example.data.local.RepurposedItemEntity
import com.example.data.local.ResearchBriefEntity
import com.example.data.local.ScriptRevisionEntity
import com.example.data.local.StoryboardSceneEntity
import com.example.data.local.VideoProjectEntity
import com.example.data.model.ProjectStatus
import com.example.data.model.RepurposeType
import com.example.data.model.StorytellingStyle
import com.example.data.model.WorkspaceTab
import com.example.ui.WorkspaceData

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectWorkspaceScreen(
    data: WorkspaceData,
    profile: ChannelProfileEntity,
    activeTab: WorkspaceTab,
    aiBusyKey: String?,
    onBack: () -> Unit,
    onSelectTab: (WorkspaceTab) -> Unit,
    onCancelAi: () -> Unit,
    onUpdateProject: (VideoProjectEntity) -> Unit,
    onDeleteProject: (Long) -> Unit,
    onSaveResearch: (ResearchBriefEntity) -> Unit,
    onGenerateResearch: (VideoProjectEntity) -> Unit,
    onSaveCreative: (CreativeBriefEntity) -> Unit,
    onGenerateCreative: (VideoProjectEntity, StorytellingStyle) -> Unit,
    onRegenerateCreativeSection: (VideoProjectEntity, StorytellingStyle, String) -> Unit,
    onSaveNewScript: (projectId: Long, label: String, hook: String, content: String, targetMin: Int, notes: String, approve: Boolean) -> Unit,
    onUpdateScript: (ScriptRevisionEntity) -> Unit,
    onApproveScript: (Long, ScriptRevisionEntity) -> Unit,
    onDeleteScript: (Long, Long) -> Unit,
    onGenerateScript: (VideoProjectEntity, Int) -> Unit,
    onRewriteScript: (VideoProjectEntity, String, String, (String) -> Unit) -> Unit,
    onGenerateStoryboard: (VideoProjectEntity, String) -> Unit,
    onSaveScene: (StoryboardSceneEntity) -> Unit,
    onDeleteScene: (Long, Long) -> Unit,
    onMoveScene: (Long, Long, Int) -> Unit,
    onRegenerateScene: (VideoProjectEntity, StoryboardSceneEntity) -> Unit,
    onGenerateChecklist: (Long) -> Unit,
    onSaveTask: (ProductionTaskEntity) -> Unit,
    onDeleteTask: (Long, Long) -> Unit,
    onSavePublishing: (PublishingPackageEntity) -> Unit,
    onGeneratePublishing: (VideoProjectEntity, String) -> Unit,
    onGenerateRepurposed: (VideoProjectEntity, String, RepurposeType) -> Unit,
    onSaveRepurposed: (RepurposedItemEntity) -> Unit,
    onDeleteRepurposed: (Long, Long) -> Unit,
    onExportZip: (Long) -> Unit,
    onExportScriptTxt: (VideoProjectEntity, ScriptRevisionEntity) -> Unit,
    onExportResearchMd: (VideoProjectEntity, ResearchBriefEntity) -> Unit,
    onExportStoryboardMd: (VideoProjectEntity, List<StoryboardSceneEntity>) -> Unit,
    onCopied: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val project = data.project ?: return
    var exportMenuOpen by remember { mutableStateOf(false) }

    val activeScript = remember(data.scripts) {
        data.scripts.firstOrNull { it.isApproved } ?: data.scripts.firstOrNull()
    }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface,
                titleContentColor = MaterialTheme.colorScheme.onSurface
            ),
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("workspace_back_button")) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back to projects")
                }
            },
            title = {
                Column {
                    Text(
                        text = project.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${ProjectStatus.fromName(project.status).label} • ${project.pillar}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            actions = {
                Box {
                    IconButton(onClick = { exportMenuOpen = true }, modifier = Modifier.testTag("workspace_export_menu_button")) {
                        Icon(Icons.Outlined.Download, contentDescription = "Export project")
                    }
                    DropdownMenu(expanded = exportMenuOpen, onDismissRequest = { exportMenuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text("Export Desktop ZIP Package") },
                            leadingIcon = { Icon(Icons.Outlined.FolderZip, contentDescription = null) },
                            onClick = { exportMenuOpen = false; onExportZip(project.id) }
                        )
                        DropdownMenuItem(
                            text = { Text("Export Script (.txt)") },
                            enabled = activeScript != null,
                            leadingIcon = { Icon(Icons.Outlined.Description, contentDescription = null) },
                            onClick = {
                                exportMenuOpen = false
                                activeScript?.let { onExportScriptTxt(project, it) }
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Export Research (.md)") },
                            enabled = data.research != null,
                            leadingIcon = { Icon(Icons.Outlined.Science, contentDescription = null) },
                            onClick = {
                                exportMenuOpen = false
                                data.research?.let { onExportResearchMd(project, it) }
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Export Storyboard (.md)") },
                            enabled = data.scenes.isNotEmpty(),
                            leadingIcon = { Icon(Icons.Outlined.ViewCarousel, contentDescription = null) },
                            onClick = {
                                exportMenuOpen = false
                                onExportStoryboardMd(project, data.scenes)
                            }
                        )
                    }
                }
            }
        )

        ScrollableTabRow(
            selectedTabIndex = activeTab.ordinal,
            edgePadding = 12.dp,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier.fillMaxWidth()
        ) {
            WorkspaceTab.entries.forEach { tab ->
                Tab(
                    selected = activeTab == tab,
                    onClick = { onSelectTab(tab) },
                    text = { Text(tab.label, maxLines = 1) },
                    modifier = Modifier.testTag("workspace_tab_${tab.name.lowercase()}")
                )
            }
        }

        when (activeTab) {
            WorkspaceTab.OVERVIEW -> OverviewTab(
                project = project,
                profile = profile,
                data = data,
                onUpdateProject = onUpdateProject,
                onDeleteProject = onDeleteProject,
                onJumpToTab = onSelectTab,
                onExportZip = { onExportZip(project.id) }
            )
            WorkspaceTab.RESEARCH -> ResearchTab(
                project = project,
                brief = data.research,
                aiBusyKey = aiBusyKey,
                onCancelAi = onCancelAi,
                onGenerate = { onGenerateResearch(project) },
                onSave = onSaveResearch,
                onCopied = onCopied
            )
            WorkspaceTab.CREATIVE -> CreativeTab(
                project = project,
                brief = data.creative,
                aiBusyKey = aiBusyKey,
                onCancelAi = onCancelAi,
                onGenerateFull = { style -> onGenerateCreative(project, style) },
                onRegenerateSection = { style, section -> onRegenerateCreativeSection(project, style, section) },
                onSave = onSaveCreative
            )
            WorkspaceTab.SCRIPT -> ScriptTab(
                project = project,
                revisions = data.scripts,
                aiBusyKey = aiBusyKey,
                onCancelAi = onCancelAi,
                onGenerateFull = { min -> onGenerateScript(project, min) },
                onRewrite = { text, instr, cb -> onRewriteScript(project, text, instr, cb) },
                onSaveNew = onSaveNewScript,
                onUpdate = onUpdateScript,
                onApprove = { rev -> onApproveScript(project.id, rev) },
                onDelete = { id -> onDeleteScript(project.id, id) },
                onExportTxt = { rev -> onExportScriptTxt(project, rev) },
                onCopied = onCopied
            )
            WorkspaceTab.STORYBOARD -> StoryboardTab(
                project = project,
                scenes = data.scenes,
                activeScriptText = activeScript?.content.orEmpty(),
                aiBusyKey = aiBusyKey,
                onCancelAi = onCancelAi,
                onGenerate = { onGenerateStoryboard(project, activeScript?.content.orEmpty()) },
                onSaveScene = onSaveScene,
                onDeleteScene = { id -> onDeleteScene(project.id, id) },
                onMoveScene = { id, dir -> onMoveScene(project.id, id, dir) },
                onRegenerateScene = { sc -> onRegenerateScene(project, sc) },
                onExportMd = { onExportStoryboardMd(project, data.scenes) }
            )
            WorkspaceTab.PRODUCTION -> ProductionTab(
                project = project,
                tasks = data.tasks,
                onUpdateProject = onUpdateProject,
                onGenerateChecklist = { onGenerateChecklist(project.id) },
                onSaveTask = onSaveTask,
                onDeleteTask = { id -> onDeleteTask(project.id, id) }
            )
            WorkspaceTab.PUBLISH -> PublishTab(
                project = project,
                pkg = data.publishing,
                activeScriptText = activeScript?.content.orEmpty(),
                aiBusyKey = aiBusyKey,
                onCancelAi = onCancelAi,
                onGenerate = { onGeneratePublishing(project, activeScript?.content.orEmpty()) },
                onSave = onSavePublishing,
                onCopied = onCopied
            )
            WorkspaceTab.REPURPOSE -> RepurposeTab(
                project = project,
                items = data.repurposed,
                activeScriptText = activeScript?.content.orEmpty(),
                aiBusyKey = aiBusyKey,
                onCancelAi = onCancelAi,
                onGenerate = { type -> onGenerateRepurposed(project, activeScript?.content.orEmpty(), type) },
                onSave = onSaveRepurposed,
                onDelete = { id -> onDeleteRepurposed(project.id, id) },
                onCopied = onCopied
            )
        }
    }
}
