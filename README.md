# CreatorForge

**Your ideas. Your stories. Your production studio.**

CreatorForge is a personal-use, local-first native Android studio built with Kotlin, Jetpack Compose, Material 3, Room, and Firebase AI Logic (Gemini). It helps one creator move a faceless YouTube video idea through a connected end-to-end production workflow:

`IDEA → RESEARCH → CREATIVE DEVELOPMENT → SCRIPT → STORYBOARD → PRODUCTION PLAN → YOUTUBE PACKAGE → REPURPOSED CONTENT`

## Key Features
- **Local-First Single-User Storage (Room):** All projects, ideas, research briefs, script revisions, storyboard scenes, checklists, publishing packages, repurposed items, and channel settings persist locally on-device. No accounts, ads, subscriptions, or forced cloud sync.
- **5 Primary Destinations:** Home (live local stage counts + resume latest project), Projects (search, filter, archive, duplicate, delete), Create (manual idea capture, Idea Lab AI brainstorming, New Project wizard), Library (unified search & copy across saved artifacts), and Settings (editable channel profile, dark/light theme, AI guidance, JSON backup/import, clear local data).
- **Connected 8-Tab Project Workspace:** Overview, Research, Creative, Script, Storyboard, Production, Publish, and Repurpose — every stage reads and preserves the project's saved data.
- **Accuracy & Free-Tier Safeguards:**
  - Research Studio explicitly discloses that live web search is unavailable and separates AI synthesis from claims needing verification.
  - Script Studio uses local deterministic word count and spoken-duration estimation (~145 wpm, labelled as estimate) and preserves approved revisions when generating or rewriting.
  - Storyboard Studio clearly distinguishes suggested visuals from sourced assets.
  - AI calls run only on explicit user actions, use concise context from the saved channel profile, stream responses, and fail over gracefully on timeouts/429/503 without losing local work.
- **Desktop Export Workflow (Windows PC Ready):** Copy to clipboard, export Script (`.txt`), Research (`.md`), Storyboard (`.md`), full JSON backup/restore, and a multi-folder desktop production `.zip` package via Android's Storage Access Framework (no broad storage permissions).

## Architecture & Data Model
- `data/model/Enums.kt`: Workflow status, storytelling style, production stage, repurposing type, and tab enums.
- `data/local/Entities.kt`: Normalized Room schema with cascade deletes (`channel_profile`, `ideas`, `video_projects`, `research_briefs`, `creative_briefs`, `script_revisions`, `storyboard_scenes`, `production_tasks`, `publishing_packages`, `repurposed_items`).
- `data/local/Daos.kt` & `CreatorForgeDatabase.kt`: Reactive `Flow` queries and Room singleton.
- `data/repository/CreatorForgeRepository.kt`: Transactional creation, duplication, cascade delete, opt-in sample project, and full JSON backup export/import (excludes secrets).
- `ai/AppCheckHelper.kt` & `ai/CreatorForgeAiService.kt`: Firebase AI Logic (`gemini-4-hydrogen` with `ThinkingLevel.LOW` primary, `gemini-3.5-flash-lite` with `ThinkingLevel.MINIMAL` fallback on transient failures).
- `domain/ScriptMetrics.kt` & `domain/ProjectExporter.kt`: Local word/duration math and TXT/Markdown/ZIP export generators.
- `ui/`: Dark-first Material 3 theme (`Space Grotesk`, `Plus Jakarta Sans`, `JetBrains Mono` bundled locally), reusable components, `CreatorForgeViewModel`, 5 primary screens, and modular workspace stage tabs.

## Free-Tier Assumptions & Quota Notes
- Local project management, editing, word counts, duration estimates, checklists, search, and exports use **zero AI quota** and work offline.
- Gemini calls are subject to Firebase AI Logic / Gemini API free-tier rate limits and daily quotas. If limits are reached, CreatorForge displays a clear message without crashing or switching to a paid provider.
- Live web search, AI video generation, voiceover synthesis, and automatic YouTube upload are intentionally excluded from this prototype.
