# PROJECT_STATE.md

> **Rule:** Every agent must read this file before starting work and update it before finishing.

## Current Status

- **Phase:** Focus timer engine, Room pause logging, Gradle 8.13 wrapper, and dark Material 3 UI implemented (ready for Step 4: CameraX + on-device AI pipeline)
- **Active Branch:** `feat/timer-and-ui` (branched from `feat/app-blocker`)
- **Last Updated:** 2026-12-22
- **Last Agent:** Timer & UI Agent

## Completed Items

### Repository Bootstrap (`feat/repo-bootstrap`)
- [x] Initialized Kotlin + Jetpack Compose Android project structure under `app/` (`com.nodoomscrolling.app`).
- [x] Configured Gradle version catalog (`gradle/libs.versions.toml`) pinning CameraX `1.6.2`, Room `2.8.5` (KSP `2.2.21-2.0.5`), DataStore Preferences `1.3.0`, Kotlin Coroutines `1.11.0`, Kotlin `2.2.21`, AGP `8.13.0`, `compileSdk = 36`, `targetSdk = 36`, `minSdk = 26`.
- [x] Created all required package boundaries with clean starter contracts and `FocusSessionStateMachine` + tests.
- [x] Added `AGENTS.md`, `PROJECT_STATE.md`, and `docs/ARCHITECTURE.md`.

### Core App & Short-Form Feed Blocker (`feat/app-blocker`)
- [x] Updated `data/UserPreferencesDataStore.kt` with default blocked packages (`com.instagram.android`, `com.zhiliaoapp.musically`, `com.ss.android.ugc.trill`, `com.google.android.youtube`) and `shortFormFeedBlockingEnabled` (default `true`).
- [x] Added `blocker/BlockerDefaults.kt`, `blocker/ShortFormFeedDetector.kt`, `blocker/BlockerSessionBridge.kt` (`DefaultBlockerController`), `blocker/AccessibilityPermissionHelper.kt`, `blocker/FocusBlockerService.kt`, and `blocker/BlockedShieldActivity.kt`.
- [x] Added `ui/AccessibilityDisclosureDialog.kt`, blocker strings in `res/values/strings.xml`, and unit tests (`ShortFormFeedDetectorTest.kt`, `BlockerSessionBridgeTest.kt`).

### Gradle Wrapper, Timer Engine, Room Logging & Core UI (`feat/timer-and-ui`)
- [x] **Gradle build setup fixed:**
  - Committed Gradle `8.13` wrapper (`gradlew`, `gradlew.bat`, `gradle/wrapper/gradle-wrapper.jar`, `gradle/wrapper/gradle-wrapper.properties`) matching pinned `agp = "8.13.0"`.
  - Aligned `composeBom` in `gradle/libs.versions.toml` from `2026.09.00` to `2026.06.01` (`androidx.compose.ui:1.11.4`). Rationale: `2026.09.00` resolves Compose `1.12.1`, which fails `checkDebugAarMetadata` because it requires `AGP 9.1.0+` and `compileSdk 37`, whereas this repo pins `AGP 8.13.0` and `compileSdk = 36` (and the VM has `android-36`).
- [x] **Room pause logging (`data/`):**
  - Added `data/PauseLogEntity.kt` (`pause_logs` table with foreign key to `focus_sessions`).
  - Updated `data/FocusSessionDao.kt` with pause log insert/query methods.
  - Updated `data/FocusDatabase.kt` to version `2` with `MIGRATION_1_2` and singleton `getInstance(context)`.
  - Added `data/FocusSessionRepository.kt` to persist sessions and pause logs together.
- [x] **Pure-Kotlin timer engine (`timer/`):**
  - Updated `timer/SessionState.kt` and `timer/FocusSessionStateMachine.kt` to support `SessionEvent.EmergencyExit` while keeping the 5 canonical states from `docs/ARCHITECTURE.md` (`IDLE`, `RUNNING_FOCUSED`, `GRACE_PERIOD`, `PAUSED_DISTRACTED`, `COMPLETED`).
  - Added `timer/FocusTimerSnapshot.kt` (`FocusTimerSnapshot`, `SessionSummary`, `SessionEndReason`, `PauseIntervalRecord`, `TimerBlockerSink`, `TimerPersistenceSink`, `formatTimerSeconds`).
  - Added `timer/FocusTimerEngine.kt` exposing `StateFlow<FocusTimerSnapshot>` with remaining focus time, elapsed time, focused time, paused time, grace countdown, pause count, AI status message, and summary metadata. Zero Android/Compose/Room imports inside `timer/`.
- [x] **Blocker bridge sync (`blocker/`):**
  - Updated `blocker/BlockedShieldActivity.kt` to accurately reflect `BlockerSessionBridge.remainingSeconds` (including paused state and `00:00`) and automatically finish when blocking stops.
- [x] **Dark, calm, high-contrast Material 3 Compose UI (`ui/`):**
  - Updated `ui/theme/Theme.kt` and `res/values/themes.xml` to a calm dark palette (`#0B0F14` background, `#5CE1C6` focused teal, `#F6B756` grace amber, `#F27979` paused/exit coral).
  - Added `ui/FocusViewModel.kt` wiring `FocusTimerEngine` to `BlockerSessionBridge` / `DefaultBlockerController`, `UserPreferencesDataStore`, and `FocusSessionRepository`.
  - Added `ui/HomeSetupScreen.kt`: 15/25/45/60 min presets + custom slider (5–120 min), blocked-app count & Accessibility permission button (opens disclosure dialog), short-form feed blocking toggle, and **Start Lock-In** button.
  - Added `ui/ActiveSessionScreen.kt`: circular countdown ring, status badge (`Focused` / `Grace Period` / `Paused` / `Checking`), AI status caption, elapsed/pauses/paused metrics, temporary manual **AI Distracted** / **AI Focused** test controls, and **Emergency Exit** flow with confirmation dialog.
  - Added `ui/SessionSummaryScreen.kt`: focused vs. total elapsed/paused time and pause count, with **Return Home** button.
  - Updated `ui/FocusScreen.kt` (screen router) and `MainActivity.kt` (ViewModel wiring + lifecycle permission refresh).
- [x] **Unit tests:**
  - Expanded `app/src/test/java/com/nodoomscrolling/app/timer/FocusSessionStateMachineTest.kt` (5 tests).
  - Added `app/src/test/java/com/nodoomscrolling/app/timer/FocusTimerEngineTest.kt` (6 tests covering start, tick, grace period, pause on distracted, resume on focused, complete, and emergency exit).
- [x] Left `camera/` and `ai/` untouched.

## Verification & Known Issues

- **Gradle unit tests:** `./gradlew testDebugUnitTest --no-daemon` -> **BUILD SUCCESSFUL** (17 tests run, 0 failed, 0 errors, 0 skipped):
  - `BlockerSessionBridgeTest`: 2 passed
  - `ShortFormFeedDetectorTest`: 4 passed
  - `FocusSessionStateMachineTest`: 5 passed
  - `FocusTimerEngineTest`: 6 passed
- **Known deprecation warning:** `app/build.gradle.kts` uses `kotlinOptions { jvmTarget = "17" }` (deprecated in Kotlin 2.2; non-blocking warning).
- **`main` branch has no commits yet:** Merge `feat/repo-bootstrap` -> `feat/app-blocker` -> `feat/timer-and-ui` via PR / maintainer flow.
- **Short-form feed resource IDs are heuristic:** Instagram/YouTube/TikTok view IDs should be tuned on real devices with Layout Inspector / `uiautomator dump`.
- **Manual AI test controls are temporary:** Remove or gate behind debug builds once Step 4 connects real `FocusSignal` events from `camera/` + `ai/`.

## How to Test Timer & UI

1. Run unit tests locally:
   ```bash
   ./gradlew testDebugUnitTest --no-daemon
   ```
2. Build & install the debug APK on an Android device/emulator:
   ```bash
   ./gradlew installDebug
   ```
3. On **Home / Setup**:
   - Pick a duration preset (`15m`, `25m`, `45m`, `60m`) or drag the custom slider (`5m–120m`).
   - Tap **Enable** next to the blocked-app count to open the Accessibility disclosure dialog and enable **No Doomscrolling** in Settings.
   - Toggle **Short-form feed blocking** on/off (persisted in DataStore).
   - Tap **Start Lock-In**.
4. On **Active Session**:
   - Confirm the countdown ticks down and status badge shows **Focused**.
   - Open a blocked app (e.g., Instagram/YouTube/TikTok) to verify `BlockedShieldActivity` shows the matching remaining time.
   - Tap **AI Distracted** -> badge switches to **Grace Period** with countdown; tap **AI Focused** before it expires to confirm it resumes without incrementing pause count.
   - Tap **AI Distracted** and wait for grace period to expire -> badge switches to **Paused**, pause count increments, remaining focus time freezes while elapsed/paused time continue.
   - Tap **AI Focused** to resume countdown.
   - Test **Emergency Exit** -> confirmation dialog appears -> confirm to end early, release blocking, persist session + pause logs to Room, and view **Session Summary**.
5. On **Session Summary**:
   - Verify Focused Time, Total Elapsed, Paused Time, and Pause Count match the run.
   - Tap **Return Home** to reset to `IDLE`.

## Next Tasks

### Step 4 — Camera & On-Device AI Pipeline (`feat/camera-ai-pipeline`)
Owner packages: `camera/` and `ai/`.
1. Implement `CameraMonitor` (`app/src/main/java/com/nodoomscrolling/app/camera/CameraMonitorContract.kt`) using **CameraX `1.6.2`** (`ProcessCameraProvider` + `ImageAnalysis` with `STRATEGY_KEEP_ONLY_LATEST`).
2. Implement `FocusDetector` (`app/src/main/java/com/nodoomscrolling/app/ai/FocusDetectorContract.kt`) emitting throttled `FocusSignal(isFocused, confidence, timestampMs)` on a `Flow`.
3. Keep all frame processing strictly in-memory on-device (never persist raw frames or transmit over network).
4. Handle camera permission denial, lifecycle pause/resume, and clean analyzer shutdown (`ImageProxy.close()` on every frame).
5. Wire debounced `FocusSignal` updates to `FocusTimerEngine.onDistractionDetected()` / `FocusTimerEngine.onFocusRestored()` (replacing or gating the manual test buttons in `ActiveSessionScreen`).
6. Add unit tests for signal debouncing/mapping logic and update `PROJECT_STATE.md`.

## Handoff Summary for the Next Agent

Read `AGENTS.md`, `PROJECT_STATE.md`, and `docs/ARCHITECTURE.md` first. Branch `feat/timer-and-ui` builds cleanly with `./gradlew testDebugUnitTest --no-daemon` (Gradle `8.13`, AGP `8.13.0`, Compose BOM `2026.06.01`, 17 unit tests passing). `camera/` and `ai/` were left untouched for Step 4.
