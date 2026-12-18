# CreatorForge — Architecture & Data Model

This document describes the actual architecture and database design of the existing CreatorForge Android project.

## Architectural Pattern
CreatorForge follows a single-module **MVVM + Repository** architecture using Kotlin, Jetpack Compose, Material 3, Coroutines/Flow, and Room:

- **UI Layer (`com.example.ui`)**
  - `theme/`: Material 3 dark-first palette (`Color.kt`), bundled local typography (`Type.kt` — `Space Grotesk`, `Plus Jakarta Sans`, `JetBrains Mono`), and theme wrapper (`Theme.kt`) with an optional light theme.
  - `components/StudioComponents.kt`: Reusable studio cards, status badges, notice banners, explicit AI action buttons with cancel support, empty-state panels, confirmation dialogs, and section headers.
  - `screens/`: Five primary destinations (`HomeScreen`, `ProjectsScreen`, `CreateScreen`, `LibraryScreen`, `SettingsScreen`).
  - `screens/workspace/`: Connected 8-tab studio (`ProjectWorkspaceScreen`, `OverviewAndResearchTabs`, `CreativeAndScriptTabs`, `StoryboardAndProductionTabs`, `PublishAndRepurposeTabs`).
  - `CreatorForgeViewModel.kt`: Holds active navigation state, active project workspace stream, banner/error messages, cancellable AI job state, and dispatches CRUD/AI actions.
- **Navigation**
  - Managed via ViewModel state (`PrimaryDestination` + `openProjectId` + `WorkspaceTab`) with `androidx.activity.compose.BackHandler` inside `ProjectWorkspaceScreen` to return cleanly to the previous destination.
  - Adaptive shell in `MainActivity.kt` uses `BoxWithConstraints` to display a bottom `NavigationBar` on compact screens and a side `NavigationRail` on screens ≥ `600.dp`.
- **Domain / Export Layer (`com.example.domain`)**
  - `ScriptMetrics.kt`: Local deterministic word counting, spoken duration estimation (`145 wpm`), duration formatting, and safe filename sanitization.
  - `ProjectExporter.kt`: Formats scripts (`.txt`), research briefs (`.md`), storyboards (`.md`), project summaries (`.md`), and builds multi-folder Windows-PC-friendly `.zip` production packages via `ZipOutputStream`.
- **Data Layer (`com.example.data`)**
  - `model/Enums.kt`: `ProjectStatus`, `IdeaStatus`, `StorytellingStyle`, `ProductionStage`, `RepurposeType`, `WorkspaceTab`, `PrimaryDestination`.
  - `local/Entities.kt`: Normalized Room entities plus `JsonListCodec` for nested source and checklist arrays using `org.json`.
  - `local/Daos.kt`: `ChannelProfileDao`, `IdeaDao`, `ProjectDao`, and `WorkspaceDao` exposing reactive `Flow` streams and `suspend` write methods.
  - `local/CreatorForgeDatabase.kt`: Room singleton (`creatorforge.db`, version 1).
  - `repository/CreatorForgeRepository.kt`: Abstracts DAOs, wraps multi-table operations (`convertIdeaToProject`, `duplicateProject`, `replaceStoryboard`, `generateDefaultChecklistFromStoryboard`, `importBackupJson`) in `withTransaction`, provides opt-in sample project seeding, and handles secret-free full JSON backup/restore.
- **AI Layer (`com.example.ai`)**
  - `AppCheckHelper.kt`: Debug and release Firebase App Check setup called from `MainActivity.onCreate()`.
  - `CreatorForgeAiService.kt`: Encapsulates all Gemini calls through Firebase AI Logic (`Firebase.ai`).

## Room Database Schema (`creatorforge.db`)
All child project tables use a foreign key referencing `video_projects(id)` with `ON DELETE CASCADE`.

| Table | Primary Key | Purpose |
| :--- | :--- | :--- |
| `channel_profile` | `id` (fixed `1`) | Editable channel identity, positioning, pillars, tone, visual style, dark mode flag, and preferred Gemini model. |
| `ideas` | `id` (auto) | Manual and AI-generated video ideas, tags, angles, questions, hooks, archive state, and optional `linkedProjectId`. |
| `video_projects` | `id` (auto) | Core project metadata, pillar, status, target duration, `lastTab`, `isSample`, and `isArchived`. |
| `research_briefs` | `projectId` (FK) | Preliminary research sections, `sourcesJson`, `userNotes`, `isLiveWebResearched`, and `isApproved`. |
| `creative_briefs` | `projectId` (FK) | Storytelling style, central angle, audience, narrative structure, opening hook, transitions, conclusion, and `isApproved`. |
| `script_revisions` | `id` (auto, FK) | Versioned narration scripts (`versionLabel`, `hook`, `content`, `targetDurationMinutes`, `notes`, `isApproved`). |
| `storyboard_scenes` | `id` (auto, FK) | Ordered scenes with purpose, narration excerpt, visual suggestion, asset type, on-screen text, camera/motion, transition, audio cue, duration, and `isAssetAcquired`. |
| `production_tasks` | `id` (auto, FK) | Stage-grouped checklist items (`stage`, `title`, `notes`, `isCompleted`, `sortOrder`). |
| `publishing_packages` | `projectId` (FK) | Title options, description, keywords, hashtags, thumbnail concepts/text, `publishingChecklistJson`, and pinned comment. |
| `repurposed_items` | `id` (auto, FK) | Derived Shorts concepts, short scripts, alternative hooks, and social captions linked to the parent project. |

## File Access & Exports
No broad storage permissions are requested. `MainActivity.kt` registers Android Storage Access Framework launchers:
- `ActivityResultContracts.CreateDocument("text/plain")` for `.txt` / `.md` exports.
- `ActivityResultContracts.CreateDocument("application/zip")` for desktop project packages.
- `ActivityResultContracts.CreateDocument("application/json")` and `OpenDocument` for local backup/restore.

## Source Package Layout
```text
app/src/main/java/com/example/
├── MainActivity.kt
├── ai/
│   ├── AppCheckHelper.kt
│   └── CreatorForgeAiService.kt
├── data/
│   ├── local/
│   │   ├── CreatorForgeDatabase.kt
│   │   ├── Daos.kt
│   │   └── Entities.kt
│   ├── model/
│   │   └── Enums.kt
│   └── repository/
│       └── CreatorForgeRepository.kt
├── domain/
│   ├── ProjectExporter.kt
│   └── ScriptMetrics.kt
└── ui/
    ├── CreatorForgeViewModel.kt
    ├── components/
    │   └── StudioComponents.kt
    ├── screens/
    │   ├── CreateScreen.kt
    │   ├── HomeScreen.kt
    │   ├── LibraryScreen.kt
    │   ├── ProjectsScreen.kt
    │   ├── SettingsScreen.kt
    │   └── workspace/
    │       ├── CreativeAndScriptTabs.kt
    │       ├── OverviewAndResearchTabs.kt
    │       ├── ProjectWorkspaceScreen.kt
    │       ├── PublishAndRepurposeTabs.kt
    │       └── StoryboardAndProductionTabs.kt
    └── theme/
        ├── Color.kt
        ├── Theme.kt
        └── Type.kt
```
