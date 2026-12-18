# CreatorForge — Feature Status

This document accurately reflects what is implemented in the current project and what requires external setup or manual verification.

## Implemented
- **Stage 1 — Foundation**
  - Dark-first Material 3 theme (`Space Grotesk`, `Plus Jakarta Sans`, `JetBrains Mono` bundled locally) with optional Light mode toggle in Settings.
  - Adaptive navigation (`NavigationBar` on phones, `NavigationRail` on expanded screens) across 5 primary destinations: Home, Projects, Create, Library, Settings.
  - Custom adaptive launcher icon.
  - Local-first Room database (10 normalized tables with cascade deletes) preserving data across app restarts.
  - Full project CRUD: create, open, edit, duplicate, archive/unarchive, delete with confirmation.
  - Opt-in clearly labelled sample project (never auto-injected into an empty dashboard).
  - Editable Channel Profile (all 11 fields) stored locally and injected concisely into AI system instructions.
- **Stage 2 — Core AI Workflow**
  - Firebase AI Logic (`Firebase.ai`) + App Check integration (`gemini-4-hydrogen` primary, `gemini-3.5-flash-lite` fallback on transient timeout/429/503).
  - Idea Lab: manual capture, AI batch idea generation (deduplication hint against saved titles), angle/question/hook development, edit, archive, delete, and one-tap convert to project.
  - Research Studio: preliminary research brief generation with explicit no-live-web-search disclaimer, claims flagged for verification, manual add/review/remove sources with URLs, user notes, and approval switch.
  - Creative Development: storytelling approach selector (6 modes), full brief generation, individual section regeneration, edit, and approval.
  - Script Studio: 2/3/5/7m duration presets, full script generation, deterministic local word count and spoken-duration estimate (~145 wpm), rewrite preview preserving approved versions, revision history, approve, copy, and TXT export.
- **Stage 3 — Production Workflow**
  - Storyboard Studio: generate scene-by-scene visual plan from script (9 fields per scene), edit, reorder, add, delete, single-scene AI regeneration, and visual asset acquisition checklist distinguishing suggested vs acquired media.
  - Production Planner: local zero-AI-quota checklist generation from storyboard grouped by 7 production stages, progress bar, check off, add/delete tasks.
  - YouTube Publishing Package: generate honest title options, description, keywords, hashtags, thumbnail concepts/text, pinned comment, and publishing checklist.
  - Content Repurposing: derive Shorts concepts, short scripts (hook/body/ending), alternative hooks, and social captions linked to the project.
- **Stage 4 — Completion & Export**
  - Unified Library with search, type filters, clipboard copy, and jump-to-project navigation.
  - Android Storage Access Framework exports: Script `.txt`, Research `.md`, Storyboard `.md`, multi-folder Desktop `.zip` package, and full JSON backup export/import (excludes secrets).
  - Documentation (`README.md`, `BUILD.md`, `FEATURE_STATUS.md`).

## Partially Implemented / Limitations
- **Live Web Research:** Not implemented (no external search API). Research Studio explicitly generates a preliminary research plan/brief and encourages manual verification with primary sources.
- **Custom Freeform Duration Input:** Script Studio provides 2, 3, 5, and 7 minute presets; arbitrary custom minute entry can be added in a future refinement.
- **Editing Existing Production Tasks / Repurposed Items Inline:** Currently supports creating, toggling completion, copying, and deleting tasks/repurposed items.

## Not Implemented (Non-Goals for Initial Version)
- AI video generation, video rendering/editing, automatic YouTube upload, YouTube analytics, paid stock media or voiceover APIs, user accounts, cloud sync, ads, or subscriptions.

## External Verification Notes
- End-to-end Firebase AI Logic inference calls depend on network connectivity, active App Check debug/release attestation, and available Gemini free-tier quota on the provisioned Firebase project (`gen-lang-client-0099488383`).
- On-device UI interaction and runtime AI calls cannot be executed inside the headless build container and should be verified in the Streaming Android Emulator or on a physical Android device.
