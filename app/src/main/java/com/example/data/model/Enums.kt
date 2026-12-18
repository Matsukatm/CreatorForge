package com.example.data.model

enum class ProjectStatus(val label: String, val stepIndex: Int) {
    DRAFT("Draft", 0),
    RESEARCHING("Researching", 1),
    SCRIPTING("Scripting", 2),
    STORYBOARDING("Storyboarding", 3),
    IN_PRODUCTION("In Production", 4),
    READY_TO_PUBLISH("Ready to Publish", 5),
    COMPLETED("Completed", 6);

    companion object {
        fun fromName(name: String): ProjectStatus =
            entries.firstOrNull { it.name == name } ?: DRAFT
    }
}

enum class IdeaStatus(val label: String) {
    CAPTURED("Captured"),
    DEVELOPING("Developing"),
    READY("Ready"),
    CONVERTED("Converted");

    companion object {
        fun fromName(name: String): IdeaStatus =
            entries.firstOrNull { it.name == name } ?: CAPTURED
    }
}

enum class StorytellingStyle(val label: String, val description: String) {
    EXPLANATORY("Explanatory", "Clear step-by-step breakdown of how or why something works"),
    DOCUMENTARY("Documentary", "Atmospheric narrative exploring people, context, and turning points"),
    INVESTIGATIVE("Investigative", "Question-driven deep dive examining evidence and competing claims"),
    HISTORICAL("Historical", "Chronological story connecting past events to the modern world"),
    EDUCATIONAL("Educational", "Structured lesson built for retention and practical clarity"),
    CURIOSITY_LED("Curiosity-Led", "Opens with a surprising puzzle and unfolds the answer gradually");

    companion object {
        fun fromName(name: String): StorytellingStyle =
            entries.firstOrNull { it.name == name } ?: EXPLANATORY
    }
}

enum class ProductionStage(val label: String, val sortOrder: Int) {
    NARRATION("Narration & Voiceover", 0),
    VISUAL_ASSETS("Visual Assets", 1),
    MUSIC_SFX("Music & Sound Effects", 2),
    EDITING("Editing & Sequence", 3),
    CAPTIONS("Captions & Subtitles", 4),
    THUMBNAIL("Thumbnail Preparation", 5),
    FINAL_REVIEW("Final Review & Export", 6);

    companion object {
        fun fromName(name: String): ProductionStage =
            entries.firstOrNull { it.name == name } ?: EDITING
    }
}

enum class RepurposeType(val label: String) {
    SHORT_CONCEPT("Short Concept"),
    SHORT_SCRIPT("Short Script"),
    HOOK("Alternative Hook"),
    CAPTION("Social Caption");

    companion object {
        fun fromName(name: String): RepurposeType =
            entries.firstOrNull { it.name == name } ?: SHORT_CONCEPT
    }
}

enum class WorkspaceTab(val label: String) {
    OVERVIEW("Overview"),
    RESEARCH("Research"),
    CREATIVE("Creative"),
    SCRIPT("Script"),
    STORYBOARD("Storyboard"),
    PRODUCTION("Production"),
    PUBLISH("Publish"),
    REPURPOSE("Repurpose")
}

enum class PrimaryDestination(val label: String) {
    HOME("Home"),
    PROJECTS("Projects"),
    CREATE("Create"),
    LIBRARY("Library"),
    SETTINGS("Settings")
}
