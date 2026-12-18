# CreatorForge — AI Configuration Guide

## Overview
CreatorForge integrates Gemini through **Firebase AI Logic** (`com.google.firebase:firebase-ai`) protected by **Firebase App Check**. No client-side `GEMINI_API_KEY` is hardcoded, read from `BuildConfig`, stored in Room, or included in exported JSON backups.

## Implementation Files
- `app/src/main/java/com/example/ai/AppCheckHelper.kt`
  - Defines `configureAppCheck(context: Context, intent: Intent?)`.
  - Called at the start of `MainActivity.onCreate()` before `setContent` or ViewModel initialization.
  - **Debug builds (`BuildConfig.DEBUG == true`):** Reads an optional `FIREBASE_APPCHECK_DEBUG_TOKEN` extra from the launch `Intent`, stores it synchronously via `SharedPreferences.edit().commit()` under `com.google.firebase.appcheck.debug.store.<persistenceKey>`, and installs `DebugAppCheckProviderFactory`.
  - **Release builds (`BuildConfig.DEBUG == false`):** Looks up the string resource `recaptcha_site_key` using `resources.getIdentifier(...)` and installs `RecaptchaAppCheckProviderFactory` if present and non-blank.
- `app/src/main/java/com/example/ai/CreatorForgeAiService.kt`
  - Uses `Firebase.ai.generativeModel(...)` with dynamic `systemInstruction` built from the user's saved `ChannelProfileEntity`.
  - Streams responses via `generateContentStream(...)`.
  - Uses structured JSON schemas (`Schema.obj(...)`) for idea generation, idea angles, research brief, creative brief, script generation, storyboard generation, single-scene refresh, publishing package, and content repurposing.

## Model Selection & Failover
| Role | Model ID | Thinking Level | Timeout |
| :--- | :--- | :--- | :--- |
| Primary (default) | `gemini-4-hydrogen` | `ThinkingLevel.LOW` | `25s` |
| Fast / Automatic Fallback | `gemini-3.5-flash-lite` | `ThinkingLevel.MINIMAL` | `35s` |

The user can also select `gemini-3.5-flash-lite` directly in **Settings → AI Configuration**. Automatic failover runs **only** on transient failures (`TimeoutCancellationException`, `RequestTimeoutException`, `QuotaExceededException`, or transient HTTP 429/503/504 `ServerException`). It never falls back on HTTP 400, 401, 403 / App Check errors, or coroutine cancellation.

## Manual Configuration Required After Extracting This ZIP
Private/project-specific Firebase credentials and keystores are **excluded** from `CreatorForge_Android_Source_v1.zip`. To enable live Gemini calls in your own Android Studio environment:

1. **Create or select a Firebase project** and register an Android app using `com.aistudio.creatorforge.kptwqx` (or update `applicationId` in `app/build.gradle.kts`).
2. **Enable Firebase AI Logic and Firebase App Check** in the Firebase Console.
3. **Add `app/google-services.json`** downloaded from your Firebase Console.
   - Reference template values needed: `project_info.project_id`, `project_info.project_number`, `client[].client_info.mobilesdk_app_id`, `client[].client_info.android_client_info.package_name`, and `client[].api_key[].current_key`.
   - Note: `app/build.gradle.kts` sets `missingGoogleServicesStrategy = MissingGoogleServicesStrategy.WARN`, so the project can still open and compile locally without `google-services.json`, though runtime AI calls will fail until configured.
4. **Configure App Check for your build type:**
   - **Debug:** Register your debug App Check token in Firebase Console → App Check, or supply it via the launch intent extra `FIREBASE_APPCHECK_DEBUG_TOKEN`.
   - **Release:** Create an Android **reCAPTCHA Enterprise** site key in Google Cloud Console and add `app/src/main/res/values/firebase_applet_config.xml`:
     ```xml
     <?xml version="1.0" encoding="utf-8"?>
     <resources>
         <string name="recaptcha_site_key" translatable="false">YOUR_RECAPTCHA_ENTERPRISE_SITE_KEY</string>
     </resources>
     ```
5. **AndroidManifest permission:** `android.permission.INTERNET` is already declared.

## Accuracy & Quota Safeguards
- AI is never invoked automatically when screens open or in the background.
- Every generation sends only the concise relevant context for that stage.
- Research Studio explicitly informs the user that **live web search is not available** and labels claims requiring verification.
- On quota limits, network loss, or App Check errors, the app surfaces a clear message and keeps all local editing, checklists, and exports working.
