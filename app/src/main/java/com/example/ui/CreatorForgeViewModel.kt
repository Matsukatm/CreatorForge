package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ai.CreatorForgeAiService
import com.example.data.local.ChannelProfileEntity
import com.example.data.local.CreativeBriefEntity
import com.example.data.local.FullProjectSnapshot
import com.example.data.local.IdeaEntity
import com.example.data.local.ProductionTaskEntity
import com.example.data.local.PublishingPackageEntity
import com.example.data.local.RepurposedItemEntity
import com.example.data.local.ResearchBriefEntity
import com.example.data.local.ScriptRevisionEntity
import com.example.data.local.StoryboardSceneEntity
import com.example.data.local.VideoProjectEntity
import com.example.data.model.PrimaryDestination
import com.example.data.model.RepurposeType
import com.example.data.model.StorytellingStyle
import com.example.data.model.WorkspaceTab
import com.example.data.repository.CreatorForgeRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class WorkspaceData(
    val project: VideoProjectEntity? = null,
    val research: ResearchBriefEntity? = null,
    val creative: CreativeBriefEntity? = null,
    val scripts: List<ScriptRevisionEntity> = emptyList(),
    val scenes: List<StoryboardSceneEntity> = emptyList(),
    val tasks: List<ProductionTaskEntity> = emptyList(),
    val publishing: PublishingPackageEntity? = null,
    val repurposed: List<RepurposedItemEntity> = emptyList()
)

data class BannerMessage(
    val text: String,
    val isError: Boolean = false,
    val isWarning: Boolean = false,
    val isSuccess: Boolean = false
)

class CreatorForgeViewModel(
    private val repository: CreatorForgeRepository,
    private val aiService: CreatorForgeAiService
) : ViewModel() {

    private val _currentDestination = MutableStateFlow(PrimaryDestination.HOME)
    val currentDestination: StateFlow<PrimaryDestination> = _currentDestination.asStateFlow()

    private val _openProjectId = MutableStateFlow<Long?>(null)
    val openProjectId: StateFlow<Long?> = _openProjectId.asStateFlow()

    private val _activeWorkspaceTab = MutableStateFlow(WorkspaceTab.OVERVIEW)
    val activeWorkspaceTab: StateFlow<WorkspaceTab> = _activeWorkspaceTab.asStateFlow()

    private val _banner = MutableStateFlow<BannerMessage?>(null)
    val banner: StateFlow<BannerMessage?> = _banner.asStateFlow()

    private val _aiBusyKey = MutableStateFlow<String?>(null)
    val aiBusyKey: StateFlow<String?> = _aiBusyKey.asStateFlow()

    private var activeAiJob: Job? = null

    val channelProfile: StateFlow<ChannelProfileEntity> = repository.channelProfile
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ChannelProfileEntity())

    val ideas: StateFlow<List<IdeaEntity>> = repository.allIdeas
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val projects: StateFlow<List<VideoProjectEntity>> = repository.allProjects
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allResearch: StateFlow<List<ResearchBriefEntity>> = repository.allResearch
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allScripts: StateFlow<List<ScriptRevisionEntity>> = repository.allScripts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allScenes: StateFlow<List<StoryboardSceneEntity>> = repository.allScenes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allRepurposed: StateFlow<List<RepurposedItemEntity>> = repository.allRepurposed
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val workspaceData: StateFlow<WorkspaceData> = _openProjectId
        .flatMapLatest { id ->
            if (id == null) {
                flowOf(WorkspaceData())
            } else {
                combine(
                    repository.observeProject(id),
                    repository.observeResearch(id),
                    repository.observeCreative(id),
                    repository.observeScripts(id),
                    repository.observeScenes(id),
                    repository.observeTasks(id),
                    repository.observePublishing(id),
                    repository.observeRepurposed(id)
                ) { values ->
                    @Suppress("UNCHECKED_CAST")
                    WorkspaceData(
                        project = values[0] as VideoProjectEntity?,
                        research = values[1] as ResearchBriefEntity?,
                        creative = values[2] as CreativeBriefEntity?,
                        scripts = values[3] as List<ScriptRevisionEntity>,
                        scenes = values[4] as List<StoryboardSceneEntity>,
                        tasks = values[5] as List<ProductionTaskEntity>,
                        publishing = values[6] as PublishingPackageEntity?,
                        repurposed = values[7] as List<RepurposedItemEntity>
                    )
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), WorkspaceData())

    fun navigateTo(dest: PrimaryDestination) {
        _openProjectId.value = null
        _currentDestination.value = dest
    }

    fun openProject(projectId: Long, tab: WorkspaceTab? = null) {
        _openProjectId.value = projectId
        if (tab != null) {
            _activeWorkspaceTab.value = tab
        } else {
            val saved = projects.value.firstOrNull { it.id == projectId }?.lastTab
            _activeWorkspaceTab.value = WorkspaceTab.entries.firstOrNull { it.name == saved } ?: WorkspaceTab.OVERVIEW
        }
    }

    fun closeProject() {
        _openProjectId.value = null
    }

    fun selectWorkspaceTab(tab: WorkspaceTab) {
        _activeWorkspaceTab.value = tab
        val p = workspaceData.value.project ?: return
        if (p.lastTab != tab.name) {
            viewModelScope.launch { repository.updateProject(p.copy(lastTab = tab.name)) }
        }
    }

    fun showMessage(text: String, isError: Boolean = false, isWarning: Boolean = false, isSuccess: Boolean = false) {
        _banner.value = BannerMessage(text = text, isError = isError, isWarning = isWarning, isSuccess = isSuccess)
    }

    fun dismissBanner() {
        _banner.value = null
    }

    fun cancelAiJob() {
        activeAiJob?.cancel()
        activeAiJob = null
        _aiBusyKey.value = null
        showMessage("AI generation cancelled.", isWarning = true)
    }

    private fun runAiTask(key: String, block: suspend (ChannelProfileEntity) -> Unit) {
        if (_aiBusyKey.value != null) {
            showMessage("Wait for the current AI task to finish or cancel it first.", isWarning = true)
            return
        }
        activeAiJob = viewModelScope.launch {
            _aiBusyKey.value = key
            _banner.value = null
            try {
                val profile = repository.getProfileOnce()
                block(profile)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                showMessage(aiService.friendlyErrorMessage(e), isError = true)
            } finally {
                _aiBusyKey.value = null
                activeAiJob = null
            }
        }
    }

    // Channel Profile
    fun saveProfile(profile: ChannelProfileEntity) {
        viewModelScope.launch {
            repository.saveProfile(profile)
            showMessage("Channel profile saved.", isSuccess = true)
        }
    }

    fun toggleDarkMode(enabled: Boolean) {
        viewModelScope.launch {
            val cur = repository.getProfileOnce()
            repository.saveProfile(cur.copy(darkModeEnabled = enabled))
        }
    }

    // Projects CRUD
    fun createProject(title: String, summary: String, pillar: String, durationMinutes: Int, openAfter: Boolean = true) {
        if (title.isBlank()) {
            showMessage("Enter a project title first.", isWarning = true)
            return
        }
        viewModelScope.launch {
            val id = repository.createProject(title, summary, pillar, durationMinutes)
            showMessage("Project created.", isSuccess = true)
            if (openAfter) openProject(id, WorkspaceTab.OVERVIEW)
        }
    }

    fun updateProject(project: VideoProjectEntity) {
        viewModelScope.launch { repository.updateProject(project) }
    }

    fun duplicateProject(projectId: Long) {
        viewModelScope.launch {
            val newId = repository.duplicateProject(projectId)
            if (newId != null) showMessage("Project duplicated.", isSuccess = true)
        }
    }

    fun deleteProject(projectId: Long) {
        viewModelScope.launch {
            if (_openProjectId.value == projectId) _openProjectId.value = null
            repository.deleteProject(projectId)
            showMessage("Project deleted.", isSuccess = true)
        }
    }

    fun loadSampleProject() {
        viewModelScope.launch {
            val id = repository.insertSampleProject()
            showMessage("Sample project added. All factual claims are marked for verification.", isWarning = true)
            openProject(id, WorkspaceTab.OVERVIEW)
        }
    }

    // Ideas CRUD & Lab AI
    fun saveIdea(idea: IdeaEntity) {
        if (idea.title.isBlank()) {
            showMessage("Enter an idea title first.", isWarning = true)
            return
        }
        viewModelScope.launch {
            repository.saveIdea(idea)
            showMessage("Idea saved locally.", isSuccess = true)
        }
    }

    fun deleteIdea(id: Long) {
        viewModelScope.launch {
            repository.deleteIdea(id)
            showMessage("Idea deleted.", isSuccess = true)
        }
    }

    fun convertIdeaToProject(idea: IdeaEntity) {
        viewModelScope.launch {
            val profile = repository.getProfileOnce()
            val projectId = repository.convertIdeaToProject(idea, profile.typicalDurationMinutes)
            showMessage("Converted idea into a new project.", isSuccess = true)
            openProject(projectId, WorkspaceTab.OVERVIEW)
        }
    }

    fun generateIdeas(topic: String, pillar: String) {
        runAiTask("idea_gen") { profile ->
            val existing = ideas.value.map { it.title }
            val generated = aiService.generateIdeas(profile, topic, pillar, existing, count = 5)
            repository.saveGeneratedIdeas(generated)
            showMessage("Generated ${generated.size} ideas and saved them to Idea Lab.", isSuccess = true)
        }
    }

    fun developIdea(idea: IdeaEntity) {
        runAiTask("idea_dev_${idea.id}") { profile ->
            val res = aiService.developIdeaAngles(profile, idea)
            repository.saveIdea(
                idea.copy(
                    status = "DEVELOPING",
                    alternativeAngles = res.alternativeAngles,
                    audienceQuestions = res.audienceQuestions,
                    hookIdeas = res.hookIdeas
                )
            )
            showMessage("Updated angles, questions, and hooks for \"${idea.title}\".", isSuccess = true)
        }
    }

    // Research Studio
    fun saveResearch(brief: ResearchBriefEntity) {
        viewModelScope.launch {
            repository.saveResearch(brief)
            showMessage("Research brief saved.", isSuccess = true)
        }
    }

    fun generateResearch(project: VideoProjectEntity) {
        runAiTask("research") { profile ->
            val current = workspaceData.value.research
            val generated = aiService.generateResearchBrief(profile, project)
            repository.saveResearch(
                generated.copy(
                    sourcesJson = current?.sourcesJson ?: "[]",
                    userNotes = current?.userNotes.orEmpty()
                )
            )
            showMessage("Preliminary research plan generated. Live web search is unavailable — verify claims before publishing.", isWarning = true)
        }
    }

    // Creative Development
    fun saveCreative(brief: CreativeBriefEntity) {
        viewModelScope.launch {
            repository.saveCreative(brief)
            showMessage("Creative brief saved.", isSuccess = true)
        }
    }

    fun generateCreative(project: VideoProjectEntity, style: StorytellingStyle) {
        runAiTask("creative") { profile ->
            val generated = aiService.generateCreativeBrief(profile, project, workspaceData.value.research, style)
            repository.saveCreative(generated)
            showMessage("Creative brief generated (${style.label}). Review and edit before approving.", isSuccess = true)
        }
    }

    fun regenerateCreativeSection(project: VideoProjectEntity, style: StorytellingStyle, section: String) {
        runAiTask("creative_$section") { profile ->
            val current = workspaceData.value.creative ?: CreativeBriefEntity(projectId = project.id, storytellingStyle = style.name)
            val result = aiService.generateCreativeBrief(profile, project, workspaceData.value.research, style, sectionOnly = section).centralAngle
            val updated = when (section) {
                "central angle" -> current.copy(centralAngle = result, storytellingStyle = style.name)
                "opening hook" -> current.copy(openingHook = result, storytellingStyle = style.name)
                "narrative structure" -> current.copy(narrativeStructure = result, storytellingStyle = style.name)
                "transitions" -> current.copy(transitions = result, storytellingStyle = style.name)
                "conclusion" -> current.copy(conclusion = result, storytellingStyle = style.name)
                else -> current
            }
            repository.saveCreative(updated)
            showMessage("Updated \"$section\".", isSuccess = true)
        }
    }

    // Script Studio
    fun saveScriptRevision(projectId: Long, versionLabel: String, hook: String, content: String, targetMinutes: Int, notes: String = "", approve: Boolean = false) {
        viewModelScope.launch {
            repository.saveNewScriptRevision(projectId, versionLabel, hook, content, targetMinutes, notes, approve)
            showMessage(if (approve) "Saved and approved $versionLabel." else "Saved new revision $versionLabel.", isSuccess = true)
        }
    }

    fun updateScriptRevision(revision: ScriptRevisionEntity) {
        viewModelScope.launch {
            repository.updateScriptRevision(revision)
            showMessage("Script revision updated.", isSuccess = true)
        }
    }

    fun approveScript(projectId: Long, revision: ScriptRevisionEntity) {
        viewModelScope.launch {
            repository.approveScript(projectId, revision)
            showMessage("Approved ${revision.versionLabel}.", isSuccess = true)
        }
    }

    fun deleteScriptRevision(projectId: Long, id: Long) {
        viewModelScope.launch {
            repository.deleteScriptRevision(projectId, id)
            showMessage("Script revision deleted.", isSuccess = true)
        }
    }

    fun generateFullScript(project: VideoProjectEntity, targetMinutes: Int) {
        runAiTask("script_gen") { profile ->
            val (hook, body) = aiService.generateScript(
                profile, project, workspaceData.value.research, workspaceData.value.creative, targetMinutes
            )
            val nextNum = workspaceData.value.scripts.size + 1
            repository.saveNewScriptRevision(
                projectId = project.id,
                versionLabel = "AI Draft v$nextNum",
                hook = hook,
                content = body,
                targetDurationMinutes = targetMinutes,
                notes = "Generated via Gemini. Review factual accuracy before approving.",
                approve = false
            )
            showMessage("Generated AI Draft v$nextNum. Your previous revisions are preserved.", isSuccess = true)
        }
    }

    fun rewriteScript(project: VideoProjectEntity, sourceText: String, instruction: String, onResult: (String) -> Unit) {
        runAiTask("script_rewrite") { profile ->
            val rewritten = aiService.rewriteScriptText(profile, project.title, sourceText, instruction)
            onResult(rewritten)
            showMessage("Rewrite ready — review before saving as a new revision.", isSuccess = true)
        }
    }

    // Storyboard Studio
    fun generateStoryboard(project: VideoProjectEntity, scriptText: String) {
        if (scriptText.isBlank()) {
            showMessage("Write or generate a script before creating a storyboard.", isWarning = true)
            return
        }
        runAiTask("storyboard") { profile ->
            val scenes = aiService.generateStoryboard(profile, project, scriptText)
            if (scenes.isEmpty()) {
                showMessage("AI returned no storyboard scenes. Try again.", isWarning = true)
            } else {
                repository.replaceStoryboard(project.id, scenes)
                showMessage("Generated ${scenes.size} storyboard scenes (visual suggestions only).", isSuccess = true)
            }
        }
    }

    fun saveScene(scene: StoryboardSceneEntity) {
        viewModelScope.launch {
            repository.saveScene(scene)
        }
    }

    fun deleteScene(projectId: Long, sceneId: Long) {
        viewModelScope.launch { repository.deleteScene(projectId, sceneId) }
    }

    fun moveScene(projectId: Long, sceneId: Long, direction: Int) {
        viewModelScope.launch { repository.moveScene(projectId, sceneId, direction) }
    }

    fun regenerateScene(project: VideoProjectEntity, scene: StoryboardSceneEntity) {
        runAiTask("scene_${scene.id}") { profile ->
            val updated = aiService.regenerateSingleScene(profile, project.title, scene)
            repository.saveScene(updated)
            showMessage("Refreshed Scene ${scene.sceneNumber}.", isSuccess = true)
        }
    }

    // Production Planner
    fun generateChecklistFromStoryboard(projectId: Long) {
        viewModelScope.launch {
            repository.generateDefaultChecklistFromStoryboard(projectId)
            showMessage("Production checklist created from your project.", isSuccess = true)
        }
    }

    fun saveTask(task: ProductionTaskEntity) {
        viewModelScope.launch { repository.saveTask(task) }
    }

    fun deleteTask(projectId: Long, taskId: Long) {
        viewModelScope.launch { repository.deleteTask(projectId, taskId) }
    }

    // Publishing Package
    fun savePublishing(pkg: PublishingPackageEntity) {
        viewModelScope.launch {
            repository.savePublishing(pkg)
            showMessage("Publishing package saved.", isSuccess = true)
        }
    }

    fun generatePublishing(project: VideoProjectEntity, scriptText: String) {
        runAiTask("publishing") { profile ->
            val existing = workspaceData.value.publishing
            val generated = aiService.generatePublishingPackage(profile, project, scriptText.ifBlank { project.summary })
            repository.savePublishing(
                generated.copy(publishingChecklistJson = existing?.publishingChecklistJson ?: "[]")
            )
            showMessage("Generated publishing package. Review before uploading.", isSuccess = true)
        }
    }

    // Repurposing
    fun generateRepurposed(project: VideoProjectEntity, scriptText: String, type: RepurposeType) {
        if (scriptText.isBlank()) {
            showMessage("Add a script before deriving ${type.label.lowercase()} items.", isWarning = true)
            return
        }
        runAiTask("repurpose_${type.name}") { profile ->
            val items = aiService.generateRepurposedItems(profile, project, scriptText, type)
            items.forEach { repository.saveRepurposed(it) }
            showMessage("Created ${items.size} ${type.label} item(s).", isSuccess = true)
        }
    }

    fun saveRepurposed(item: RepurposedItemEntity) {
        viewModelScope.launch {
            repository.saveRepurposed(item)
            showMessage("Saved repurposed item.", isSuccess = true)
        }
    }

    fun deleteRepurposed(projectId: Long, id: Long) {
        viewModelScope.launch { repository.deleteRepurposed(projectId, id) }
    }

    // Export / Backup / Clear
    suspend fun getProjectSnapshot(projectId: Long): FullProjectSnapshot? =
        repository.getFullProjectSnapshot(projectId)

    suspend fun exportFullBackupJson(): String = repository.exportFullBackupJson()

    fun importBackupJson(rawJson: String) {
        viewModelScope.launch {
            val result = repository.importBackupJson(rawJson)
            result.onSuccess { showMessage(it, isSuccess = true) }
                .onFailure { showMessage("Import failed: ${it.message}", isError = true) }
        }
    }

    fun clearAllLocalData() {
        viewModelScope.launch {
            _openProjectId.value = null
            repository.clearAllLocalData()
            showMessage("All local projects, ideas, and settings cleared.", isSuccess = true)
        }
    }

    class Factory(
        private val repository: CreatorForgeRepository,
        private val aiService: CreatorForgeAiService
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            CreatorForgeViewModel(repository, aiService) as T
    }
}
