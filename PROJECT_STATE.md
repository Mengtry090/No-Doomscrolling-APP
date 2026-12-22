# PROJECT_STATE.md

> **Rule:** Every agent must read this file before starting work and update it before finishing.

## Current Status

- **Phase:** MVP Polish complete + GitHub Actions CI workflow added for direct debug APK downloads
- **Active Branch:** `ci/android-debug-apk` (branched from `origin/feat/repo-bootstrap` after PR #5 `feat/mvp-polish` merged)
- **Last Updated:** 2026-12-22
- **Last Agent:** CI / Release Agent

## Completed Items

### Repository Bootstrap (`feat/repo-bootstrap`)
- [x] Initialized Kotlin + Jetpack Compose Android project structure under `app/` (`com.nodoomscrolling.app`).
- [x] Configured Gradle version catalog (`gradle/libs.versions.toml`) pinning CameraX `1.6.2`, Room `2.8.5` (KSP `2.2.21-2.0.5`), DataStore Preferences `1.3.0`, Kotlin Coroutines `1.11.0`, Kotlin `2.2.21`, AGP `8.13.0`, `compileSdk = 36`, `targetSdk = 36`, `minSdk = 26`.
- [x] Created all required package boundaries with clean starter contracts and `FocusSessionStateMachine` + tests.
- [x] Added `AGENTS.md`, `PROJECT_STATE.md`, and `docs/ARCHITECTURE.md`.

### Core App & Short-Form Feed Blocker (`feat/app-blocker`)
- [x] Default blocked packages + short-form feed toggle in `data/UserPreferencesDataStore.kt`.
- [x] `blocker/` enforcement service, `ShortFormFeedDetector`, `BlockerSessionBridge` / `DefaultBlockerController`, `BlockedShieldActivity`, and Play-Policy disclosure dialog.

### Gradle Wrapper, Timer Engine, Room Logging & Core UI (`feat/timer-and-ui`)
- [x] Committed Gradle `8.13` wrapper (`gradlew`, `gradlew.bat`, `gradle/wrapper/*`) and aligned `composeBom` to `2026.06.01`.
- [x] Added Room `PauseLogEntity`, `MIGRATION_1_2` (`FocusDatabase` v2), and `FocusSessionRepository`.
- [x] Implemented pure-Kotlin `FocusTimerEngine` (`StateFlow<FocusTimerSnapshot>`) + `EmergencyExit` event.
- [x] Built dark Material 3 `HomeSetupScreen`, `ActiveSessionScreen`, `SessionSummaryScreen`, and `FocusViewModel`.

### CameraX Monitoring & AI Debounce Pipeline (`feat/camera-ai-monitor`)
- [x] Added `androidx-lifecycle-service`, foreground camera permissions, `.camera.FocusMonitorService`, `FocusMonitorBridge`, `CameraFrameAnalyzer`, `CameraXFocusMonitor`, `FocusDebounceProcessor`, and runtime camera permission UI.

### On-Device ML Kit Focus Classifier & Hardening (`feat/mlkit-focus-classifier`)
- [x] Added bundled offline ML Kit Face Detection (`com.google.mlkit:face-detection:16.1.7`) and migrated `kotlinOptions` to `compilerOptions`.
- [x] Added `ai/FocusHeuristicEvaluator.kt`, `ai/MlKitFocusClassifier.kt`, ephemeral in-memory NV21 handoff with `release()`, and hardened `CameraXFocusMonitor` / `FocusMonitorService` teardown.

### MVP Polish (`feat/mvp-polish`)
- [x] **Configurable Blocklist Picker (`AndroidManifest.xml`, `data/`, `ui/`):**
  - Added `<queries>` block (`ACTION_MAIN` + `CATEGORY_LAUNCHER`) in `app/src/main/AndroidManifest.xml` for Android 11+ (API 30+) package visibility.
  - Added `data/InstalledAppInfo.kt` with `InstalledAppFilter` (merges defaults, case-insensitive search by label/package, sorts blocked apps first) and `InstalledAppsProvider` (queries launchable apps on `Dispatchers.IO`).
  - Added `ui/BlockedAppsSheet.kt` (`ModalBottomSheet` with search field and toggle switches) persisted in `UserPreferencesDataStore.blockedPackages`.
- [x] **Session History & Streak View (`data/`, `ui/`):**
  - Added `data/SessionHistoryStats.kt` computing completed count, total focused time, estimated paused time, pause count, and consecutive-day streak with clean duration/date formatters.
  - Added `ui/SessionHistorySheet.kt` powered by Room `FocusSessionRepository.observeSessions()`.
  - Added compact **Recent Sessions** summary card on `ui/HomeSetupScreen.kt`.
- [x] **Settings & Calibration (`data/`, `ui/`, `MainActivity.kt`):**
  - Persisted `cameraMonitoringEnabled` (default `true`) and `aiCheckIntervalSeconds` (`10s`, `15s`, `20s`, `30s`; default `15s`) in `data/UserPreferencesDataStore.kt`.
  - Added camera monitoring on/off switch (timer-only mode when off) and interval selector chips to `ui/HomeSetupScreen.kt`.
  - Wired `ui/FocusViewModel.kt`, `ui/FocusScreen.kt`, and `MainActivity.kt` so `onStartSession` respects the camera toggle and passes `aiCheckIntervalSeconds * 1_000L` to `FocusMonitorService.startFromForeground(...)`.
- [x] **Unit tests:**
  - Added `app/src/test/java/com/nodoomscrolling/app/data/InstalledAppFilterTest.kt` (3 tests).
  - Added `app/src/test/java/com/nodoomscrolling/app/data/SessionHistoryStatsTest.kt` (4 tests).

### GitHub Actions Debug APK CI (`ci/android-debug-apk`)
- [x] Added `.github/workflows/android-debug-build.yml` triggered on `push` to `main` and `feat/**`, `pull_request` to `main`, and `workflow_dispatch`.
- [x] Runs `./gradlew testDebugUnitTest --no-daemon` and `./gradlew assembleDebug --no-daemon` on `ubuntu-latest` with Temurin JDK 17 (`actions/setup-java@v6`) and `gradle/actions/setup-gradle@v4`.
- [x] Uploads `app/build/outputs/apk/debug/app-debug.apk` directly via `actions/upload-artifact@v7` with `archive: false` and `if-no-files-found: error` (no unzipping needed on Android).

## Verification & Known Issues

- **Gradle unit tests:** `./gradlew testDebugUnitTest --no-daemon` -> **BUILD SUCCESSFUL** (38 tests run, 0 failed, 0 errors, 0 skipped):
  - `FocusDebounceProcessorTest`: 6 passed
  - `FocusHeuristicEvaluatorTest`: 8 passed
  - `BlockerSessionBridgeTest`: 2 passed
  - `ShortFormFeedDetectorTest`: 4 passed
  - `InstalledAppFilterTest`: 3 passed
  - `SessionHistoryStatsTest`: 4 passed
  - `FocusSessionStateMachineTest`: 5 passed
  - `FocusTimerEngineTest`: 6 passed
- **Debug APK build:** `./gradlew assembleDebug --no-daemon` -> **BUILD SUCCESSFUL**.
- **VM note:** `repo.maven.apache.org` returned HTTP 429 from this VM; verification used a temporary `--init-script` pointing to Google's Maven Central mirror (`maven-central.storage-download.googleapis.com`). Repo `settings.gradle.kts` was not modified.

## Download Demo APK from GitHub Actions

1. Open the repository on GitHub (web or GitHub Mobile) and go to the **Actions** tab.
2. Select **Android Debug APK** in the left workflow list.
3. Open the latest successful run (or tap **Run workflow** to trigger a manual build via `workflow_dispatch`).
4. Under **Artifacts**, download **`app-debug.apk`** — it downloads directly as an `.apk` (`archive: false`), no unzipping required.
5. Open the file on your Android phone and approve **Install unknown apps** if prompted.

## Real-Device Testing Checklist

- [ ] **Install & launch:** `./gradlew installDebug` on Android 11+ (API 30+) device; verify dark UI renders cleanly.
- [ ] **Blocklist picker:** Tap **Apps** on `HomeSetupScreen` -> verify installed launchable apps appear (via `<queries>`), search filters by label & package name, toggle an app on/off, restart app and confirm selection persists.
- [ ] **Accessibility & Reels/Shorts blocking:** Tap **Enable** -> accept disclosure -> enable `FocusBlockerService`. Start a session and test opening a blocked app, Instagram Reels, YouTube Shorts, and TikTok -> verify `BlockedShieldActivity` intercepts reliably.
- [ ] **CameraX & permissions:** Grant Camera (and Notifications on Android 13+) -> start lock-in -> verify ongoing notification appears and disappears immediately on **Emergency Exit**. Toggle **AI focus camera checks** off -> verify timer-only mode runs with no camera notification/indicator.
- [ ] **AI check interval:** Select `10s`, `15s`, `20s`, `30s` -> start lock-in -> confirm status updates match the chosen cadence.
- [ ] **ML Kit lighting & head angles:**
  - Facing screen in normal lighting -> `Focused (85%)`.
  - Looking strongly away (`> 35°` yaw / `> 30°` pitch) for 2 checks -> `Distracted (75%)` -> pauses timer.
  - Both eyes closed for 2 checks -> `Distracted (75%)` -> pauses timer.
  - Covering camera / stepping away for 2 checks -> `Distracted (85%)` -> pauses timer.
  - Dim/dark room -> verify behavior and note whether low-light `UNCERTAIN` fallback is needed.
- [ ] **Session history & streak:** Complete a short session (or exit early) -> open **History** -> verify date, focused vs paused time, pause count, completed count, and streak display correctly after app restart.
- [ ] **Privacy check:** `adb shell ls -la /data/data/com.nodoomscrolling.app/files cache` -> confirm zero saved images or video files.

## Next Ideas (Post-MVP)

1. Low-light `UNCERTAIN` guard using `FocusFrameSample.luminanceMean`.
2. Sensitivity presets (`Relaxed / Balanced / Strict`) adjusting ML Kit yaw/pitch thresholds and debounce count.
3. Optional pause-log drill-down when tapping a session row inside `SessionHistorySheet`.
4. Battery & thermal profiling notes across a 30–60 minute real-device session.

## Handoff Summary for the Next Agent

Read `AGENTS.md`, `PROJECT_STATE.md`, and `docs/ARCHITECTURE.md` first. Branch `feat/mvp-polish` builds cleanly (`./gradlew testDebugUnitTest --no-daemon`: 38/38 passing; `./gradlew assembleDebug --no-daemon`: BUILD SUCCESSFUL). The MVP now includes a configurable installed-app blocklist picker, Room-backed session history/streak sheet, persisted camera on/off and AI check interval controls, and on-device ML Kit Face Detection.
