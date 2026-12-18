package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ChannelProfileDao {
    @Query("SELECT * FROM channel_profile WHERE id = 1")
    fun observeProfile(): Flow<ChannelProfileEntity?>

    @Query("SELECT * FROM channel_profile WHERE id = 1")
    suspend fun getProfileOnce(): ChannelProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: ChannelProfileEntity)
}

@Dao
interface IdeaDao {
    @Query("SELECT * FROM ideas ORDER BY updatedAt DESC")
    fun observeAllIdeas(): Flow<List<IdeaEntity>>

    @Query("SELECT * FROM ideas WHERE isArchived = 0 ORDER BY updatedAt DESC")
    fun observeActiveIdeas(): Flow<List<IdeaEntity>>

    @Query("SELECT * FROM ideas WHERE id = :id")
    suspend fun getIdeaById(id: Long): IdeaEntity?

    @Query("SELECT * FROM ideas")
    suspend fun getAllIdeasOnce(): List<IdeaEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertIdea(idea: IdeaEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertIdeas(ideas: List<IdeaEntity>)

    @Update
    suspend fun updateIdea(idea: IdeaEntity)

    @Delete
    suspend fun deleteIdea(idea: IdeaEntity)

    @Query("DELETE FROM ideas WHERE id = :id")
    suspend fun deleteIdeaById(id: Long)
}

@Dao
interface ProjectDao {
    @Query("SELECT * FROM video_projects ORDER BY updatedAt DESC")
    fun observeAllProjects(): Flow<List<VideoProjectEntity>>

    @Query("SELECT * FROM video_projects WHERE isArchived = 0 ORDER BY updatedAt DESC")
    fun observeActiveProjects(): Flow<List<VideoProjectEntity>>

    @Query("SELECT * FROM video_projects WHERE id = :id")
    fun observeProject(id: Long): Flow<VideoProjectEntity?>

    @Query("SELECT * FROM video_projects WHERE id = :id")
    suspend fun getProjectOnce(id: Long): VideoProjectEntity?

    @Query("SELECT * FROM video_projects ORDER BY updatedAt DESC")
    suspend fun getAllProjectsOnce(): List<VideoProjectEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProject(project: VideoProjectEntity): Long

    @Update
    suspend fun updateProject(project: VideoProjectEntity)

    @Query("DELETE FROM video_projects WHERE id = :id")
    suspend fun deleteProjectById(id: Long)

    @Query("UPDATE video_projects SET updatedAt = :timestamp WHERE id = :id")
    suspend fun touchProject(id: Long, timestamp: Long = System.currentTimeMillis())
}

@Dao
interface WorkspaceDao {
    // Research
    @Query("SELECT * FROM research_briefs WHERE projectId = :projectId")
    fun observeResearch(projectId: Long): Flow<ResearchBriefEntity?>

    @Query("SELECT * FROM research_briefs WHERE projectId = :projectId")
    suspend fun getResearchOnce(projectId: Long): ResearchBriefEntity?

    @Query("SELECT * FROM research_briefs")
    fun observeAllResearch(): Flow<List<ResearchBriefEntity>>

    @Query("SELECT * FROM research_briefs")
    suspend fun getAllResearchOnce(): List<ResearchBriefEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertResearch(brief: ResearchBriefEntity)

    // Creative
    @Query("SELECT * FROM creative_briefs WHERE projectId = :projectId")
    fun observeCreative(projectId: Long): Flow<CreativeBriefEntity?>

    @Query("SELECT * FROM creative_briefs WHERE projectId = :projectId")
    suspend fun getCreativeOnce(projectId: Long): CreativeBriefEntity?

    @Query("SELECT * FROM creative_briefs")
    suspend fun getAllCreativeOnce(): List<CreativeBriefEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCreative(brief: CreativeBriefEntity)

    // Scripts
    @Query("SELECT * FROM script_revisions WHERE projectId = :projectId ORDER BY createdAt DESC, id DESC")
    fun observeScripts(projectId: Long): Flow<List<ScriptRevisionEntity>>

    @Query("SELECT * FROM script_revisions WHERE projectId = :projectId ORDER BY createdAt DESC, id DESC")
    suspend fun getScriptsOnce(projectId: Long): List<ScriptRevisionEntity>

    @Query("SELECT * FROM script_revisions ORDER BY createdAt DESC")
    fun observeAllScripts(): Flow<List<ScriptRevisionEntity>>

    @Query("SELECT * FROM script_revisions")
    suspend fun getAllScriptsOnce(): List<ScriptRevisionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScript(revision: ScriptRevisionEntity): Long

    @Update
    suspend fun updateScript(revision: ScriptRevisionEntity)

    @Query("UPDATE script_revisions SET isApproved = 0 WHERE projectId = :projectId")
    suspend fun clearApprovedScripts(projectId: Long)

    @Query("DELETE FROM script_revisions WHERE id = :id")
    suspend fun deleteScriptById(id: Long)

    // Storyboard
    @Query("SELECT * FROM storyboard_scenes WHERE projectId = :projectId ORDER BY sceneNumber ASC, id ASC")
    fun observeScenes(projectId: Long): Flow<List<StoryboardSceneEntity>>

    @Query("SELECT * FROM storyboard_scenes WHERE projectId = :projectId ORDER BY sceneNumber ASC, id ASC")
    suspend fun getScenesOnce(projectId: Long): List<StoryboardSceneEntity>

    @Query("SELECT * FROM storyboard_scenes")
    fun observeAllScenes(): Flow<List<StoryboardSceneEntity>>

    @Query("SELECT * FROM storyboard_scenes")
    suspend fun getAllScenesOnce(): List<StoryboardSceneEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScene(scene: StoryboardSceneEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScenes(scenes: List<StoryboardSceneEntity>)

    @Update
    suspend fun updateScene(scene: StoryboardSceneEntity)

    @Update
    suspend fun updateScenes(scenes: List<StoryboardSceneEntity>)

    @Query("DELETE FROM storyboard_scenes WHERE id = :id")
    suspend fun deleteSceneById(id: Long)

    @Query("DELETE FROM storyboard_scenes WHERE projectId = :projectId")
    suspend fun deleteAllScenesForProject(projectId: Long)

    // Production tasks
    @Query("SELECT * FROM production_tasks WHERE projectId = :projectId ORDER BY sortOrder ASC, id ASC")
    fun observeTasks(projectId: Long): Flow<List<ProductionTaskEntity>>

    @Query("SELECT * FROM production_tasks WHERE projectId = :projectId ORDER BY sortOrder ASC, id ASC")
    suspend fun getTasksOnce(projectId: Long): List<ProductionTaskEntity>

    @Query("SELECT * FROM production_tasks")
    suspend fun getAllTasksOnce(): List<ProductionTaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: ProductionTaskEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTasks(tasks: List<ProductionTaskEntity>)

    @Update
    suspend fun updateTask(task: ProductionTaskEntity)

    @Query("DELETE FROM production_tasks WHERE id = :id")
    suspend fun deleteTaskById(id: Long)

    @Query("DELETE FROM production_tasks WHERE projectId = :projectId")
    suspend fun deleteAllTasksForProject(projectId: Long)

    // Publishing
    @Query("SELECT * FROM publishing_packages WHERE projectId = :projectId")
    fun observePublishing(projectId: Long): Flow<PublishingPackageEntity?>

    @Query("SELECT * FROM publishing_packages WHERE projectId = :projectId")
    suspend fun getPublishingOnce(projectId: Long): PublishingPackageEntity?

    @Query("SELECT * FROM publishing_packages")
    suspend fun getAllPublishingOnce(): List<PublishingPackageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPublishing(pkg: PublishingPackageEntity)

    // Repurposed
    @Query("SELECT * FROM repurposed_items WHERE projectId = :projectId ORDER BY createdAt DESC, id DESC")
    fun observeRepurposed(projectId: Long): Flow<List<RepurposedItemEntity>>

    @Query("SELECT * FROM repurposed_items WHERE projectId = :projectId ORDER BY createdAt DESC, id DESC")
    suspend fun getRepurposedOnce(projectId: Long): List<RepurposedItemEntity>

    @Query("SELECT * FROM repurposed_items ORDER BY createdAt DESC")
    fun observeAllRepurposed(): Flow<List<RepurposedItemEntity>>

    @Query("SELECT * FROM repurposed_items")
    suspend fun getAllRepurposedOnce(): List<RepurposedItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRepurposed(item: RepurposedItemEntity): Long

    @Update
    suspend fun updateRepurposed(item: RepurposedItemEntity)

    @Query("DELETE FROM repurposed_items WHERE id = :id")
    suspend fun deleteRepurposedById(id: Long)
}
