package com.example

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryBooks
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.CreatorForgeAiService
import com.example.ai.configureAppCheck
import com.example.data.local.CreatorForgeDatabase
import com.example.data.model.PrimaryDestination
import com.example.data.repository.CreatorForgeRepository
import com.example.domain.ProjectExporter
import com.example.domain.ScriptMetrics
import com.example.ui.CreatorForgeViewModel
import com.example.ui.components.NoticeBanner
import com.example.ui.screens.CreateScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.ProjectsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.workspace.ProjectWorkspaceScreen
import com.example.ui.theme.CreatorForgeTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    private val viewModel: CreatorForgeViewModel by viewModels {
        val db = CreatorForgeDatabase.getInstance(applicationContext)
        CreatorForgeViewModel.Factory(
            repository = CreatorForgeRepository(db),
            aiService = CreatorForgeAiService()
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before rendering UI or invoking Firebase AI Logic.
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            val profile by viewModel.channelProfile.collectAsStateWithLifecycle()
            CreatorForgeTheme(darkTheme = profile.darkModeEnabled) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    CreatorForgeApp(viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
private fun CreatorForgeApp(viewModel: CreatorForgeViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val profile by viewModel.channelProfile.collectAsStateWithLifecycle()
    val destination by viewModel.currentDestination.collectAsStateWithLifecycle()
    val openProjectId by viewModel.openProjectId.collectAsStateWithLifecycle()
    val activeTab by viewModel.activeWorkspaceTab.collectAsStateWithLifecycle()
    val workspaceData by viewModel.workspaceData.collectAsStateWithLifecycle()
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val ideas by viewModel.ideas.collectAsStateWithLifecycle()
    val allResearch by viewModel.allResearch.collectAsStateWithLifecycle()
    val allScripts by viewModel.allScripts.collectAsStateWithLifecycle()
    val allScenes by viewModel.allScenes.collectAsStateWithLifecycle()
    val allRepurposed by viewModel.allRepurposed.collectAsStateWithLifecycle()
    val banner by viewModel.banner.collectAsStateWithLifecycle()
    val aiBusyKey by viewModel.aiBusyKey.collectAsStateWithLifecycle()

    // Pending SAF exports (zero broad storage permissions required)
    var pendingTextExport by remember { mutableStateOf<String?>(null) }
    var pendingZipProjectId by remember { mutableStateOf<Long?>(null) }

    val textExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri: Uri? ->
        val content = pendingTextExport
        pendingTextExport = null
        if (uri != null && content != null) {
            scope.launch {
                runCatching {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(content.toByteArray(Charsets.UTF_8))
                        } ?: error("Could not open output file.")
                    }
                }.onSuccess {
                    viewModel.showMessage("Export saved successfully.", isSuccess = true)
                }.onFailure {
                    viewModel.showMessage("Export failed: ${it.message}", isError = true)
                }
            }
        }
    }

    val zipExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri: Uri? ->
        val projectId = pendingZipProjectId
        pendingZipProjectId = null
        if (uri != null && projectId != null) {
            scope.launch {
                runCatching {
                    val snapshot = viewModel.getProjectSnapshot(projectId)
                        ?: error("Project not found.")
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            ProjectExporter.writeProjectZip(snapshot, out)
                        } ?: error("Could not open ZIP output file.")
                    }
                }.onSuccess {
                    viewModel.showMessage("Desktop production ZIP exported.", isSuccess = true)
                }.onFailure {
                    viewModel.showMessage("ZIP export failed: ${it.message}", isError = true)
                }
            }
        }
    }

    val jsonBackupExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val json = viewModel.exportFullBackupJson()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        } ?: error("Could not open backup file.")
                    }
                }.onSuccess {
                    viewModel.showMessage("Full JSON backup exported (no secrets included).", isSuccess = true)
                }.onFailure {
                    viewModel.showMessage("Backup failed: ${it.message}", isError = true)
                }
            }
        }
    }

    val jsonImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                            ?: error("Could not read selected file.")
                    }
                }.onSuccess { raw ->
                    viewModel.importBackupJson(raw)
                }.onFailure {
                    viewModel.showMessage("Could not open file: ${it.message}", isError = true)
                }
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        val mainContent: @Composable () -> Unit = {
            Column(modifier = Modifier.fillMaxSize()) {
                banner?.let { msg ->
                    NoticeBanner(
                        message = msg.text,
                        isError = msg.isError,
                        isWarning = msg.isWarning,
                        isSuccess = msg.isSuccess,
                        onDismiss = viewModel::dismissBanner,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                Box(
                    modifier = Modifier.weight(1f).fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val maxContentModifier = if (useRail) Modifier.widthIn(max = 840.dp).fillMaxSize() else Modifier.fillMaxSize()

                    if (openProjectId != null && workspaceData.project != null) {
                        ProjectWorkspaceScreen(
                            data = workspaceData,
                            profile = profile,
                            activeTab = activeTab,
                            aiBusyKey = aiBusyKey,
                            onBack = viewModel::closeProject,
                            onSelectTab = viewModel::selectWorkspaceTab,
                            onCancelAi = viewModel::cancelAiJob,
                            onUpdateProject = viewModel::updateProject,
                            onDeleteProject = viewModel::deleteProject,
                            onSaveResearch = viewModel::saveResearch,
                            onGenerateResearch = viewModel::generateResearch,
                            onSaveCreative = viewModel::saveCreative,
                            onGenerateCreative = viewModel::generateCreative,
                            onRegenerateCreativeSection = viewModel::regenerateCreativeSection,
                            onSaveNewScript = viewModel::saveScriptRevision,
                            onUpdateScript = viewModel::updateScriptRevision,
                            onApproveScript = viewModel::approveScript,
                            onDeleteScript = viewModel::deleteScriptRevision,
                            onGenerateScript = viewModel::generateFullScript,
                            onRewriteScript = viewModel::rewriteScript,
                            onGenerateStoryboard = viewModel::generateStoryboard,
                            onSaveScene = viewModel::saveScene,
                            onDeleteScene = viewModel::deleteScene,
                            onMoveScene = viewModel::moveScene,
                            onRegenerateScene = viewModel::regenerateScene,
                            onGenerateChecklist = viewModel::generateChecklistFromStoryboard,
                            onSaveTask = viewModel::saveTask,
                            onDeleteTask = viewModel::deleteTask,
                            onSavePublishing = viewModel::savePublishing,
                            onGeneratePublishing = viewModel::generatePublishing,
                            onGenerateRepurposed = viewModel::generateRepurposed,
                            onSaveRepurposed = viewModel::saveRepurposed,
                            onDeleteRepurposed = viewModel::deleteRepurposed,
                            onExportZip = { id ->
                                val title = workspaceData.project?.title ?: "project"
                                pendingZipProjectId = id
                                zipExportLauncher.launch("${ScriptMetrics.sanitizeFileName(title)}_package.zip")
                            },
                            onExportScriptTxt = { proj, rev ->
                                pendingTextExport = ProjectExporter.formatScriptTxt(proj.title, rev)
                                textExportLauncher.launch("${ScriptMetrics.sanitizeFileName(proj.title)}_script.txt")
                            },
                            onExportResearchMd = { proj, brief ->
                                pendingTextExport = ProjectExporter.formatResearchMarkdown(proj.title, brief)
                                textExportLauncher.launch("${ScriptMetrics.sanitizeFileName(proj.title)}_research.md")
                            },
                            onExportStoryboardMd = { proj, sc ->
                                pendingTextExport = ProjectExporter.formatStoryboardMarkdown(proj.title, sc)
                                textExportLauncher.launch("${ScriptMetrics.sanitizeFileName(proj.title)}_storyboard.md")
                            },
                            onCopied = { viewModel.showMessage(it, isSuccess = true) },
                            modifier = maxContentModifier
                        )
                    } else {
                        when (destination) {
                            PrimaryDestination.HOME -> HomeScreen(
                                profile = profile,
                                projects = projects,
                                ideas = ideas,
                                onStartVideo = { viewModel.navigateTo(PrimaryDestination.CREATE) },
                                onOpenProject = { viewModel.openProject(it) },
                                onViewAllProjects = { viewModel.navigateTo(PrimaryDestination.PROJECTS) },
                                onOpenIdeas = { viewModel.navigateTo(PrimaryDestination.CREATE) },
                                onLoadSample = viewModel::loadSampleProject,
                                modifier = maxContentModifier
                            )
                            PrimaryDestination.PROJECTS -> ProjectsScreen(
                                projects = projects,
                                onOpenProject = { viewModel.openProject(it) },
                                onCreateNew = { viewModel.navigateTo(PrimaryDestination.CREATE) },
                                onDuplicateProject = viewModel::duplicateProject,
                                onUpdateProject = viewModel::updateProject,
                                onDeleteProject = viewModel::deleteProject,
                                modifier = maxContentModifier
                            )
                            PrimaryDestination.CREATE -> CreateScreen(
                                profile = profile,
                                ideas = ideas,
                                aiBusyKey = aiBusyKey,
                                onCancelAi = viewModel::cancelAiJob,
                                onCreateProject = { t, s, p, d -> viewModel.createProject(t, s, p, d, openAfter = true) },
                                onSaveIdea = viewModel::saveIdea,
                                onDeleteIdea = viewModel::deleteIdea,
                                onConvertIdea = viewModel::convertIdeaToProject,
                                onGenerateIdeas = viewModel::generateIdeas,
                                onDevelopIdea = viewModel::developIdea,
                                modifier = maxContentModifier
                            )
                            PrimaryDestination.LIBRARY -> LibraryScreen(
                                projects = projects,
                                ideas = ideas,
                                researchBriefs = allResearch,
                                scripts = allScripts,
                                scenes = allScenes,
                                repurposedItems = allRepurposed,
                                onOpenProject = { pid, tab -> viewModel.openProject(pid, tab) },
                                onCopied = { viewModel.showMessage(it, isSuccess = true) },
                                modifier = maxContentModifier
                            )
                            PrimaryDestination.SETTINGS -> SettingsScreen(
                                profile = profile,
                                onSaveProfile = viewModel::saveProfile,
                                onToggleDarkMode = viewModel::toggleDarkMode,
                                onExportBackup = { jsonBackupExportLauncher.launch("creatorforge_backup.json") },
                                onImportBackup = { jsonImportLauncher.launch(arrayOf("application/json", "*/*")) },
                                onClearAllData = viewModel::clearAllLocalData,
                                modifier = maxContentModifier
                            )
                        }
                    }
                }
            }
        }

        if (useRail && openProjectId == null) {
            Row(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                NavigationRail(
                    modifier = Modifier.fillMaxHeight(),
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    PrimaryDestination.entries.forEach { dest ->
                        val selected = destination == dest
                        NavigationRailItem(
                            selected = selected,
                            onClick = { viewModel.navigateTo(dest) },
                            icon = { Icon(navIcon(dest, selected), contentDescription = dest.label) },
                            label = { Text(dest.label) },
                            modifier = Modifier.testTag("nav_${dest.name.lowercase()}")
                        )
                    }
                }
                Box(modifier = Modifier.weight(1f)) { mainContent() }
            }
        } else {
            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    if (openProjectId == null) {
                        NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                            PrimaryDestination.entries.forEach { dest ->
                                val selected = destination == dest
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.navigateTo(dest) },
                                    icon = { Icon(navIcon(dest, selected), contentDescription = dest.label) },
                                    label = { Text(dest.label, maxLines = 1) },
                                    modifier = Modifier.testTag("nav_${dest.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                    mainContent()
                }
            }
        }
    }
}

private fun navIcon(dest: PrimaryDestination, selected: Boolean) = when (dest) {
    PrimaryDestination.HOME -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
    PrimaryDestination.PROJECTS -> if (selected) Icons.Filled.Folder else Icons.Outlined.FolderOpen
    PrimaryDestination.CREATE -> if (selected) Icons.Filled.AddCircle else Icons.Outlined.AddCircleOutline
    PrimaryDestination.LIBRARY -> if (selected) Icons.Filled.LibraryBooks else Icons.Outlined.LibraryBooks
    PrimaryDestination.SETTINGS -> if (selected) Icons.Filled.Settings else Icons.Outlined.Settings
}
