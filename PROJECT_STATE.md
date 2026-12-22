# PROJECT_STATE.md

> **Rule:** Every agent must read this file before starting work and update it before finishing.

## Current Status

- **Phase:** On-device ML Kit Face Detection `FocusClassifier` implemented, wired as default, and hardened with clean lifecycle/buffer cleanup (ready for Step 6: on-device threshold tuning, optional sampling interval UI, and session analytics/polish)
- **Active Branch:** `feat/mlkit-focus-classifier` (branched from `origin/feat/repo-bootstrap` after PR #3 `feat/camera-ai-monitor` merged)
- **Last Updated:** 2026-12-22
- **Last Agent:** ML Kit Focus Classifier Agent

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
- [x] Added `androidx-lifecycle-service`, foreground camera permissions, `.camera.FocusMonitorService`, `FocusMonitorBridge`, `CameraFrameAnalyzer`, `CameraXFocusMonitor`, `FocusDebounceProcessor`, and runtime camera permission UI.

### On-Device ML Kit Focus Classifier & Hardening (`feat/mlkit-focus-classifier`)
- [x] **Dependencies & Gradle cleanup:**
  - Added bundled offline ML Kit Face Detection (`com.google.mlkit:face-detection:16.1.7`) to `gradle/libs.versions.toml` and `app/build.gradle.kts`.
  - Migrated `kotlinOptions { jvmTarget = "17" }` to `kotlin { compilerOptions { jvmTarget.set(JvmTarget.JVM_17) } }` in `app/build.gradle.kts` (removes deprecation warning).
- [x] **Pure heuristic evaluator & ML Kit classifier (`ai/`):**
  - Extended `ai/FocusCheckModels.kt` with ephemeral in-memory `nv21Bytes`, `release()` (zeroes & drops the byte array immediately after inference), and a default `close()` hook on `FocusClassifier`.
  - Added `ai/FocusHeuristicEvaluator.kt` mapping `FaceFocusMetrics` (`faceCount`, `headEulerAngleX`, `headEulerAngleY`, `leftEyeOpenProbability`, `rightEyeOpenProbability`) to `FocusCheckResult`:
    - No face detected -> `DISTRACTED` (`0.85f`, `"No face detected at desk"`)
    - `|yaw| > 35°` or `|pitch| > 30°` -> `DISTRACTED` (`0.75f`, `"Looking away from desk"`)
    - Both eyes closed (`< 0.25f`) -> `DISTRACTED` (`0.75f`, `"Eyes closed"`)
    - Face present, looking toward desk/screen -> `FOCUSED` (`0.85f`, `"Focused at desk"`)
    - Missing/invalid head pose or eye-open probabilities -> `UNCERTAIN` (`0.40f`)
  - Added `ai/MlKitFocusClassifier.kt` configured with `PERFORMANCE_MODE_FAST` and `CLASSIFICATION_MODE_ALL`, strictly in-memory `InputImage.fromByteArray(..., IMAGE_FORMAT_NV21)`, safe `Task` suspension, `CancellationException` propagation, error fallback to `UNCERTAIN`, and idempotent `close()`.
  - Wired `MlKitFocusClassifier` as the default in `ai/StubFocusClassifier.kt` (`FocusClassifierProvider`) while keeping `StubFocusClassifier` and `resetToStub()` for tests/fallback.
- [x] **Camera & service hardening (`camera/`):**
  - Updated `camera/CameraFrameAnalyzer.kt` to convert `YUV_420_888` `ImageProxy` to ephemeral NV21 bytes only on sampled frames (default 15s), using `buffer.duplicate()` and always closing `ImageProxy` inside `finally`.
  - Added `startGeneration` guard in `camera/CameraXFocusMonitor.kt` so stale async `ProcessCameraProvider` listeners never bind after rapid `stopMonitoring()`.
  - Updated `camera/FocusMonitorService.kt` to manage `classifier` lifecycle explicitly (`close()` on stop/destroy), track and cancel `activeFrameJob`, handle rapid stop/start or interval changes cleanly, and call `sample.release()` in `finally` immediately after inference.
- [x] **Unit tests:**
  - Added `app/src/test/java/com/nodoomscrolling/app/ai/FocusHeuristicEvaluatorTest.kt` (8 tests).

## Verification & Known Issues

- **Gradle unit tests:** `./gradlew testDebugUnitTest --no-daemon` -> **BUILD SUCCESSFUL** (31 tests run, 0 failed, 0 errors, 0 skipped):
  - `FocusDebounceProcessorTest`: 6 passed
  - `FocusHeuristicEvaluatorTest`: 8 passed
  - `BlockerSessionBridgeTest`: 2 passed
  - `ShortFormFeedDetectorTest`: 4 passed
  - `FocusSessionStateMachineTest`: 5 passed
  - `FocusTimerEngineTest`: 6 passed
- **Debug APK build:** `./gradlew assembleDebug --no-daemon` -> **BUILD SUCCESSFUL** (packages `libface_detector_v2_jni.so` cleanly).
- **VM note:** `repo.maven.apache.org` returned HTTP 429 during the VM build; verification ran with a temporary `--init-script` pointing to Google's Maven Central mirror (`maven-central.storage-download.googleapis.com`). The repository's `settings.gradle.kts` was not modified.
- **No deprecation warnings:** `kotlinOptions` warning is resolved.

## How to Test on a Physical Device / Emulator

1. Run unit tests locally:
   ```bash
   ./gradlew testDebugUnitTest --no-daemon
   ```
2. Install the debug APK on an Android device (or emulator with a front camera / virtual scene):
   ```bash
   ./gradlew installDebug
   ```
3. On **Home / Setup**:
   - Tap **Allow** on **AI focus camera checks** and grant Camera (and Notification permission on Android 13+).
   - Tap **Start Lock-In**.
4. Verify live on-device ML Kit classifications (every ~15s, 2 consecutive `DISTRACTED` results trigger pause):
   - **Focused:** Sit facing the phone/desk with eyes open -> status shows `"Monitoring active • Focused (85%)"`.
   - **No face:** Step out of frame or cover the front camera for 2 checks (~30s) -> status shows `"Monitoring active • Distracted (85%)"` and session transitions to grace period / paused.
   - **Looking away:** Turn head strongly left/right (`> 35°`) or up/down (`> 30°`) for 2 checks -> `"Monitoring active • Distracted (75%)"`.
   - **Eyes closed:** Keep both eyes closed across 2 checks -> `"Monitoring active • Distracted (75%)"`.
   - **Recovery:** Return facing the screen with eyes open -> 1 `FOCUSED` check resumes the session immediately.
5. Verify **privacy & cleanup**:
   - Confirm no images/frames are written to app storage (`adb shell ls -la /data/data/com.nodoomscrolling.app/files cache`).
   - Tap **Emergency Exit** rapidly after starting -> verify ongoing notification disappears, camera indicator turns off, and no crash occurs.
   - Start a new session immediately after stopping -> verify ML Kit resumes classifying cleanly.

## Next Tasks (Step 6 Ideas)

### Step 6 — Tuning, Controls & Polish (`feat/focus-tuning-and-polish`)
1. Expose the **camera check interval** (e.g., `10s / 15s / 20s / 30s`) and sensitivity preset (`Relaxed / Balanced / Strict` adjusting yaw/pitch/debounce) in `UserPreferencesDataStore` and `HomeSetupScreen`.
2. Add optional **low-light detection** using `FocusFrameSample.luminanceMean` to emit `UNCERTAIN` cleanly in dark rooms instead of false `"No face detected"` pauses.
3. Add **session history / streak view** reading from `FocusSessionRepository` (Room) on `HomeSetupScreen` or a dedicated tab.
4. Consider an optional **device-local calibration** check showing live face/pose status on `HomeSetupScreen` before starting a lock-in session (without ever saving frames).
5. Add **battery & thermal profiling** notes from a real 30–60 minute focus session with ML Kit enabled.
6. Update `PROJECT_STATE.md`.

## Handoff Summary for the Next Agent

Read `AGENTS.md`, `PROJECT_STATE.md`, and `docs/ARCHITECTURE.md` first. Branch `feat/mlkit-focus-classifier` builds cleanly (`./gradlew testDebugUnitTest --no-daemon`: 31/31 tests passing; `./gradlew assembleDebug --no-daemon`: BUILD SUCCESSFUL with `libface_detector_v2_jni.so` bundled). `MlKitFocusClassifier` is now the default `FocusClassifier`, wired through `FocusClassifierProvider` with pure unit-tested `FocusHeuristicEvaluator`, in-memory NV21 handoff with immediate buffer zeroing, and hardened `CameraXFocusMonitor`/`FocusMonitorService` teardown.
