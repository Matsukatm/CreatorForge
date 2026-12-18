# CreatorForge — Build & Setup Guide

## Requirements
- Android Studio (latest stable supporting AGP 9.1.1 / Kotlin 2.4.21 / compileSdk 37)
- Android device or emulator running API 24+ (minSdk 24)
- JDK 11+

## Building Locally
1. Open the project folder in Android Studio or run from the project root:
   ```bash
   ./gradlew assembleDebug
   ```
2. Install the resulting APK onto your device (or run via the AI Studio Streaming Android Emulator).

## Firebase AI Logic & App Check Setup
CreatorForge uses **Firebase AI Logic** (`Firebase.ai`) with **Firebase App Check** so no private Gemini API key is ever hardcoded in the APK or exported in backups.

- In this Google AI Studio environment, Firebase AI Logic has already been provisioned into `app/google-services.json` and `app/src/main/res/values/firebase_applet_config.xml`.
- Debug builds install `DebugAppCheckProviderFactory` using the `FIREBASE_APPCHECK_DEBUG_TOKEN` intent extra when supplied by the runtime harness (persisted synchronously with `.commit()`).
- Release builds look up `recaptcha_site_key` from `res/values/firebase_applet_config.xml` and install `RecaptchaAppCheckProviderFactory`.

### If Cloning Outside AI Studio
1. Create a Firebase project and register your Android package name (`com.aistudio.creatorforge.kptwqx` or your own unique ID).
2. Enable **Firebase AI Logic** and **App Check** in the Firebase Console.
3. Download your own `google-services.json` into `app/google-services.json`.
4. Ensure `recaptcha_site_key` is defined in `app/src/main/res/values/firebase_applet_config.xml` for release builds, or register your debug App Check token for debug builds.

## Permissions
Only `android.permission.INTERNET` is declared (for Firebase AI Logic requests). All exports and JSON backup imports use the zero-permission Android Storage Access Framework (`CreateDocument` / `OpenDocument`).
