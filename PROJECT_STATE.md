# PROJECT_STATE.md

> **Rule:** Every agent must read this file before starting work and update it before finishing.

## Current Status

- **Phase:** CameraX `1.6.2` foreground monitoring service, AI classification contract, debounce engine, and runtime camera permission flow implemented (ready for Step 5: plug in real on-device or cloud vision LLM classifier)
- **Active Branch:** `feat/camera-ai-monitor` (branched from `origin/feat/timer-and-ui`; note PR #2 merged into `origin/feat/repo-bootstrap`)
- **Last Updated:** 2026-12-22
- **Last Agent:** Camera & AI Monitor Agent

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
- [x] Committed Gradle `8.13` wrapper (`gradlew`, `gradlew.bat`, `gradle/wrapper/*`) and aligned `composeBom` to `2026.06.01` for `AGP 8.13.0` / `compileSdk = 36`.
- [x] Added Room `PauseLogEntity`, `MIGRATION_1_2` (`FocusDatabase` v2), and `FocusSessionRepository`.
- [x] Implemented pure-Kotlin `FocusTimerEngine` (`StateFlow<FocusTimerSnapshot>`) + `EmergencyExit` event.
- [x] Built dark Material 3 `HomeSetupScreen`, `ActiveSessionScreen`, `SessionSummaryScreen`, and `FocusViewModel`.

### CameraX Monitoring & AI Debounce Pipeline (`feat/camera-ai-monitor`)
- [x] **Manifest, dependencies & strings:**
  - Added `androidx-lifecycle-service` (`2.9.4`, reusing `lifecycleRuntimeKtx`) to `gradle/libs.versions.toml` and `app/build.gradle.kts`.
  - Added `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_CAMERA`, and `POST_NOTIFICATIONS` permissions alongside `CAMERA` in `app/src/main/AndroidManifest.xml`.
  - Declared `.camera.FocusMonitorService` with `android:exported="false"` and `android:foregroundServiceType="camera"`.
  - Added monitoring notification and camera privacy strings in `app/src/main/res/values/strings.xml`.
- [x] **AI contract & debounce engine (`ai/`):**
  - Added `ai/FocusCheckModels.kt` defining `FocusStatus` (`FOCUSED`, `DISTRACTED`, `UNCERTAIN`), `FocusCheckResult`, privacy-safe in-memory `FocusFrameSample`, and `FocusClassifier`.
  - Added `ai/StubFocusClassifier.kt` (`StubFocusClassifier` + pluggable `FocusClassifierProvider` factory for Step 5).
  - Added `ai/FocusDebounceProcessor.kt`: emits `SessionEvent.DistractionDetected` after 2 consecutive `DISTRACTED` results (`>= 0.6f`), emits `SessionEvent.FocusRestored` after 1 `FOCUSED` result (`>= 0.7f`), and treats `UNCERTAIN` / low-confidence results as neutral.
- [x] **CameraX `1.6.2` sampling pipeline & foreground service (`camera/`):**
  - Added `camera/FocusMonitorBridge.kt` (`StateFlow`/`SharedFlow` bridge for monitoring state, last result, status text, and debounced `SessionEvent`s).
  - Added `camera/CameraFrameAnalyzer.kt` throttling to 1 frame every 15s (configurable) strictly in-memory, always closing every `ImageProxy` inside `finally`.
  - Added `camera/CameraXFocusMonitor.kt` binding front camera (`DEFAULT_FRONT_CAMERA` with back fallback) + `ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST`.
  - Added `camera/FocusMonitorService.kt` (`LifecycleService`) calling `ServiceCompat.startForeground` with `FOREGROUND_SERVICE_TYPE_CAMERA`, ongoing status notification (`"Monitoring active • Focused"` etc.), and immediate camera release on stop/destroy. Uses `context.stopService(...)` when stopping so it never spins up when permission was denied.
- [x] **UI & lifecycle wiring (`ui/` & `MainActivity.kt`):**
  - Updated `ui/FocusViewModel.kt` to observe `FocusMonitorBridge` and route debounced `SessionEvent.DistractionDetected` / `SessionEvent.FocusRestored` into `FocusTimerEngine`.
  - Updated `ui/HomeSetupScreen.kt` with runtime `CAMERA` permission status row, privacy notice ("No video or images are ever saved, cached, or logged to disk"), and graceful timer-only fallback if denied.
  - Updated `ui/ActiveSessionScreen.kt` to show the live AI status message and moved manual **AI Distracted** / **AI Focused** buttons behind a collapsible **Show/Hide** toggle.
  - Updated `ui/FocusScreen.kt` and `MainActivity.kt` to request `CAMERA` (+ `POST_NOTIFICATIONS` on Android 13+), start `FocusMonitorService.startFromForeground(this)` only from the **Start Lock-In** button, and stop it immediately on **Emergency Exit**, `COMPLETED`, or `IDLE`.
- [x] **Unit tests:**
  - Added `app/src/test/java/com/nodoomscrolling/app/ai/FocusDebounceProcessorTest.kt` (6 tests).

## Verification & Known Issues

- **Gradle unit tests:** `./gradlew testDebugUnitTest --no-daemon` -> **BUILD SUCCESSFUL** (23 tests run, 0 failed, 0 errors, 0 skipped):
  - `FocusDebounceProcessorTest`: 6 passed
  - `BlockerSessionBridgeTest`: 2 passed
  - `ShortFormFeedDetectorTest`: 4 passed
  - `FocusSessionStateMachineTest`: 5 passed
  - `FocusTimerEngineTest`: 6 passed
- **Known deprecation warning:** `app/build.gradle.kts` uses `kotlinOptions { jvmTarget = "17" }` (non-blocking warning).
- **Stub classifier active:** `FocusClassifierProvider` defaults to `StubFocusClassifier` (always returns `FOCUSED` 0.85 confidence) until Step 5 plugs in a real on-device or cloud vision LLM.
- **Frame pixel handoff for Step 5:** `FocusFrameSample` currently carries dimensions, rotation, timestamp, and strided `luminanceMean` (no raw frames saved or logged). Step 5 can extend it with an ephemeral in-memory image/bytes handle passed only during `classify()` and discarded immediately after inference.

## How to Test on a Physical Device / Emulator

1. Run unit tests locally:
   ```bash
   ./gradlew testDebugUnitTest --no-daemon
   ```
2. Install the debug APK on an Android device or emulator (with a front camera configured):
   ```bash
   ./gradlew installDebug
   ```
3. On **Home / Setup**:
   - Tap **Allow** on **AI focus camera checks** -> grant Camera (and Notification permission on Android 13+).
   - Verify the privacy notice appears and status updates to **Camera permission granted (in-memory only)**.
   - (Optional fallback test) Deny Camera permission -> tap **Start Lock-In** and confirm the timer and app blocker still run cleanly showing `"Camera off • Timer-only mode"`.
4. With Camera permission granted, tap **Start Lock-In**:
   - Confirm an ongoing notification appears: **Focus Lock-In Active** / `"Monitoring active • ..."`.
   - Confirm `ActiveSessionScreen` displays live status updates every ~15 seconds from `StubFocusClassifier` (`"Monitoring active • Focused (85%)"`).
   - Confirm no images/frames are written to app storage (`adb shell ls -la /data/data/com.nodoomscrolling.app/files cache`).
5. Tap **Emergency Exit** (or let the timer hit `00:00`):
   - Confirm the ongoing notification disappears immediately and the camera indicator turns off.
6. Expand **MANUAL TEST CONTROLS** on `ActiveSessionScreen` to simulate **AI Distracted** / **AI Focused** transitions anytime.

## Next Tasks

### Step 5 — Real Vision / Focus Classifier Integration (`feat/vision-classifier`)
1. Implement a real `FocusClassifier` (on-device ML Kit / LiteRT / Gemma or opt-in cloud vision LLM) and register it via `FocusClassifierProvider.setFactory { ... }`.
2. Pass an ephemeral in-memory frame representation (discarded immediately after `classify()`) without ever caching, logging, or persisting raw images.
3. Tune confidence thresholds (`0.6f` / `0.7f`) and sampling interval (`15–20s`) on real devices for battery and false-positive balance.
4. Add unit tests for classifier output parsing and error handling (`UNCERTAIN` fallback).
5. Update `PROJECT_STATE.md`.

## Handoff Summary for the Next Agent

Read `AGENTS.md`, `PROJECT_STATE.md`, and `docs/ARCHITECTURE.md` first. Branch `feat/camera-ai-monitor` builds cleanly with `./gradlew testDebugUnitTest --no-daemon` (23 tests passing). The CameraX `1.6.2` foreground service, privacy-first frame sampler, `FocusClassifier` contract, `StubFocusClassifier`, and `FocusDebounceProcessor` are all wired to `FocusViewModel` and `MainActivity`.
