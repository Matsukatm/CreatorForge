package com.example.ai

import android.util.Log
import com.example.data.local.ChannelProfileEntity
import com.example.data.local.CreativeBriefEntity
import com.example.data.local.IdeaEntity
import com.example.data.local.PublishingPackageEntity
import com.example.data.local.RepurposedItemEntity
import com.example.data.local.ResearchBriefEntity
import com.example.data.local.StoryboardSceneEntity
import com.example.data.local.VideoProjectEntity
import com.example.data.model.RepurposeType
import com.example.data.model.StorytellingStyle
import com.example.domain.ScriptMetrics
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "CreatorForgeAi"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

const val MODEL_HYDROGEN = "gemini-4-hydrogen"
const val MODEL_FLASH_LITE = "gemini-3.5-flash-lite"

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

data class GeneratedIdeaAngles(
    val alternativeAngles: String,
    val audienceQuestions: String,
    val hookIdeas: String
)

class CreatorForgeAiService {

    private fun buildSystemInstruction(profile: ChannelProfileEntity): String = buildString {
        appendLine("You are the editorial assistant inside CreatorForge, a personal faceless YouTube production studio.")
        if (profile.channelName.isNotBlank()) appendLine("Channel Name: ${profile.channelName}")
        appendLine("Positioning: ${profile.positioning}")
        appendLine("Audience: ${profile.audience}")
        appendLine("Language: ${profile.language}")
        appendLine("Content Pillars: ${profile.contentPillars}")
        appendLine("Format: ${profile.formatPreferences}")
        appendLine("Tone & Vocabulary: ${profile.toneAndVocabulary}")
        appendLine("Visual Style: ${profile.visualStylePreferences}")
        if (profile.extraInstructions.isNotBlank()) appendLine("Extra Rules: ${profile.extraInstructions}")
        appendLine("ACCURACY RULES: Never fabricate URLs, citations, statistics, quotations, or dates. Never guarantee virality or SEO rankings. Clearly label claims needing independent verification. Do not pretend live web search was performed.")
    }

    private fun thinkingLevelFor(modelName: String): ThinkingLevel =
        if (modelName == MODEL_FLASH_LITE) ThinkingLevel.MINIMAL else ThinkingLevel.LOW

    private fun buildModel(
        modelName: String,
        profile: ChannelProfileEntity,
        schema: Schema? = null,
        maxTokens: Int = 4096
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        systemInstruction = content { text(buildSystemInstruction(profile)) },
        generationConfig = generationConfig {
            if (schema != null) {
                responseMimeType = "application/json"
                responseSchema = schema
            }
            maxOutputTokens = maxTokens
            thinkingConfig = thinkingConfig {
                thinkingLevel = thinkingLevelFor(modelName)
            }
        }
    )

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun streamText(
        profile: ChannelProfileEntity,
        prompt: String,
        schema: Schema? = null,
        maxTokens: Int = 4096
    ): String {
        val primaryName = if (profile.defaultModel == MODEL_FLASH_LITE) MODEL_FLASH_LITE else MODEL_HYDROGEN
        val primary = buildModel(primaryName, profile, schema, maxTokens)
        val fallback = buildModel(MODEL_FLASH_LITE, profile, schema, maxTokens)

        suspend fun collect(model: GenerativeModel): String {
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) sb.append(delta)
            }
            return sb.toString().trim()
        }

        val text = if (primaryName == MODEL_FLASH_LITE) {
            withTimeout(FALLBACK_TIMEOUT_MS) { collect(primary) }
        } else {
            try {
                withTimeout(PRIMARY_TIMEOUT_MS) { collect(primary) }
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                Log.w(TAG, "Primary model timed out; failing over to $MODEL_FLASH_LITE", e)
                withTimeout(FALLBACK_TIMEOUT_MS) { collect(fallback) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!isTransientFailure(e)) throw e
                Log.w(TAG, "Primary model transient failure; failing over to $MODEL_FLASH_LITE", e)
                withTimeout(FALLBACK_TIMEOUT_MS) { collect(fallback) }
            }
        }
        if (text.isBlank()) throw IllegalStateException("AI returned an empty response.")
        return text
    }

    fun friendlyErrorMessage(e: Throwable): String {
        if (e is TimeoutCancellationException) {
            return "AI request timed out. Your local work is safe — try again in a moment."
        }
        val msg = e.message.orEmpty()
        val lower = msg.lowercase()
        return when {
            e is QuotaExceededException || "429" in lower || "quota" in lower || "resource_exhausted" in lower ->
                "Gemini free-tier quota or rate limit was reached. Your projects remain saved locally. Wait a little before trying again."
            "app check" in lower || "403" in lower ->
                "AI service authorization (App Check / HTTP 403) failed. Confirm Firebase AI Logic is provisioned for this app."
            "unable to resolve host" in lower || "network" in lower || "failed to connect" in lower ->
                "No internet connection detected. Offline editing, checklists, and exports remain available."
            msg.isNotBlank() -> msg
            else -> "AI generation failed. Your local work has not been modified."
        }
    }

    // 1. Idea Lab — Generate batch of concise video ideas
    suspend fun generateIdeas(
        profile: ChannelProfileEntity,
        topic: String,
        pillar: String,
        existingTitles: List<String>,
        count: Int = 5
    ): List<IdeaEntity> {
        val schema = Schema.obj(
            properties = mapOf(
                "ideas" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "title" to Schema.string("Concise YouTube video title"),
                            "description" to Schema.string("1-2 sentence premise"),
                            "tags" to Schema.string("2-4 comma-separated tags")
                        )
                    )
                )
            )
        )
        val avoid = existingTitles.take(12).joinToString("; ")
        val prompt = buildString {
            appendLine("Generate $count distinct faceless YouTube video ideas.")
            appendLine("Content pillar: $pillar")
            if (topic.isNotBlank()) appendLine("Focus topic or prompt: $topic")
            if (avoid.isNotBlank()) appendLine("Avoid duplicating these existing titles: $avoid")
            appendLine("Keep premises realistic and suited for ${profile.typicalDurationMinutes}-minute narrated videos.")
        }
        val json = JSONObject(streamText(profile, prompt, schema, maxTokens = 4096))
        val arr = json.optJSONArray("ideas") ?: JSONArray()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val title = o.optString("title").trim()
            if (title.isBlank()) return@mapNotNull null
            IdeaEntity(
                title = title,
                description = o.optString("description").trim(),
                pillar = pillar,
                status = "CAPTURED",
                tags = o.optString("tags").trim()
            )
        }
    }

    // 2. Idea Lab — Develop alternative angles, questions, hooks
    suspend fun developIdeaAngles(
        profile: ChannelProfileEntity,
        idea: IdeaEntity
    ): GeneratedIdeaAngles {
        val schema = Schema.obj(
            properties = mapOf(
                "alternativeAngles" to Schema.string("3 bullet-pointed alternative story angles"),
                "audienceQuestions" to Schema.string("3-4 bullet-pointed curious viewer questions"),
                "hookIdeas" to Schema.string("3 concise opening hook lines")
            )
        )
        val prompt = "Idea title: ${idea.title}\nPillar: ${idea.pillar}\nDescription: ${idea.description}\nDevelop alternative angles, audience questions, and opening hooks."
        val json = JSONObject(streamText(profile, prompt, schema, maxTokens = 2048))
        return GeneratedIdeaAngles(
            alternativeAngles = json.optString("alternativeAngles").trim(),
            audienceQuestions = json.optString("audienceQuestions").trim(),
            hookIdeas = json.optString("hookIdeas").trim()
        )
    }

    // 3. Research Studio — Preliminary research brief (no live web search claimed)
    suspend fun generateResearchBrief(
        profile: ChannelProfileEntity,
        project: VideoProjectEntity
    ): ResearchBriefEntity {
        val schema = Schema.obj(
            properties = mapOf(
                "background" to Schema.string("Concise neutral background context; mark uncertain specifics"),
                "keyQuestions" to Schema.string("Bullet list of essential questions to investigate"),
                "relevantContext" to Schema.string("Kenya, Africa, and global context where genuinely relevant"),
                "importantClaims" to Schema.string("Bullet list of claims/facts labelled [Verify] requiring independent confirmation"),
                "counterpoints" to Schema.string("Competing interpretations, caveats, or limitations"),
                "storyAngles" to Schema.string("2-3 compelling narrative angles"),
                "interpretationNote" to Schema.string("Clear separation of AI synthesis/assumptions vs facts requiring primary sources")
            )
        )
        val prompt = """
            Create a preliminary research plan and brief (NOT live web-verified research) for this video:
            Title: ${project.title}
            Pillar: ${project.pillar}
            Summary: ${project.summary}
            Target length: ~${project.targetDurationMinutes} minutes.
            Do NOT fabricate URLs, exact statistics, quotes, or citations. Prefix specific dates/numbers that need confirmation with [Verify].
        """.trimIndent()
        val json = JSONObject(streamText(profile, prompt, schema, maxTokens = 4096))
        return ResearchBriefEntity(
            projectId = project.id,
            background = json.optString("background").trim(),
            keyQuestions = json.optString("keyQuestions").trim(),
            relevantContext = json.optString("relevantContext").trim(),
            importantClaims = json.optString("importantClaims").trim(),
            counterpoints = json.optString("counterpoints").trim(),
            storyAngles = json.optString("storyAngles").trim(),
            interpretationNote = json.optString("interpretationNote").trim(),
            sourcesJson = "[]",
            isLiveWebResearched = false,
            isApproved = false
        )
    }

    // 4. Creative Development
    suspend fun generateCreativeBrief(
        profile: ChannelProfileEntity,
        project: VideoProjectEntity,
        research: ResearchBriefEntity?,
        style: StorytellingStyle,
        sectionOnly: String? = null
    ): CreativeBriefEntity {
        if (sectionOnly != null) {
            val prompt = """
                Video: ${project.title} (${project.targetDurationMinutes} min, ${style.label} style)
                Research summary: ${research?.background?.take(500).orEmpty()}
                Regenerate ONLY the "$sectionOnly" section in plain, engaging text (no markdown headers).
            """.trimIndent()
            val text = streamText(profile, prompt, schema = null, maxTokens = 1024)
            return CreativeBriefEntity(projectId = project.id, storytellingStyle = style.name, centralAngle = text)
        }
        val schema = Schema.obj(
            properties = mapOf(
                "centralAngle" to Schema.string("One sharp sentence defining the video's main angle"),
                "intendedAudience" to Schema.string("Specific viewer segment"),
                "narrativeStructure" to Schema.string("Beat-by-beat outline matching ~${project.targetDurationMinutes} minutes"),
                "openingHook" to Schema.string("First 15-20 seconds spoken hook"),
                "keyQuestions" to Schema.string("Core questions guiding the viewer"),
                "transitions" to Schema.string("Short bridge lines between beats"),
                "conclusion" to Schema.string("Thoughtful takeaway and closing line")
            )
        )
        val prompt = """
            Build a creative brief using the ${style.label} storytelling approach (${style.description}).
            Title: ${project.title}
            Summary: ${project.summary}
            Target length: ~${project.targetDurationMinutes} min.
            Research context: ${research?.background?.take(600).orEmpty()}
            Story angles: ${research?.storyAngles?.take(400).orEmpty()}
        """.trimIndent()
        val json = JSONObject(streamText(profile, prompt, schema, maxTokens = 4096))
        return CreativeBriefEntity(
            projectId = project.id,
            centralAngle = json.optString("centralAngle").trim(),
            intendedAudience = json.optString("intendedAudience").trim(),
            storytellingStyle = style.name,
            narrativeStructure = json.optString("narrativeStructure").trim(),
            openingHook = json.optString("openingHook").trim(),
            keyQuestions = json.optString("keyQuestions").trim(),
            transitions = json.optString("transitions").trim(),
            conclusion = json.optString("conclusion").trim(),
            isApproved = false
        )
    }

    // 5. Script Studio — Full narration script
    suspend fun generateScript(
        profile: ChannelProfileEntity,
        project: VideoProjectEntity,
        research: ResearchBriefEntity?,
        creative: CreativeBriefEntity?,
        targetMinutes: Int
    ): Pair<String, String> {
        val targetWords = targetMinutes * ScriptMetrics.DEFAULT_WORDS_PER_MINUTE
        val schema = Schema.obj(
            properties = mapOf(
                "hook" to Schema.string("Opening 1-2 sentence narration hook"),
                "scriptBody" to Schema.string("Complete narrated script organized with clean [SECTION] labels, no stage directions that should be spoken")
            )
        )
        val prompt = """
            Write a narrated English faceless YouTube script targeting ~$targetMinutes minutes (~$targetWords words at ${ScriptMetrics.DEFAULT_WORDS_PER_MINUTE} wpm).
            Title: ${project.title}
            Summary: ${project.summary}
            Central angle: ${creative?.centralAngle.orEmpty()}
            Style: ${creative?.storytellingStyle ?: "EXPLANATORY"}
            Structure: ${creative?.narrativeStructure?.take(600).orEmpty()}
            Opening hook guidance: ${creative?.openingHook.orEmpty()}
            Research background: ${research?.background?.take(900).orEmpty()}
            Claims needing care: ${research?.importantClaims?.take(600).orEmpty()}
            Do NOT invent facts, quotes, or statistics not supported by the research brief. Add [VERIFY] inline if uncertain.
        """.trimIndent()
        val json = JSONObject(streamText(profile, prompt, schema, maxTokens = 8192))
        return json.optString("hook").trim() to json.optString("scriptBody").trim()
    }

    suspend fun rewriteScriptText(
        profile: ChannelProfileEntity,
        projectTitle: String,
        sourceText: String,
        instruction: String
    ): String {
        val prompt = """
            Project: $projectTitle
            Rewrite task: $instruction
            Preserve all factual meaning — do not invent new claims or numbers.
            Return only the rewritten narration text.

            Source text:
            $sourceText
        """.trimIndent()
        return streamText(profile, prompt, schema = null, maxTokens = 4096)
    }

    // 6. Storyboard Studio — Full storyboard from script
    suspend fun generateStoryboard(
        profile: ChannelProfileEntity,
        project: VideoProjectEntity,
        scriptText: String
    ): List<StoryboardSceneEntity> {
        val sceneSchema = Schema.obj(
            properties = mapOf(
                "purpose" to Schema.string("Short purpose of scene"),
                "narrationExcerpt" to Schema.string("Short matching line from the script"),
                "visualContent" to Schema.string("Specific visual suggestion (not claiming media exists)"),
                "assetType" to Schema.string("e.g. Archival Photo, Map Graphic, Stock B-Roll, Diagram, Text Card"),
                "onScreenText" to Schema.string("Short on-screen callout or empty"),
                "cameraMotion" to Schema.string("e.g. Slow zoom in, Static, Pan left"),
                "transition" to Schema.string("e.g. Cut, Cross dissolve, Match cut"),
                "audioSuggestion" to Schema.string("Subtle music/SFX cue"),
                "estimatedSeconds" to Schema.integer("Estimated duration in seconds")
            )
        )
        val schema = Schema.obj(
            properties = mapOf("scenes" to Schema.array(items = sceneSchema))
        )
        val prompt = """
            Break this narration script for "${project.title}" (~${project.targetDurationMinutes} min) into a practical scene-by-scene visual storyboard editable on a Windows PC using free-first tools.
            Keep scene count practical (6 to 14 scenes). Visuals are suggestions only.
            Script:
            ${scriptText.take(4500)}
        """.trimIndent()
        val json = JSONObject(streamText(profile, prompt, schema, maxTokens = 8192))
        val arr = json.optJSONArray("scenes") ?: JSONArray()
        return (0 until arr.length()).mapIndexedNotNull { idx, i ->
            val o = arr.optJSONObject(i) ?: return@mapIndexedNotNull null
            StoryboardSceneEntity(
                projectId = project.id,
                sceneNumber = idx + 1,
                purpose = o.optString("purpose").trim(),
                narrationExcerpt = o.optString("narrationExcerpt").trim(),
                visualContent = o.optString("visualContent").trim(),
                assetType = o.optString("assetType", "Stock / Archival Visual").trim(),
                onScreenText = o.optString("onScreenText").trim(),
                cameraMotion = o.optString("cameraMotion").trim(),
                transition = o.optString("transition", "Cut").trim(),
                audioSuggestion = o.optString("audioSuggestion").trim(),
                estimatedSeconds = o.optInt("estimatedSeconds", 15).coerceIn(3, 120),
                isAssetAcquired = false
            )
        }
    }

    suspend fun regenerateSingleScene(
        profile: ChannelProfileEntity,
        projectTitle: String,
        existingScene: StoryboardSceneEntity
    ): StoryboardSceneEntity {
        val schema = Schema.obj(
            properties = mapOf(
                "purpose" to Schema.string("Short purpose"),
                "visualContent" to Schema.string("Fresh practical visual suggestion"),
                "assetType" to Schema.string("Asset type"),
                "onScreenText" to Schema.string("Short on-screen text"),
                "cameraMotion" to Schema.string("Camera/motion cue"),
                "transition" to Schema.string("Transition"),
                "audioSuggestion" to Schema.string("Music/SFX cue"),
                "estimatedSeconds" to Schema.integer("Estimated seconds")
            )
        )
        val prompt = """
            Video: $projectTitle
            Provide a fresh alternative visual plan for Scene ${existingScene.sceneNumber}.
            Narration excerpt: ${existingScene.narrationExcerpt}
            Previous purpose: ${existingScene.purpose}
        """.trimIndent()
        val o = JSONObject(streamText(profile, prompt, schema, maxTokens = 1024))
        return existingScene.copy(
            purpose = o.optString("purpose", existingScene.purpose).trim(),
            visualContent = o.optString("visualContent", existingScene.visualContent).trim(),
            assetType = o.optString("assetType", existingScene.assetType).trim(),
            onScreenText = o.optString("onScreenText").trim(),
            cameraMotion = o.optString("cameraMotion").trim(),
            transition = o.optString("transition", "Cut").trim(),
            audioSuggestion = o.optString("audioSuggestion").trim(),
            estimatedSeconds = o.optInt("estimatedSeconds", existingScene.estimatedSeconds).coerceIn(3, 120),
            isAssetAcquired = false
        )
    }

    // 7. YouTube Publishing Package
    suspend fun generatePublishingPackage(
        profile: ChannelProfileEntity,
        project: VideoProjectEntity,
        scriptExcerpt: String
    ): PublishingPackageEntity {
        val schema = Schema.obj(
            properties = mapOf(
                "titleOptions" to Schema.string("5 honest, curiosity-worthy titles (one per line, no clickbait)"),
                "description" to Schema.string("Concise accurate YouTube description without misleading claims"),
                "keywords" to Schema.string("8-12 comma-separated search keywords"),
                "hashtags" to Schema.string("3-5 hashtags separated by spaces"),
                "thumbnailConcepts" to Schema.string("3 concrete visual thumbnail concepts (one per line)"),
                "thumbnailText" to Schema.string("3 short 2-4 word thumbnail text options"),
                "pinnedComment" to Schema.string("1 thoughtful viewer question for a pinned comment")
            )
        )
        val prompt = """
            Create a grounded YouTube publishing package for "${project.title}" (${project.pillar}).
            Do NOT claim titles guarantee views, ranking, or virality. Keep descriptions accurate to the script.
            Script excerpt: ${scriptExcerpt.take(2200)}
        """.trimIndent()
        val o = JSONObject(streamText(profile, prompt, schema, maxTokens = 4096))
        return PublishingPackageEntity(
            projectId = project.id,
            titleOptions = o.optString("titleOptions").trim(),
            description = o.optString("description").trim(),
            keywords = o.optString("keywords").trim(),
            hashtags = o.optString("hashtags").trim(),
            thumbnailConcepts = o.optString("thumbnailConcepts").trim(),
            thumbnailText = o.optString("thumbnailText").trim(),
            pinnedComment = o.optString("pinnedComment").trim()
        )
    }

    // 8. Content Repurposing (Shorts & captions)
    suspend fun generateRepurposedItems(
        profile: ChannelProfileEntity,
        project: VideoProjectEntity,
        scriptText: String,
        targetType: RepurposeType
    ): List<RepurposedItemEntity> {
        val schema = Schema.obj(
            properties = mapOf(
                "items" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "title" to Schema.string("Short title"),
                            "hook" to Schema.string("Opening line"),
                            "body" to Schema.string("Concise body text"),
                            "ending" to Schema.string("Closing line or call to watch full video"),
                            "notes" to Schema.string("Optional visual or tone note")
                        )
                    )
                )
            )
        )
        val prompt = """
            From the script for "${project.title}", generate 3 ${targetType.label} items.
            Preserve factual consistency — do not invent new facts not in the script.
            Keep YouTube Shorts scripts under 55 seconds spoken.
            Script excerpt:
            ${scriptText.take(3000)}
        """.trimIndent()
        val json = JSONObject(streamText(profile, prompt, schema, maxTokens = 4096))
        val arr = json.optJSONArray("items") ?: JSONArray()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val title = o.optString("title").trim()
            if (title.isBlank()) return@mapNotNull null
            RepurposedItemEntity(
                projectId = project.id,
                type = targetType.name,
                title = title,
                hook = o.optString("hook").trim(),
                body = o.optString("body").trim(),
                ending = o.optString("ending").trim(),
                notes = o.optString("notes").trim()
            )
        }
    }
}
