package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import org.json.JSONArray
import org.json.JSONObject

@Entity(tableName = "channel_profile")
data class ChannelProfileEntity(
    @PrimaryKey val id: Int = 1,
    val channelName: String = "",
    val positioning: String = "Discover the stories, science, technology and history that explain our world.",
    val audience: String = "Curious Kenyan and international viewers interested in clear, fact-checked explainers.",
    val language: String = "English",
    val contentPillars: String = "Science, Technology & AI, History, Business & Economics, African Stories, Fascinating Discoveries",
    val storytellingStyles: String = "Explanatory, Documentary, Historical, Curiosity-Led",
    val typicalDurationMinutes: Int = 5,
    val formatPreferences: String = "Long-form 2–7 minutes narrated faceless videos plus YouTube Shorts adaptations (under 60s).",
    val toneAndVocabulary: String = "Clear, engaging, grounded, accessible English. Avoid hype, clickbait, and unnecessary jargon.",
    val visualStylePreferences: String = "Clean archival imagery, maps, diagrams, subtle motion graphics, and practical free-first visuals editable on Windows PC.",
    val extraInstructions: String = "Prioritize accuracy. Separate confirmed facts from assumptions. Research may span Kenya, Africa, and international perspectives.",
    val darkModeEnabled: Boolean = true,
    val defaultModel: String = "gemini-4-hydrogen",
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun pillarsList(): List<String> =
        contentPillars.split(",").map { it.trim() }.filter { it.isNotEmpty() }
}

@Entity(tableName = "ideas")
data class IdeaEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val pillar: String = "Science",
    val status: String = "CAPTURED",
    val tags: String = "",
    val alternativeAngles: String = "",
    val audienceQuestions: String = "",
    val hookIdeas: String = "",
    val linkedProjectId: Long? = null,
    val isArchived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun tagsList(): List<String> =
        tags.split(",").map { it.trim() }.filter { it.isNotEmpty() }
}

@Entity(tableName = "video_projects")
data class VideoProjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val summary: String = "",
    val sourceIdeaId: Long? = null,
    val pillar: String = "Science",
    val status: String = "DRAFT",
    val targetDurationMinutes: Int = 5,
    val lastTab: String = "OVERVIEW",
    val isSample: Boolean = false,
    val isArchived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "research_briefs",
    foreignKeys = [
        ForeignKey(
            entity = VideoProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class ResearchBriefEntity(
    @PrimaryKey val projectId: Long,
    val background: String = "",
    val keyQuestions: String = "",
    val relevantContext: String = "",
    val importantClaims: String = "",
    val counterpoints: String = "",
    val storyAngles: String = "",
    val interpretationNote: String = "",
    val sourcesJson: String = "[]",
    val userNotes: String = "",
    val isLiveWebResearched: Boolean = false,
    val isApproved: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "creative_briefs",
    foreignKeys = [
        ForeignKey(
            entity = VideoProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class CreativeBriefEntity(
    @PrimaryKey val projectId: Long,
    val centralAngle: String = "",
    val intendedAudience: String = "",
    val storytellingStyle: String = "EXPLANATORY",
    val narrativeStructure: String = "",
    val openingHook: String = "",
    val keyQuestions: String = "",
    val transitions: String = "",
    val conclusion: String = "",
    val isApproved: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "script_revisions",
    foreignKeys = [
        ForeignKey(
            entity = VideoProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("projectId")]
)
data class ScriptRevisionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectId: Long,
    val versionLabel: String = "v1",
    val hook: String = "",
    val content: String = "",
    val targetDurationMinutes: Int = 5,
    val notes: String = "",
    val isApproved: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "storyboard_scenes",
    foreignKeys = [
        ForeignKey(
            entity = VideoProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("projectId")]
)
data class StoryboardSceneEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectId: Long,
    val sceneNumber: Int,
    val purpose: String = "",
    val narrationExcerpt: String = "",
    val visualContent: String = "",
    val assetType: String = "Stock / Archival Visual",
    val onScreenText: String = "",
    val cameraMotion: String = "",
    val transition: String = "Cut",
    val audioSuggestion: String = "",
    val estimatedSeconds: Int = 15,
    val isAssetAcquired: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "production_tasks",
    foreignKeys = [
        ForeignKey(
            entity = VideoProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("projectId")]
)
data class ProductionTaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectId: Long,
    val stage: String = "EDITING",
    val title: String,
    val notes: String = "",
    val isCompleted: Boolean = false,
    val sortOrder: Int = 0
)

@Entity(
    tableName = "publishing_packages",
    foreignKeys = [
        ForeignKey(
            entity = VideoProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class PublishingPackageEntity(
    @PrimaryKey val projectId: Long,
    val titleOptions: String = "",
    val description: String = "",
    val keywords: String = "",
    val hashtags: String = "",
    val thumbnailConcepts: String = "",
    val thumbnailText: String = "",
    val publishingChecklistJson: String = "[]",
    val pinnedComment: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "repurposed_items",
    foreignKeys = [
        ForeignKey(
            entity = VideoProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("projectId")]
)
data class RepurposedItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectId: Long,
    val type: String = "SHORT_CONCEPT",
    val title: String,
    val hook: String = "",
    val body: String = "",
    val ending: String = "",
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

data class ResearchSource(
    val id: String,
    val title: String,
    val url: String = "",
    val claimSupported: String = "",
    val verificationStatus: String = "Unverified",
    val isReviewed: Boolean = false
)

data class ChecklistItem(
    val id: String,
    val label: String,
    val isChecked: Boolean = false
)

object JsonListCodec {
    fun encodeSources(sources: List<ResearchSource>): String {
        val arr = JSONArray()
        sources.forEach { s ->
            arr.put(
                JSONObject().apply {
                    put("id", s.id)
                    put("title", s.title)
                    put("url", s.url)
                    put("claimSupported", s.claimSupported)
                    put("verificationStatus", s.verificationStatus)
                    put("isReviewed", s.isReviewed)
                }
            )
        }
        return arr.toString()
    }

    fun decodeSources(json: String): List<ResearchSource> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                ResearchSource(
                    id = obj.optString("id", i.toString()),
                    title = obj.optString("title"),
                    url = obj.optString("url"),
                    claimSupported = obj.optString("claimSupported"),
                    verificationStatus = obj.optString("verificationStatus", "Unverified"),
                    isReviewed = obj.optBoolean("isReviewed", false)
                )
            }
        }.getOrDefault(emptyList())
    }

    fun encodeChecklist(items: List<ChecklistItem>): String {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("label", item.label)
                    put("isChecked", item.isChecked)
                }
            )
        }
        return arr.toString()
    }

    fun decodeChecklist(json: String): List<ChecklistItem> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                ChecklistItem(
                    id = obj.optString("id", i.toString()),
                    label = obj.optString("label"),
                    isChecked = obj.optBoolean("isChecked", false)
                )
            }
        }.getOrDefault(emptyList())
    }
}

data class FullProjectSnapshot(
    val project: VideoProjectEntity,
    val research: ResearchBriefEntity?,
    val creative: CreativeBriefEntity?,
    val scripts: List<ScriptRevisionEntity>,
    val scenes: List<StoryboardSceneEntity>,
    val tasks: List<ProductionTaskEntity>,
    val publishing: PublishingPackageEntity?,
    val repurposed: List<RepurposedItemEntity>
)
