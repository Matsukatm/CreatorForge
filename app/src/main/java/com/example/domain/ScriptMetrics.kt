package com.example.domain

import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

object ScriptMetrics {
    // Average calm documentary narration pace in English (clearly labelled as estimate in UI)
    const val DEFAULT_WORDS_PER_MINUTE = 145

    fun countWords(text: String): Int {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return 0
        return trimmed.split(Regex("\\s+")).count { it.isNotBlank() }
    }

    fun estimateDurationSeconds(wordCount: Int, wordsPerMinute: Int = DEFAULT_WORDS_PER_MINUTE): Int {
        if (wordCount <= 0 || wordsPerMinute <= 0) return 0
        return max(1, ((wordCount.toDouble() / wordsPerMinute) * 60.0).roundToInt())
    }

    fun formatDuration(totalSeconds: Int): String {
        if (totalSeconds <= 0) return "0:00"
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        return String.format(Locale.US, "%d:%02d", minutes, seconds)
    }

    fun sanitizeFileName(raw: String, fallback: String = "creatorforge_project"): String {
        val cleaned = raw.lowercase(Locale.US)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(48)
        return cleaned.ifBlank { fallback }
    }
}
