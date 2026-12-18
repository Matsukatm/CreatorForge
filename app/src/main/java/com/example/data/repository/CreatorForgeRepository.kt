package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.ChannelProfileEntity
import com.example.data.local.ChecklistItem
import com.example.data.local.CreativeBriefEntity
import com.example.data.local.CreatorForgeDatabase
import com.example.data.local.FullProjectSnapshot
import com.example.data.local.IdeaEntity
import com.example.data.local.JsonListCodec
import com.example.data.local.ProductionTaskEntity
import com.example.data.local.PublishingPackageEntity
import com.example.data.local.RepurposedItemEntity
import com.example.data.local.ResearchBriefEntity
import com.example.data.local.ResearchSource
import com.example.data.local.ScriptRevisionEntity
import com.example.data.local.StoryboardSceneEntity
import com.example.data.local.VideoProjectEntity
import com.example.data.model.IdeaStatus
import com.example.data.model.ProductionStage
import com.example.data.model.ProjectStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class CreatorForgeRepository(private val db: CreatorForgeDatabase) {
    private val profileDao = db.channelProfileDao()
    private val ideaDao = db.ideaDao()
    private val projectDao = db.projectDao()
    private val workspaceDao = db.workspaceDao()

    val channelProfile: Flow<ChannelProfileEntity> =
        profileDao.observeProfile().map { it ?: ChannelProfileEntity() }

    val allIdeas: Flow<List<IdeaEntity>> = ideaDao.observeAllIdeas()
    val allProjects: Flow<List<VideoProjectEntity>> = projectDao.observeAllProjects()
    val allResearch: Flow<List<ResearchBriefEntity>> = workspaceDao.observeAllResearch()
    val allScripts: Flow<List<ScriptRevisionEntity>> = workspaceDao.observeAllScripts()
    val allScenes: Flow<List<StoryboardSceneEntity>> = workspaceDao.observeAllScenes()
    val allRepurposed: Flow<List<RepurposedItemEntity>> = workspaceDao.observeAllRepurposed()

    suspend fun getProfileOnce(): ChannelProfileEntity =
        profileDao.getProfileOnce() ?: ChannelProfileEntity().also { profileDao.upsertProfile(it) }

    suspend fun saveProfile(profile: ChannelProfileEntity) {
        profileDao.upsertProfile(profile.copy(id = 1, updatedAt = System.currentTimeMillis()))
    }

    // Ideas
    suspend fun saveIdea(idea: IdeaEntity): Long {
        val now = System.currentTimeMillis()
        return if (idea.id == 0L) {
            ideaDao.insertIdea(idea.copy(createdAt = now, updatedAt = now))
        } else {
            ideaDao.updateIdea(idea.copy(updatedAt = now))
            idea.id
        }
    }

    suspend fun saveGeneratedIdeas(ideas: List<IdeaEntity>) {
        if (ideas.isNotEmpty()) ideaDao.insertIdeas(ideas)
    }

    suspend fun deleteIdea(id: Long) = ideaDao.deleteIdeaById(id)

    suspend fun convertIdeaToProject(idea: IdeaEntity, defaultDuration: Int): Long =
        db.withTransaction {
            val now = System.currentTimeMillis()
            val projectId = projectDao.insertProject(
                VideoProjectEntity(
                    title = idea.title.trim(),
                    summary = idea.description.trim(),
                    sourceIdeaId = idea.id,
                    pillar = idea.pillar,
                    status = ProjectStatus.DRAFT.name,
                    targetDurationMinutes = defaultDuration.coerceIn(1, 30),
                    createdAt = now,
                    updatedAt = now
                )
            )
            ideaDao.updateIdea(
                idea.copy(
                    status = IdeaStatus.CONVERTED.name,
                    linkedProjectId = projectId,
                    updatedAt = now
                )
            )
            projectId
        }

    // Projects
    fun observeProject(projectId: Long): Flow<VideoProjectEntity?> = projectDao.observeProject(projectId)

    suspend fun createProject(
        title: String,
        summary: String,
        pillar: String,
        targetDurationMinutes: Int
    ): Long {
        val now = System.currentTimeMillis()
        return projectDao.insertProject(
            VideoProjectEntity(
                title = title.trim(),
                summary = summary.trim(),
                pillar = pillar,
                status = ProjectStatus.DRAFT.name,
                targetDurationMinutes = targetDurationMinutes.coerceIn(1, 30),
                createdAt = now,
                updatedAt = now
            )
        )
    }

    suspend fun updateProject(project: VideoProjectEntity) {
        projectDao.updateProject(project.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteProject(projectId: Long) {
        projectDao.deleteProjectById(projectId)
    }

    suspend fun duplicateProject(projectId: Long): Long? = db.withTransaction {
        val orig = projectDao.getProjectOnce(projectId) ?: return@withTransaction null
        val now = System.currentTimeMillis()
        val newId = projectDao.insertProject(
            orig.copy(
                id = 0,
                title = "${orig.title} (Copy)",
                isSample = false,
                isArchived = false,
                createdAt = now,
                updatedAt = now
            )
        )
        workspaceDao.getResearchOnce(projectId)?.let {
            workspaceDao.upsertResearch(it.copy(projectId = newId, isApproved = false, updatedAt = now))
        }
        workspaceDao.getCreativeOnce(projectId)?.let {
            workspaceDao.upsertCreative(it.copy(projectId = newId, isApproved = false, updatedAt = now))
        }
        workspaceDao.getScriptsOnce(projectId).forEach {
            workspaceDao.insertScript(it.copy(id = 0, projectId = newId, isApproved = false, createdAt = now))
        }
        val scenes = workspaceDao.getScenesOnce(projectId)
        if (scenes.isNotEmpty()) {
            workspaceDao.insertScenes(scenes.map { it.copy(id = 0, projectId = newId, updatedAt = now) })
        }
        val tasks = workspaceDao.getTasksOnce(projectId)
        if (tasks.isNotEmpty()) {
            workspaceDao.insertTasks(tasks.map { it.copy(id = 0, projectId = newId, isCompleted = false) })
        }
        workspaceDao.getPublishingOnce(projectId)?.let {
            workspaceDao.upsertPublishing(it.copy(projectId = newId, updatedAt = now))
        }
        workspaceDao.getRepurposedOnce(projectId).forEach {
            workspaceDao.insertRepurposed(it.copy(id = 0, projectId = newId, createdAt = now))
        }
        newId
    }

    // Workspace observers
    fun observeResearch(projectId: Long): Flow<ResearchBriefEntity?> = workspaceDao.observeResearch(projectId)
    fun observeCreative(projectId: Long): Flow<CreativeBriefEntity?> = workspaceDao.observeCreative(projectId)
    fun observeScripts(projectId: Long): Flow<List<ScriptRevisionEntity>> = workspaceDao.observeScripts(projectId)
    fun observeScenes(projectId: Long): Flow<List<StoryboardSceneEntity>> = workspaceDao.observeScenes(projectId)
    fun observeTasks(projectId: Long): Flow<List<ProductionTaskEntity>> = workspaceDao.observeTasks(projectId)
    fun observePublishing(projectId: Long): Flow<PublishingPackageEntity?> = workspaceDao.observePublishing(projectId)
    fun observeRepurposed(projectId: Long): Flow<List<RepurposedItemEntity>> = workspaceDao.observeRepurposed(projectId)

    // Workspace mutations
    suspend fun saveResearch(brief: ResearchBriefEntity) {
        workspaceDao.upsertResearch(brief.copy(updatedAt = System.currentTimeMillis()))
        projectDao.touchProject(brief.projectId)
    }

    suspend fun saveCreative(brief: CreativeBriefEntity) {
        workspaceDao.upsertCreative(brief.copy(updatedAt = System.currentTimeMillis()))
        projectDao.touchProject(brief.projectId)
    }

    suspend fun saveNewScriptRevision(
        projectId: Long,
        versionLabel: String,
        hook: String,
        content: String,
        targetDurationMinutes: Int,
        notes: String = "",
        approve: Boolean = false
    ): Long = db.withTransaction {
        if (approve) workspaceDao.clearApprovedScripts(projectId)
        val id = workspaceDao.insertScript(
            ScriptRevisionEntity(
                projectId = projectId,
                versionLabel = versionLabel,
                hook = hook,
                content = content,
                targetDurationMinutes = targetDurationMinutes,
                notes = notes,
                isApproved = approve,
                createdAt = System.currentTimeMillis()
            )
        )
        projectDao.touchProject(projectId)
        id
    }

    suspend fun approveScript(projectId: Long, revision: ScriptRevisionEntity) = db.withTransaction {
        workspaceDao.clearApprovedScripts(projectId)
        workspaceDao.updateScript(revision.copy(isApproved = true))
        projectDao.touchProject(projectId)
    }

    suspend fun updateScriptRevision(revision: ScriptRevisionEntity) {
        workspaceDao.updateScript(revision)
        projectDao.touchProject(revision.projectId)
    }

    suspend fun deleteScriptRevision(projectId: Long, id: Long) {
        workspaceDao.deleteScriptById(id)
        projectDao.touchProject(projectId)
    }

    suspend fun replaceStoryboard(projectId: Long, scenes: List<StoryboardSceneEntity>) = db.withTransaction {
        workspaceDao.deleteAllScenesForProject(projectId)
        val numbered = scenes.mapIndexed { idx, s ->
            s.copy(id = 0, projectId = projectId, sceneNumber = idx + 1, updatedAt = System.currentTimeMillis())
        }
        workspaceDao.insertScenes(numbered)
        projectDao.touchProject(projectId)
    }

    suspend fun saveScene(scene: StoryboardSceneEntity): Long {
        val id = if (scene.id == 0L) {
            workspaceDao.insertScene(scene.copy(updatedAt = System.currentTimeMillis()))
        } else {
            workspaceDao.updateScene(scene.copy(updatedAt = System.currentTimeMillis()))
            scene.id
        }
        projectDao.touchProject(scene.projectId)
        return id
    }

    suspend fun deleteScene(projectId: Long, sceneId: Long) = db.withTransaction {
        workspaceDao.deleteSceneById(sceneId)
        val remaining = workspaceDao.getScenesOnce(projectId).mapIndexed { idx, s ->
            s.copy(sceneNumber = idx + 1)
        }
        workspaceDao.updateScenes(remaining)
        projectDao.touchProject(projectId)
    }

    suspend fun moveScene(projectId: Long, sceneId: Long, direction: Int) = db.withTransaction {
        val list = workspaceDao.getScenesOnce(projectId).toMutableList()
        val index = list.indexOfFirst { it.id == sceneId }
        val target = index + direction
        if (index == -1 || target !in list.indices) return@withTransaction
        val item = list.removeAt(index)
        list.add(target, item)
        workspaceDao.updateScenes(list.mapIndexed { idx, s -> s.copy(sceneNumber = idx + 1) })
        projectDao.touchProject(projectId)
    }

    suspend fun saveTask(task: ProductionTaskEntity): Long {
        val id = if (task.id == 0L) workspaceDao.insertTask(task) else {
            workspaceDao.updateTask(task)
            task.id
        }
        projectDao.touchProject(task.projectId)
        return id
    }

    suspend fun deleteTask(projectId: Long, taskId: Long) {
        workspaceDao.deleteTaskById(taskId)
        projectDao.touchProject(projectId)
    }

    suspend fun generateDefaultChecklistFromStoryboard(projectId: Long) = db.withTransaction {
        val existing = workspaceDao.getTasksOnce(projectId)
        if (existing.isNotEmpty()) return@withTransaction
        val scenes = workspaceDao.getScenesOnce(projectId)
        val tasks = mutableListOf<ProductionTaskEntity>()
        var order = 0
        tasks += ProductionTaskEntity(projectId = projectId, stage = ProductionStage.NARRATION.name, title = "Review final script pronunciation & pacing", sortOrder = order++)
        tasks += ProductionTaskEntity(projectId = projectId, stage = ProductionStage.NARRATION.name, title = "Record or prepare clean English voiceover audio", sortOrder = order++)
        tasks += ProductionTaskEntity(projectId = projectId, stage = ProductionStage.NARRATION.name, title = "Normalize voiceover volume & trim silences", sortOrder = order++)
        if (scenes.isNotEmpty()) {
            scenes.forEach { scene ->
                tasks += ProductionTaskEntity(
                    projectId = projectId,
                    stage = ProductionStage.VISUAL_ASSETS.name,
                    title = "Scene ${scene.sceneNumber}: Source ${scene.assetType}",
                    notes = scene.visualContent.take(120),
                    isCompleted = scene.isAssetAcquired,
                    sortOrder = order++
                )
            }
        } else {
            tasks += ProductionTaskEntity(projectId = projectId, stage = ProductionStage.VISUAL_ASSETS.name, title = "Gather licensed/free visual assets matching script sections", sortOrder = order++)
        }
        tasks += ProductionTaskEntity(projectId = projectId, stage = ProductionStage.MUSIC_SFX.name, title = "Select royalty-free background music bed", sortOrder = order++)
        tasks += ProductionTaskEntity(projectId = projectId, stage = ProductionStage.MUSIC_SFX.name, title = "Prepare subtle transition sound effects", sortOrder = order++)
        tasks += ProductionTaskEntity(projectId = projectId, stage = ProductionStage.EDITING.name, title = "Assemble timeline on PC editor using exported storyboard", sortOrder = order++)
        tasks += ProductionTaskEntity(projectId = projectId, stage = ProductionStage.EDITING.name, title = "Add on-screen callouts, maps, and transitions", sortOrder = order++)
        tasks += ProductionTaskEntity(projectId = projectId, stage = ProductionStage.CAPTIONS.name, title = "Generate and proofread English subtitles / captions", sortOrder = order++)
        tasks += ProductionTaskEntity(projectId = projectId, stage = ProductionStage.THUMBNAIL.name, title = "Design thumbnail with clear contrast and short readable text", sortOrder = order++)
        tasks += ProductionTaskEntity(projectId = projectId, stage = ProductionStage.FINAL_REVIEW.name, title = "Verify all factual claims and attribution notes before upload", sortOrder = order++)
        tasks += ProductionTaskEntity(projectId = projectId, stage = ProductionStage.FINAL_REVIEW.name, title = "Export 1080p MP4 and upload to YouTube Studio", sortOrder = order++)
        workspaceDao.insertTasks(tasks)
        projectDao.touchProject(projectId)
    }

    suspend fun savePublishing(pkg: PublishingPackageEntity) {
        workspaceDao.upsertPublishing(pkg.copy(updatedAt = System.currentTimeMillis()))
        projectDao.touchProject(pkg.projectId)
    }

    suspend fun saveRepurposed(item: RepurposedItemEntity): Long {
        val id = if (item.id == 0L) workspaceDao.insertRepurposed(item) else {
            workspaceDao.updateRepurposed(item)
            item.id
        }
        projectDao.touchProject(item.projectId)
        return id
    }

    suspend fun deleteRepurposed(projectId: Long, id: Long) {
        workspaceDao.deleteRepurposedById(id)
        projectDao.touchProject(projectId)
    }

    suspend fun getFullProjectSnapshot(projectId: Long): FullProjectSnapshot? {
        val project = projectDao.getProjectOnce(projectId) ?: return null
        return FullProjectSnapshot(
            project = project,
            research = workspaceDao.getResearchOnce(projectId),
            creative = workspaceDao.getCreativeOnce(projectId),
            scripts = workspaceDao.getScriptsOnce(projectId),
            scenes = workspaceDao.getScenesOnce(projectId),
            tasks = workspaceDao.getTasksOnce(projectId),
            publishing = workspaceDao.getPublishingOnce(projectId),
            repurposed = workspaceDao.getRepurposedOnce(projectId)
        )
    }

    // Opt-in sample project (only loaded if user explicitly clicks "Load Sample Project")
    suspend fun insertSampleProject(): Long = db.withTransaction {
        val now = System.currentTimeMillis()
        val projectId = projectDao.insertProject(
            VideoProjectEntity(
                title = "Sample: How M-Pesa Changed Everyday Money",
                summary = "A concise explainer exploring the origins and practical impact of mobile money in Kenya. Clearly labelled sample project to preview CreatorForge workflows.",
                pillar = "African Stories",
                status = ProjectStatus.SCRIPTING.name,
                targetDurationMinutes = 3,
                isSample = true,
                createdAt = now,
                updatedAt = now
            )
        )
        workspaceDao.upsertResearch(
            ResearchBriefEntity(
                projectId = projectId,
                background = "SAMPLE BRIEF: M-Pesa launched in Kenya in 2007 as a mobile-phone money transfer service built around basic SMS menus rather than smartphones.",
                keyQuestions = "• What everyday problem made peer-to-peer transfers catch on quickly?\n• How did local agent networks substitute for traditional bank branches?",
                relevantContext = "Verify exact launch month, user statistics, and historical transaction volumes from official Safaricom or Central Bank of Kenya publications before recording.",
                importantClaims = "• [Needs verification] Exact launch date and initial pilot goal.\n• [Needs verification] Any contemporary user count or share of GDP figures.",
                counterpoints = "Include regulatory scrutiny, transaction fee discussions, and challenges faced by unbanked rural users.",
                storyAngles = "1. The SMS-first design constraint that drove accessibility.\n2. How corner-shop agents became human ATMs.",
                interpretationNote = "This sample brief is provided locally for demonstration only. Confirm every figure against primary sources.",
                sourcesJson = JsonListCodec.encodeSources(
                    listOf(
                        ResearchSource(
                            id = UUID.randomUUID().toString(),
                            title = "Add primary source (e.g. Central Bank of Kenya report)",
                            url = "",
                            claimSupported = "Historical adoption statistics",
                            verificationStatus = "Needs Verification",
                            isReviewed = false
                        )
                    )
                ),
                isLiveWebResearched = false,
                isApproved = false,
                updatedAt = now
            )
        )
        workspaceDao.insertScript(
            ScriptRevisionEntity(
                projectId = projectId,
                versionLabel = "Sample v1",
                hook = "Before smartphones were common across East Africa, millions of people started sending money using simple text menus.",
                content = "[OPENING]\nBefore smartphones were common across East Africa, millions of people started sending money using simple text menus.\n\n[CONTEXT]\nThis sample script shows how CreatorForge tracks word count and estimated narration time locally without using AI quota. Replace this draft or generate a tailored script once you approve your research brief.",
                targetDurationMinutes = 3,
                notes = "Sample draft — not fact-checked for publication.",
                isApproved = false,
                createdAt = now
            )
        )
        workspaceDao.insertScenes(
            listOf(
                StoryboardSceneEntity(
                    projectId = projectId,
                    sceneNumber = 1,
                    purpose = "Opening hook",
                    narrationExcerpt = "Before smartphones were common across East Africa...",
                    visualContent = "Simple animated map highlighting Kenya with a classic feature-phone graphic.",
                    assetType = "Motion Graphic / Map",
                    onScreenText = "2007 • Kenya",
                    cameraMotion = "Slow zoom in",
                    transition = "Cross dissolve",
                    audioSuggestion = "Soft warm pulse bed",
                    estimatedSeconds = 12
                )
            )
        )
        workspaceDao.upsertPublishing(
            PublishingPackageEntity(
                projectId = projectId,
                titleOptions = "How SMS Menus Transformed Everyday Money in Kenya\nWhy Mobile Money Scaled Without Smartphones",
                description = "Sample description placeholder. Remember to verify every date, figure, and source before publishing.",
                keywords = "mobile money, Kenya, financial technology, Africa stories",
                hashtags = "#History #Technology #Kenya",
                thumbnailConcepts = "High-contrast feature phone silhouette next to a clean minimal map outline of Kenya.",
                thumbnailText = "NO APP NEEDED",
                publishingChecklistJson = JsonListCodec.encodeChecklist(
                    listOf(
                        ChecklistItem(UUID.randomUUID().toString(), "Verify all factual claims against primary sources", false),
                        ChecklistItem(UUID.randomUUID().toString(), "Proofread English captions", false)
                    )
                )
            )
        )
        projectId
    }

    // Export full backup JSON (strictly excludes any secrets/keys)
    suspend fun exportFullBackupJson(): String = withContext(Dispatchers.Default) {
        val root = JSONObject()
        root.put("app", "CreatorForge")
        root.put("schemaVersion", 1)
        root.put("exportedAt", System.currentTimeMillis())

        val profile = getProfileOnce()
        root.put("channelProfile", JSONObject().apply {
            put("channelName", profile.channelName)
            put("positioning", profile.positioning)
            put("audience", profile.audience)
            put("language", profile.language)
            put("contentPillars", profile.contentPillars)
            put("storytellingStyles", profile.storytellingStyles)
            put("typicalDurationMinutes", profile.typicalDurationMinutes)
            put("formatPreferences", profile.formatPreferences)
            put("toneAndVocabulary", profile.toneAndVocabulary)
            put("visualStylePreferences", profile.visualStylePreferences)
            put("extraInstructions", profile.extraInstructions)
            put("darkModeEnabled", profile.darkModeEnabled)
            put("defaultModel", profile.defaultModel)
        })

        val ideasArr = JSONArray()
        ideaDao.getAllIdeasOnce().forEach { i ->
            ideasArr.put(JSONObject().apply {
                put("title", i.title)
                put("description", i.description)
                put("pillar", i.pillar)
                put("status", i.status)
                put("tags", i.tags)
                put("alternativeAngles", i.alternativeAngles)
                put("audienceQuestions", i.audienceQuestions)
                put("hookIdeas", i.hookIdeas)
                put("isArchived", i.isArchived)
            })
        }
        root.put("ideas", ideasArr)

        val projectsArr = JSONArray()
        projectDao.getAllProjectsOnce().forEach { p ->
            val snap = getFullProjectSnapshot(p.id) ?: return@forEach
            projectsArr.put(JSONObject().apply {
                put("title", p.title)
                put("summary", p.summary)
                put("pillar", p.pillar)
                put("status", p.status)
                put("targetDurationMinutes", p.targetDurationMinutes)
                put("isArchived", p.isArchived)
                snap.research?.let { r ->
                    put("research", JSONObject().apply {
                        put("background", r.background)
                        put("keyQuestions", r.keyQuestions)
                        put("relevantContext", r.relevantContext)
                        put("importantClaims", r.importantClaims)
                        put("counterpoints", r.counterpoints)
                        put("storyAngles", r.storyAngles)
                        put("interpretationNote", r.interpretationNote)
                        put("sourcesJson", r.sourcesJson)
                        put("userNotes", r.userNotes)
                        put("isApproved", r.isApproved)
                    })
                }
                snap.creative?.let { c ->
                    put("creative", JSONObject().apply {
                        put("centralAngle", c.centralAngle)
                        put("intendedAudience", c.intendedAudience)
                        put("storytellingStyle", c.storytellingStyle)
                        put("narrativeStructure", c.narrativeStructure)
                        put("openingHook", c.openingHook)
                        put("keyQuestions", c.keyQuestions)
                        put("transitions", c.transitions)
                        put("conclusion", c.conclusion)
                        put("isApproved", c.isApproved)
                    })
                }
                put("scripts", JSONArray().apply {
                    snap.scripts.forEach { s ->
                        put(JSONObject().apply {
                            put("versionLabel", s.versionLabel)
                            put("hook", s.hook)
                            put("content", s.content)
                            put("targetDurationMinutes", s.targetDurationMinutes)
                            put("notes", s.notes)
                            put("isApproved", s.isApproved)
                        })
                    }
                })
                put("scenes", JSONArray().apply {
                    snap.scenes.forEach { sc ->
                        put(JSONObject().apply {
                            put("sceneNumber", sc.sceneNumber)
                            put("purpose", sc.purpose)
                            put("narrationExcerpt", sc.narrationExcerpt)
                            put("visualContent", sc.visualContent)
                            put("assetType", sc.assetType)
                            put("onScreenText", sc.onScreenText)
                            put("cameraMotion", sc.cameraMotion)
                            put("transition", sc.transition)
                            put("audioSuggestion", sc.audioSuggestion)
                            put("estimatedSeconds", sc.estimatedSeconds)
                            put("isAssetAcquired", sc.isAssetAcquired)
                        })
                    }
                })
                put("tasks", JSONArray().apply {
                    snap.tasks.forEach { t ->
                        put(JSONObject().apply {
                            put("stage", t.stage)
                            put("title", t.title)
                            put("notes", t.notes)
                            put("isCompleted", t.isCompleted)
                            put("sortOrder", t.sortOrder)
                        })
                    }
                })
                snap.publishing?.let { pub ->
                    put("publishing", JSONObject().apply {
                        put("titleOptions", pub.titleOptions)
                        put("description", pub.description)
                        put("keywords", pub.keywords)
                        put("hashtags", pub.hashtags)
                        put("thumbnailConcepts", pub.thumbnailConcepts)
                        put("thumbnailText", pub.thumbnailText)
                        put("publishingChecklistJson", pub.publishingChecklistJson)
                        put("pinnedComment", pub.pinnedComment)
                    })
                }
                put("repurposed", JSONArray().apply {
                    snap.repurposed.forEach { rp ->
                        put(JSONObject().apply {
                            put("type", rp.type)
                            put("title", rp.title)
                            put("hook", rp.hook)
                            put("body", rp.body)
                            put("ending", rp.ending)
                            put("notes", rp.notes)
                        })
                    }
                })
            })
        }
        root.put("projects", projectsArr)
        root.toString(2)
    }

    suspend fun importBackupJson(rawJson: String): Result<String> = runCatching {
        val root = JSONObject(rawJson)
        require(root.optString("app") == "CreatorForge") {
            "File does not look like a CreatorForge JSON backup."
        }
        var importedIdeas = 0
        var importedProjects = 0
        db.withTransaction {
            root.optJSONObject("channelProfile")?.let { cp ->
                val cur = getProfileOnce()
                profileDao.upsertProfile(
                    cur.copy(
                        channelName = cp.optString("channelName", cur.channelName),
                        positioning = cp.optString("positioning", cur.positioning),
                        audience = cp.optString("audience", cur.audience),
                        language = cp.optString("language", cur.language),
                        contentPillars = cp.optString("contentPillars", cur.contentPillars),
                        storytellingStyles = cp.optString("storytellingStyles", cur.storytellingStyles),
                        typicalDurationMinutes = cp.optInt("typicalDurationMinutes", cur.typicalDurationMinutes),
                        formatPreferences = cp.optString("formatPreferences", cur.formatPreferences),
                        toneAndVocabulary = cp.optString("toneAndVocabulary", cur.toneAndVocabulary),
                        visualStylePreferences = cp.optString("visualStylePreferences", cur.visualStylePreferences),
                        extraInstructions = cp.optString("extraInstructions", cur.extraInstructions),
                        darkModeEnabled = cp.optBoolean("darkModeEnabled", cur.darkModeEnabled),
                        defaultModel = cp.optString("defaultModel", cur.defaultModel),
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
            root.optJSONArray("ideas")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    ideaDao.insertIdea(
                        IdeaEntity(
                            title = o.optString("title", "Untitled Idea"),
                            description = o.optString("description"),
                            pillar = o.optString("pillar", "Science"),
                            status = o.optString("status", "CAPTURED"),
                            tags = o.optString("tags"),
                            alternativeAngles = o.optString("alternativeAngles"),
                            audienceQuestions = o.optString("audienceQuestions"),
                            hookIdeas = o.optString("hookIdeas"),
                            isArchived = o.optBoolean("isArchived", false)
                        )
                    )
                    importedIdeas++
                }
            }
            root.optJSONArray("projects")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val p = arr.getJSONObject(i)
                    val newId = projectDao.insertProject(
                        VideoProjectEntity(
                            title = p.optString("title", "Imported Project"),
                            summary = p.optString("summary"),
                            pillar = p.optString("pillar", "Science"),
                            status = p.optString("status", "DRAFT"),
                            targetDurationMinutes = p.optInt("targetDurationMinutes", 5),
                            isArchived = p.optBoolean("isArchived", false)
                        )
                    )
                    p.optJSONObject("research")?.let { r ->
                        workspaceDao.upsertResearch(
                            ResearchBriefEntity(
                                projectId = newId,
                                background = r.optString("background"),
                                keyQuestions = r.optString("keyQuestions"),
                                relevantContext = r.optString("relevantContext"),
                                importantClaims = r.optString("importantClaims"),
                                counterpoints = r.optString("counterpoints"),
                                storyAngles = r.optString("storyAngles"),
                                interpretationNote = r.optString("interpretationNote"),
                                sourcesJson = r.optString("sourcesJson", "[]"),
                                userNotes = r.optString("userNotes"),
                                isApproved = r.optBoolean("isApproved", false)
                            )
                        )
                    }
                    p.optJSONObject("creative")?.let { c ->
                        workspaceDao.upsertCreative(
                            CreativeBriefEntity(
                                projectId = newId,
                                centralAngle = c.optString("centralAngle"),
                                intendedAudience = c.optString("intendedAudience"),
                                storytellingStyle = c.optString("storytellingStyle", "EXPLANATORY"),
                                narrativeStructure = c.optString("narrativeStructure"),
                                openingHook = c.optString("openingHook"),
                                keyQuestions = c.optString("keyQuestions"),
                                transitions = c.optString("transitions"),
                                conclusion = c.optString("conclusion"),
                                isApproved = c.optBoolean("isApproved", false)
                            )
                        )
                    }
                    p.optJSONArray("scripts")?.let { sArr ->
                        for (j in 0 until sArr.length()) {
                            val s = sArr.getJSONObject(j)
                            workspaceDao.insertScript(
                                ScriptRevisionEntity(
                                    projectId = newId,
                                    versionLabel = s.optString("versionLabel", "v${j + 1}"),
                                    hook = s.optString("hook"),
                                    content = s.optString("content"),
                                    targetDurationMinutes = s.optInt("targetDurationMinutes", 5),
                                    notes = s.optString("notes"),
                                    isApproved = s.optBoolean("isApproved", false)
                                )
                            )
                        }
                    }
                    p.optJSONArray("scenes")?.let { scArr ->
                        val list = (0 until scArr.length()).map { j ->
                            val sc = scArr.getJSONObject(j)
                            StoryboardSceneEntity(
                                projectId = newId,
                                sceneNumber = sc.optInt("sceneNumber", j + 1),
                                purpose = sc.optString("purpose"),
                                narrationExcerpt = sc.optString("narrationExcerpt"),
                                visualContent = sc.optString("visualContent"),
                                assetType = sc.optString("assetType", "Stock / Archival Visual"),
                                onScreenText = sc.optString("onScreenText"),
                                cameraMotion = sc.optString("cameraMotion"),
                                transition = sc.optString("transition", "Cut"),
                                audioSuggestion = sc.optString("audioSuggestion"),
                                estimatedSeconds = sc.optInt("estimatedSeconds", 15),
                                isAssetAcquired = sc.optBoolean("isAssetAcquired", false)
                            )
                        }
                        if (list.isNotEmpty()) workspaceDao.insertScenes(list)
                    }
                    p.optJSONArray("tasks")?.let { tArr ->
                        val list = (0 until tArr.length()).map { j ->
                            val t = tArr.getJSONObject(j)
                            ProductionTaskEntity(
                                projectId = newId,
                                stage = t.optString("stage", "EDITING"),
                                title = t.optString("title"),
                                notes = t.optString("notes"),
                                isCompleted = t.optBoolean("isCompleted", false),
                                sortOrder = t.optInt("sortOrder", j)
                            )
                        }
                        if (list.isNotEmpty()) workspaceDao.insertTasks(list)
                    }
                    p.optJSONObject("publishing")?.let { pub ->
                        workspaceDao.upsertPublishing(
                            PublishingPackageEntity(
                                projectId = newId,
                                titleOptions = pub.optString("titleOptions"),
                                description = pub.optString("description"),
                                keywords = pub.optString("keywords"),
                                hashtags = pub.optString("hashtags"),
                                thumbnailConcepts = pub.optString("thumbnailConcepts"),
                                thumbnailText = pub.optString("thumbnailText"),
                                publishingChecklistJson = pub.optString("publishingChecklistJson", "[]"),
                                pinnedComment = pub.optString("pinnedComment")
                            )
                        )
                    }
                    p.optJSONArray("repurposed")?.let { rpArr ->
                        for (j in 0 until rpArr.length()) {
                            val rp = rpArr.getJSONObject(j)
                            workspaceDao.insertRepurposed(
                                RepurposedItemEntity(
                                    projectId = newId,
                                    type = rp.optString("type", "SHORT_CONCEPT"),
                                    title = rp.optString("title"),
                                    hook = rp.optString("hook"),
                                    body = rp.optString("body"),
                                    ending = rp.optString("ending"),
                                    notes = rp.optString("notes")
                                )
                            )
                        }
                    }
                    importedProjects++
                }
            }
        }
        "Imported $importedProjects project(s) and $importedIdeas idea(s)."
    }

    suspend fun clearAllLocalData() = withContext(Dispatchers.IO) {
        db.clearAllTables()
        profileDao.upsertProfile(ChannelProfileEntity())
    }
}
