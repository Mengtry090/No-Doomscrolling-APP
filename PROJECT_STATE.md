# PROJECT_STATE.md

> **Rule:** Every agent must read this file before starting work and update it before finishing.

## Current Status

- **Phase:** Repository bootstrap complete (ready for parallel subsystem implementation)
- **Active Branch:** `feat/repo-bootstrap`
- **Last Updated:** 2026-12-22
- **Last Agent:** Lead Android Engineer (bootstrap)

## Completed Items

- [x] Initialized Kotlin + Jetpack Compose Android project structure under `app/` (`com.nodoomscrolling.app`).
- [x] Configured Gradle version catalog (`gradle/libs.versions.toml`) pinning:
  - CameraX `1.6.2` (`camera-core`, `camera-camera2`, `camera-lifecycle`, `camera-view`, `camera-compose`)
  - Room `2.8.5` (with KSP `2.2.21-2.0.5`)
  - DataStore Preferences `1.3.0`
  - Kotlin Coroutines `1.11.0`
  - Compose BOM `2026.09.00`, Kotlin `2.2.21`, AGP `8.13.0`, `compileSdk = 36`, `targetSdk = 36`, `minSdk = 26`
- [x] Created all required package boundaries with clean starter contracts:
  - `ui/` — `ui/theme/Theme.kt`, `ui/FocusScreen.kt`
  - `timer/` — `timer/SessionState.kt`, `timer/FocusSessionStateMachine.kt`
  - `blocker/` — `blocker/BlockerContract.kt`
  - `camera/` — `camera/CameraMonitorContract.kt`
  - `ai/` — `ai/FocusDetectorContract.kt`
  - `data/` — `data/FocusSessionEntity.kt`, `data/FocusSessionDao.kt`, `data/FocusDatabase.kt`, `data/UserPreferencesDataStore.kt`
- [x] Added unit test skeleton for session state machine transitions (`app/src/test/java/com/nodoomscrolling/app/timer/FocusSessionStateMachineTest.kt`).
- [x] Added documentation files:
  - `AGENTS.md`
  - `PROJECT_STATE.md`
  - `docs/ARCHITECTURE.md`
- [x] Committed cleanly on `feat/repo-bootstrap` with Conventional Commits and pushed to GitHub.

## Known Issues / Notes

- **No Gradle Wrapper committed yet:** `gradlew`, `gradlew.bat`, and `gradle/wrapper/` were not generated during bootstrap. The next agent with full Gradle network access should run `gradle wrapper` and commit the wrapper files on a branch (or alongside the first build-verified PR).
- **Build & unit tests not executed yet in this VM:** The environment has Gradle `8.8` installed globally, while `agp = "8.13.0"` expects Gradle `8.13+`. Once `gradlew` is generated for Gradle `8.13+` (or `agp` is matched to local tooling), run `./gradlew testDebugUnitTest` and record the exact result here.
- **`main` branch has no commits yet:** This repository was initialized with an unborn `main` branch. Merge `feat/repo-bootstrap` via PR (or agreed maintainer flow) so `main` has the bootstrap baseline before branching dependent PRs.
- **No DI framework selected yet:** `NoDoomscrollingApp` is intentionally minimal; choose manual DI container vs. Hilt/Koin only once subsystem implementations agree on wiring.

## Next Tasks

### 1. Blocker Agent (`feat/blocker-core`)
Owner package: `blocker/` (may read `timer/` state and `data/UserPreferencesDataStore`).
1. Implement `BlockerController` (`app/src/main/java/com/nodoomscrolling/app/blocker/BlockerContract.kt`).
2. Add the chosen Android enforcement mechanism (e.g., `AccessibilityService` or `UsageStatsManager` + overlay prompt) and declare the required service/permissions in `AndroidManifest.xml`.
3. Add a permission-check & onboarding helper so `ui/` can guide the user to enable blocking permissions without leaking Android framework details into `timer/`.
4. React to `SessionState` transitions from `FocusSessionStateMachine`:
   - Enforce blocking during `RUNNING_FOCUSED` and `GRACE_PERIOD`.
   - Maintain/escalate blocking prompt during `PAUSED_DISTRACTED`.
   - Release blocking on `IDLE` and `COMPLETED`.
5. Add unit tests for package-matching and state-reaction logic.
6. Update `PROJECT_STATE.md` before finishing.

### 2. Camera/AI Agent (`feat/camera-ai-pipeline`)
Owner packages: `camera/` and `ai/`.
1. Implement `CameraMonitor` (`app/src/main/java/com/nodoomscrolling/app/camera/CameraMonitorContract.kt`) using **CameraX `1.6.2`** (`ProcessCameraProvider` + `ImageAnalysis` with backpressure `STRATEGY_KEEP_ONLY_LATEST`).
2. Implement `FocusDetector` (`app/src/main/java/com/nodoomscrolling/app/ai/FocusDetectorContract.kt`) emitting throttled `FocusSignal(isFocused, confidence, timestampMs)` on a `Flow`.
3. Keep all frame processing strictly in-memory on-device (never persist raw frames or send over network).
4. Handle camera permission denial, lifecycle pause/resume, and clean analyzer shutdown (`ImageProxy.close()` on every frame).
5. Map debounced `FocusSignal` updates to `SessionEvent.DistractionDetected` and `SessionEvent.FocusRestored` (document thresholds in `docs/ARCHITECTURE.md` if tuned).
6. Add unit tests for signal debouncing/mapping logic.
7. Update `PROJECT_STATE.md` before finishing.

## Handoff Summary for the Next Agent

Start by reading `AGENTS.md`, this file (`PROJECT_STATE.md`), and `docs/ARCHITECTURE.md`. Branch off `feat/repo-bootstrap` (or `main` once `feat/repo-bootstrap` is merged) using `feat/<scope>`. The contracts in `blocker/BlockerContract.kt`, `camera/CameraMonitorContract.kt`, `ai/FocusDetectorContract.kt`, and `timer/SessionState.kt` are ready to be implemented independently with minimal merge conflicts.
