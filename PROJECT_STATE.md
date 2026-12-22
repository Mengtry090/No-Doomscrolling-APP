# PROJECT_STATE.md

> **Rule:** Every agent must read this file before starting work and update it before finishing.

## Current Status

- **Phase:** Core app & short-form feed blocker implemented (ready for Camera/AI pipeline & Gradle wrapper)
- **Active Branch:** `feat/app-blocker` (branched from `feat/repo-bootstrap`)
- **Last Updated:** 2026-12-22
- **Last Agent:** Blocker Agent

## Completed Items

### Repository Bootstrap (`feat/repo-bootstrap`)
- [x] Initialized Kotlin + Jetpack Compose Android project structure under `app/` (`com.nodoomscrolling.app`).
- [x] Configured Gradle version catalog (`gradle/libs.versions.toml`) pinning:
  - CameraX `1.6.2` (`camera-core`, `camera-camera2`, `camera-lifecycle`, `camera-view`, `camera-compose`)
  - Room `2.8.5` (with KSP `2.2.21-2.0.5`)
  - DataStore Preferences `1.3.0`
  - Kotlin Coroutines `1.11.0`
  - Compose BOM `2026.09.00`, Kotlin `2.2.21`, AGP `8.13.0`, `compileSdk = 36`, `targetSdk = 36`, `minSdk = 26`
- [x] Created all required package boundaries with clean starter contracts and `FocusSessionStateMachine` + tests.
- [x] Added `AGENTS.md`, `PROJECT_STATE.md`, and `docs/ARCHITECTURE.md`.

### Core App & Short-Form Feed Blocker (`feat/app-blocker`)
- [x] Updated `data/UserPreferencesDataStore.kt` with sensible default blocked packages (`com.instagram.android`, `com.zhiliaoapp.musically`, `com.ss.android.ugc.trill`, `com.google.android.youtube`) and `shortFormFeedBlockingEnabled` (default `true`).
- [x] Added `blocker/BlockerDefaults.kt` with default blocked/ignored package sets and display name helpers.
- [x] Added `blocker/ShortFormFeedDetector.kt` with pure-Kotlin starter detection hooks for **Instagram Reels**, **YouTube Shorts**, and **TikTok Feed** (decoupled via `AccessibilityNodeSnapshot` for JVM unit testing).
- [x] Added `blocker/BlockerSessionBridge.kt` connecting `SessionState` / remaining seconds to `FocusBlockerService`, plus `DefaultBlockerController` implementing `BlockerController`.
- [x] Added `blocker/AccessibilityPermissionHelper.kt` for checking service enablement and launching Android Accessibility Settings.
- [x] Added `blocker/FocusBlockerService.kt` (`AccessibilityService`) + `app/src/main/res/xml/focus_blocker_service_config.xml` + manifest declarations in `app/src/main/AndroidManifest.xml` (observes DataStore blocklist & feed toggle, debounces shield launches, ignores own app & system UI/settings).
- [x] Built Compose `blocker/BlockedShieldActivity.kt` showing the blocked app/feed label, live countdown (`MM:SS`), and a **Back to Home** button.
- [x] Added Play-Policy-aligned in-app disclosure dialog (`ui/AccessibilityDisclosureDialog.kt`), blocker status + helper button in `ui/FocusScreen.kt`, and lifecycle wiring in `MainActivity.kt` (no direct Accessibility API imports inside `ui/`).
- [x] Added blocker strings in `app/src/main/res/values/strings.xml`.
- [x] Added unit tests:
  - `app/src/test/java/com/nodoomscrolling/app/blocker/ShortFormFeedDetectorTest.kt`
  - `app/src/test/java/com/nodoomscrolling/app/blocker/BlockerSessionBridgeTest.kt`
- [x] Left `camera/` and `ai/` untouched.

## Verification & Known Issues

- **XML validation:** Passed via Python `xml.etree.ElementTree` on `AndroidManifest.xml`, `focus_blocker_service_config.xml`, and `strings.xml`.
- **Gradle build / unit tests:** `gradle testDebugUnitTest --no-daemon` fails in this VM with:
  `Minimum supported Gradle version is 8.13. Current version is 8.8.`
  No Gradle wrapper (`gradlew`, `gradle/wrapper/`) is committed yet. Generate it with `gradle wrapper --gradle-version 8.13` (in an environment with Gradle `8.13+` or network access) and run `./gradlew testDebugUnitTest assembleDebug` to confirm green compilation and tests.
- **`main` branch has no commits yet:** Merge `feat/repo-bootstrap` and then `feat/app-blocker` via PR / maintainer flow.
- **No DI framework selected yet:** `NoDoomscrollingApp` remains minimal; `FocusBlockerService` currently instantiates `UserPreferencesDataStore(applicationContext)` directly and observes `BlockerSessionBridge`.
- **Short-form feed resource IDs are heuristic:** Instagram/YouTube/TikTok view IDs and content descriptions change across app updates; validate and tune `ShortFormFeedDetector` on real devices with Layout Inspector / `uiautomator dump`.

## How to Test the App Blocker on a Device / Emulator

1. Build and install the debug APK (using Android Studio or `./gradlew installDebug` once Gradle `8.13+` wrapper is added).
2. Open **No Doomscrolling** on the device/emulator.
3. Tap **Enable App Blocker** -> review the in-app Accessibility API disclosure dialog -> tap **Open Accessibility Settings**.
4. In Android Settings -> **Accessibility** -> **Downloaded apps** (or **Installed apps**) -> enable **No Doomscrolling**.
5. Return to **No Doomscrolling** and verify the status updates to **App blocker: Active**.
6. Activate a focus session (once timer UI is wired, or temporarily call `BlockerSessionBridge.updateSession(SessionState.RUNNING_FOCUSED, 1500L)` in a debug trigger).
7. Open **Instagram**, **TikTok**, or **YouTube**:
   - Full-app block: `BlockedShieldActivity` should appear showing the app name, `MM:SS` remaining time, and **Back to Home**.
   - Short-form feed block: Remove `com.instagram.android` or `com.google.android.youtube` from the DataStore blocklist while leaving `shortFormFeedBlockingEnabled = true`, then open Reels / Shorts to verify the shield triggers only on the short-form feed.
8. Tap **Back to Home** and confirm the device navigates to the launcher.
9. Set session state back to `IDLE` or `COMPLETED` and verify blocked apps open normally again.

## Next Tasks

### 1. Camera/AI Agent (`feat/camera-ai-pipeline`)
Owner packages: `camera/` and `ai/`.
1. Implement `CameraMonitor` (`app/src/main/java/com/nodoomscrolling/app/camera/CameraMonitorContract.kt`) using **CameraX `1.6.2`** (`ProcessCameraProvider` + `ImageAnalysis` with backpressure `STRATEGY_KEEP_ONLY_LATEST`).
2. Implement `FocusDetector` (`app/src/main/java/com/nodoomscrolling/app/ai/FocusDetectorContract.kt`) emitting throttled `FocusSignal(isFocused, confidence, timestampMs)` on a `Flow`.
3. Keep all frame processing strictly in-memory on-device (never persist raw frames or send over network).
4. Handle camera permission denial, lifecycle pause/resume, and clean analyzer shutdown (`ImageProxy.close()` on every frame).
5. Map debounced `FocusSignal` updates to `SessionEvent.DistractionDetected` and `SessionEvent.FocusRestored`.
6. Add unit tests for signal debouncing/mapping logic and update `PROJECT_STATE.md`.

### 2. Timer / UI Integration & Gradle Wrapper (`feat/gradle-wrapper` or `feat/session-timer-ui`)
1. Generate and commit the Gradle `8.13+` wrapper (`gradlew`, `gradlew.bat`, `gradle/wrapper/`), then run `./gradlew testDebugUnitTest assembleDebug`.
2. Wire `FocusSessionStateMachine` + countdown loop in `timer/` so it pushes live `(SessionState, remainingSeconds)` updates into `BlockerSessionBridge.updateSession(...)`.
3. Add start/pause/reset controls and a blocklist toggle screen in `ui/`.

## Handoff Summary for the Next Agent

Read `AGENTS.md`, `PROJECT_STATE.md`, and `docs/ARCHITECTURE.md` first. `feat/app-blocker` implements the full `blocker/` subsystem and Accessibility disclosure flow without touching `camera/` or `ai/`. Next parallel track is `feat/camera-ai-pipeline` (plus generating the Gradle `8.13+` wrapper so unit tests and APK builds can run cleanly via `./gradlew`).
