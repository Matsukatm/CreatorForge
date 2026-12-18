package com.example.domain

import com.example.data.local.FullProjectSnapshot
import com.example.data.local.JsonListCodec
import com.example.data.local.ResearchBriefEntity
import com.example.data.local.ScriptRevisionEntity
import com.example.data.local.StoryboardSceneEntity
import com.example.data.model.ProductionStage
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object ProjectExporter {

    fun formatScriptTxt(projectTitle: String, revision: ScriptRevisionEntity): String {
        val words = ScriptMetrics.countWords(revision.content)
        val estSecs = ScriptMetrics.estimateDurationSeconds(words)
        return buildString {
            appendLine(projectTitle.uppercase())
            appendLine("Version: ${revision.versionLabel}${if (revision.isApproved) " (APPROVED)" else ""}")
            appendLine("Target Duration: ~${revision.targetDurationMinutes} min")
            appendLine("Estimated Spoken Duration (at ${ScriptMetrics.DEFAULT_WORDS_PER_MINUTE} wpm): ~${ScriptMetrics.formatDuration(estSecs)} ($words words)")
            if (revision.notes.isNotBlank()) {
                appendLine("Notes: ${revision.notes}")
            }
            appendLine("------------------------------------------------------------")
            if (revision.hook.isNotBlank()) {
                appendLine("HOOK:")
                appendLine(revision.hook.trim())
                appendLine()
            }
            appendLine(revision.content.trim())
        }
    }

    fun formatResearchMarkdown(projectTitle: String, brief: ResearchBriefEntity): String = buildString {
        appendLine("# Research Brief: $projectTitle")
        appendLine()
        appendLine("> **Verification Notice:** ${if (brief.isLiveWebResearched) "Contains web-retrieved sources." else "AI-generated preliminary research plan without live web search. Verify all claims, dates, and numbers independently before publishing."}")
        appendLine("> **Approved:** ${if (brief.isApproved) "Yes" else "Not yet"}")
        appendLine()
        if (brief.background.isNotBlank()) appendLine("## Background\n${brief.background}\n")
        if (brief.keyQuestions.isNotBlank()) appendLine("## Key Questions\n${brief.keyQuestions}\n")
        if (brief.relevantContext.isNotBlank()) appendLine("## Relevant Context\n${brief.relevantContext}\n")
        if (brief.importantClaims.isNotBlank()) appendLine("## Important Claims (Verify Before Publishing)\n${brief.importantClaims}\n")
        if (brief.counterpoints.isNotBlank()) appendLine("## Counterpoints & Nuance\n${brief.counterpoints}\n")
        if (brief.storyAngles.isNotBlank()) appendLine("## Potential Story Angles\n${brief.storyAngles}\n")
        if (brief.interpretationNote.isNotBlank()) appendLine("## AI Interpretation & Assumptions\n${brief.interpretationNote}\n")
        val sources = JsonListCodec.decodeSources(brief.sourcesJson)
        appendLine("## Sources (${sources.size})")
        if (sources.isEmpty()) {
            appendLine("_No sources recorded yet._")
        } else {
            sources.forEachIndexed { idx, s ->
                val mark = if (s.isReviewed) "[x]" else "[ ]"
                appendLine("- $mark **${idx + 1}. ${s.title}** (${s.verificationStatus})")
                if (s.url.isNotBlank()) appendLine("  - URL: ${s.url}")
                if (s.claimSupported.isNotBlank()) appendLine("  - Supports: ${s.claimSupported}")
            }
        }
        if (brief.userNotes.isNotBlank()) {
            appendLine()
            appendLine("## Creator Notes\n${brief.userNotes}")
        }
    }

    fun formatStoryboardMarkdown(projectTitle: String, scenes: List<StoryboardSceneEntity>): String = buildString {
        val totalSeconds = scenes.sumOf { it.estimatedSeconds }
        appendLine("# Storyboard: $projectTitle")
        appendLine()
        appendLine("_Scenes: ${scenes.size} | Estimated total: ~${ScriptMetrics.formatDuration(totalSeconds)} | Visual suggestions only — no media files are bundled._")
        appendLine()
        scenes.forEach { sc ->
            appendLine("## Scene ${sc.sceneNumber}: ${sc.purpose.ifBlank { "Untitled" }} (~${sc.estimatedSeconds}s)")
            if (sc.narrationExcerpt.isNotBlank()) appendLine("- **Narration:** ${sc.narrationExcerpt}")
            if (sc.visualContent.isNotBlank()) appendLine("- **Suggested Visual:** ${sc.visualContent}")
            appendLine("- **Asset Type:** ${sc.assetType} (${if (sc.isAssetAcquired) "Acquired" else "Suggested / Not yet sourced"})")
            if (sc.onScreenText.isNotBlank()) appendLine("- **On-Screen Text:** ${sc.onScreenText}")
            if (sc.cameraMotion.isNotBlank()) appendLine("- **Camera / Motion:** ${sc.cameraMotion}")
            if (sc.transition.isNotBlank()) appendLine("- **Transition:** ${sc.transition}")
            if (sc.audioSuggestion.isNotBlank()) appendLine("- **Audio / SFX:** ${sc.audioSuggestion}")
            appendLine()
        }
        appendLine("## Visual Asset Checklist")
        scenes.forEach { sc ->
            val mark = if (sc.isAssetAcquired) "[x]" else "[ ]"
            appendLine("- $mark Scene ${sc.sceneNumber} — ${sc.assetType}: ${sc.visualContent.take(100)}")
        }
    }

    fun formatProjectSummaryMarkdown(snapshot: FullProjectSnapshot): String = buildString {
        val p = snapshot.project
        appendLine("# ${p.title}")
        appendLine()
        appendLine("- **Pillar:** ${p.pillar}")
        appendLine("- **Status:** ${p.status}")
        appendLine("- **Target Duration:** ~${p.targetDurationMinutes} minutes")
        if (p.isSample) appendLine("- **Note:** Clearly labelled sample project")
        appendLine()
        if (p.summary.isNotBlank()) {
            appendLine("## Summary")
            appendLine(p.summary)
            appendLine()
        }
        snapshot.creative?.let { c ->
            appendLine("## Creative Brief")
            appendLine("- **Style:** ${c.storytellingStyle}")
            if (c.centralAngle.isNotBlank()) appendLine("- **Central Angle:** ${c.centralAngle}")
            if (c.intendedAudience.isNotBlank()) appendLine("- **Audience:** ${c.intendedAudience}")
            if (c.openingHook.isNotBlank()) appendLine("- **Opening Hook:** ${c.openingHook}")
            if (c.narrativeStructure.isNotBlank()) appendLine("\n### Structure\n${c.narrativeStructure}")
            if (c.keyQuestions.isNotBlank()) appendLine("\n### Key Questions\n${c.keyQuestions}")
            if (c.transitions.isNotBlank()) appendLine("\n### Transitions\n${c.transitions}")
            if (c.conclusion.isNotBlank()) appendLine("\n### Conclusion\n${c.conclusion}")
            appendLine()
        }
        if (snapshot.tasks.isNotEmpty()) {
            val done = snapshot.tasks.count { it.isCompleted }
            appendLine("## Production Checklist ($done/${snapshot.tasks.size} completed)")
            ProductionStage.entries.forEach { stage ->
                val stageTasks = snapshot.tasks.filter { it.stage == stage.name }
                if (stageTasks.isNotEmpty()) {
                    appendLine("### ${stage.label}")
                    stageTasks.forEach { t ->
                        val mark = if (t.isCompleted) "[x]" else "[ ]"
                        appendLine("- $mark ${t.title}${if (t.notes.isNotBlank()) " — ${t.notes}" else ""}")
                    }
                    appendLine()
                }
            }
        }
        snapshot.publishing?.let { pub ->
            appendLine("## YouTube Publishing Package")
            if (pub.titleOptions.isNotBlank()) appendLine("### Title Options\n${pub.titleOptions}\n")
            if (pub.description.isNotBlank()) appendLine("### Description\n${pub.description}\n")
            if (pub.keywords.isNotBlank()) appendLine("### Keywords\n${pub.keywords}\n")
            if (pub.hashtags.isNotBlank()) appendLine("### Hashtags\n${pub.hashtags}\n")
            if (pub.thumbnailText.isNotBlank()) appendLine("### Thumbnail Text\n${pub.thumbnailText}\n")
            if (pub.thumbnailConcepts.isNotBlank()) appendLine("### Thumbnail Concepts\n${pub.thumbnailConcepts}\n")
            if (pub.pinnedComment.isNotBlank()) appendLine("### Pinned Comment Idea\n${pub.pinnedComment}\n")
        }
        if (snapshot.repurposed.isNotEmpty()) {
            appendLine("## Repurposed Content (${snapshot.repurposed.size})")
            snapshot.repurposed.forEach { item ->
                appendLine("### [${item.type}] ${item.title}")
                if (item.hook.isNotBlank()) appendLine("- **Hook:** ${item.hook}")
                if (item.body.isNotBlank()) appendLine("- **Body:** ${item.body}")
                if (item.ending.isNotBlank()) appendLine("- **Ending:** ${item.ending}")
                if (item.notes.isNotBlank()) appendLine("- **Notes:** ${item.notes}")
                appendLine()
            }
        }
        appendLine("---")
        appendLine("_Exported from CreatorForge. This package contains planning text only — no audio, footage, or image media files are included._")
    }

    fun writeProjectZip(snapshot: FullProjectSnapshot, outputStream: OutputStream) {
        val base = ScriptMetrics.sanitizeFileName(snapshot.project.title)
        ZipOutputStream(outputStream).use { zip ->
            fun addText(path: String, content: String) {
                zip.putNextEntry(ZipEntry("$base/$path"))
                zip.write(content.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
            addText("README_EXPORT.txt", buildString {
                appendLine("CreatorForge Desktop Production Package")
                appendLine("Project: ${snapshot.project.title}")
                appendLine("Note: This ZIP contains text planning files only (scripts, research, storyboard, checklists).")
                appendLine("Actual video footage, images, and voiceover audio are not bundled.")
            })
            addText("01_idea_and_brief/project_overview.md", formatProjectSummaryMarkdown(snapshot))
            snapshot.research?.let {
                addText("01_idea_and_brief/research_brief.md", formatResearchMarkdown(snapshot.project.title, it))
            }
            if (snapshot.scripts.isNotEmpty()) {
                val active = snapshot.scripts.firstOrNull { it.isApproved } ?: snapshot.scripts.first()
                addText("02_script/narration_script.txt", formatScriptTxt(snapshot.project.title, active))
                snapshot.scripts.forEachIndexed { idx, rev ->
                    val slug = ScriptMetrics.sanitizeFileName(rev.versionLabel, "v${idx + 1}")
                    addText("02_script/revisions/${idx + 1}_$slug.txt", formatScriptTxt(snapshot.project.title, rev))
                }
            }
            if (snapshot.scenes.isNotEmpty()) {
                addText("03_storyboard/storyboard_and_assets.md", formatStoryboardMarkdown(snapshot.project.title, snapshot.scenes))
            }
            snapshot.publishing?.let { pub ->
                addText("04_production_and_publishing/youtube_package.md", buildString {
                    appendLine("# YouTube Publishing Package: ${snapshot.project.title}")
                    appendLine()
                    if (pub.titleOptions.isNotBlank()) appendLine("## Title Options\n${pub.titleOptions}\n")
                    if (pub.description.isNotBlank()) appendLine("## Description\n${pub.description}\n")
                    if (pub.keywords.isNotBlank()) appendLine("## Keywords\n${pub.keywords}\n")
                    if (pub.hashtags.isNotBlank()) appendLine("## Hashtags\n${pub.hashtags}\n")
                    if (pub.thumbnailText.isNotBlank()) appendLine("## Thumbnail Text\n${pub.thumbnailText}\n")
                    if (pub.thumbnailConcepts.isNotBlank()) appendLine("## Thumbnail Concepts\n${pub.thumbnailConcepts}\n")
                    val checks = JsonListCodec.decodeChecklist(pub.publishingChecklistJson)
                    if (checks.isNotEmpty()) {
                        appendLine("## Publishing Checklist")
                        checks.forEach { appendLine("- [${if (it.isChecked) "x" else " "}] ${it.label}") }
                        appendLine()
                    }
                    if (pub.pinnedComment.isNotBlank()) appendLine("## Pinned Comment\n${pub.pinnedComment}\n")
                })
            }
            if (snapshot.repurposed.isNotEmpty()) {
                addText("04_production_and_publishing/repurposed_content.md", buildString {
                    appendLine("# Repurposed Content: ${snapshot.project.title}")
                    appendLine()
                    snapshot.repurposed.forEach { item ->
                        appendLine("## [${item.type}] ${item.title}")
                        if (item.hook.isNotBlank()) appendLine("**Hook:** ${item.hook}\n")
                        if (item.body.isNotBlank()) appendLine("**Body:** ${item.body}\n")
                        if (item.ending.isNotBlank()) appendLine("**Ending:** ${item.ending}\n")
                        if (item.notes.isNotBlank()) appendLine("**Notes:** ${item.notes}\n")
                    }
                })
            }
        }
    }
}
