# AGENTS.md

Operational rules for every AI agent and contributor working in `No-Doomscrolling-APP`.

## Mandatory Session Workflow

1. **Read `PROJECT_STATE.md` first** before inspecting code, planning, or making any edits.
2. Check your active branch and ensure you are **never** committing or pushing directly to `main`.
3. Keep changes scoped to the package(s) assigned to your task.
4. **Update `PROJECT_STATE.md` before finishing** with:
   - What you completed (with file paths and branch name).
   - Any new known issues, build/test results, or blockers.
   - Clear next tasks for the next agent.

## Technology Stack (Pinned)

All dependency versions are managed in `gradle/libs.versions.toml`. Do not hardcode versions in module build scripts or bump pinned dependencies without an explicit task.

- **Language:** Kotlin `2.2.21` (JVM target `17`)
- **UI:** Jetpack Compose (BOM `2026.09.00`) + Material 3
- **Camera:** **CameraX `1.6.2`** (`camera-core`, `camera-camera2`, `camera-lifecycle`, `camera-view`, `camera-compose`) — strictly pinned
- **Persistence:** Room `2.8.5` (with KSP `2.2.21-2.0.5`)
- **Preferences:** DataStore Preferences `1.3.0`
- **Async:** Kotlin Coroutines `1.11.0` (`kotlinx-coroutines-core`, `kotlinx-coroutines-android`, `kotlinx-coroutines-test`)
- **Android SDK:** `minSdk = 26`, `compileSdk = 36`, `targetSdk = 36`

## Package Boundaries

Root package: `com.nodoomscrolling.app`

| Package | Responsibility | Allowed Dependencies | Forbidden |
|---|---|---|---|
| `ui/` | Compose screens, theme, ViewModels, UI state rendering | `timer/` (read state/send events), `data/` (settings/history via interfaces) | Direct CameraX capture loops, Accessibility/Overlay APIs, Room DAOs inside Composables |
| `timer/` | Session lifecycle state machine (`SessionState`, `SessionEvent`, `FocusSessionStateMachine`), countdown engine | Kotlin stdlib + Coroutines only | Android `Context`, Compose UI, CameraX, Room |
| `blocker/` | App/screen blocking enforcement, permission checks, overlay/accessibility integration | `timer/` (state observation), `data/` (blocked package list) | CameraX frames, AI inference, Compose business logic |
| `camera/` | CameraX `1.6.2` lifecycle, `ImageAnalysis` pipeline, frame throttling | Coroutines, AndroidX CameraX | Room writes, app blocking logic, UI rendering |
| `ai/` | On-device focus/distraction inference emitting `FocusSignal` | Coroutines (plus chosen on-device ML runtime) | Persisting raw camera frames, direct UI mutations, blocking logic |
| `data/` | Room database, entities, DAOs, DataStore preferences, repositories | Room, DataStore, Coroutines | Compose UI, CameraX, Blocker enforcement |

Cross-package communication must go through contracts/interfaces and Kotlin `Flow` / `StateFlow`.

## Branch Strategy

- **`main` is protected:** No direct commits or direct pushes to `main`.
- Always create a descriptive branch from the latest `main` (or the agreed base branch):
  - `feat/<short-scope>` for new features (e.g. `feat/blocker-accessibility-service`, `feat/camera-ai-pipeline`)
  - `fix/<short-scope>` for bug fixes
  - `docs/<short-scope>` for documentation-only updates
  - `refactor/<short-scope>` for non-behavioral refactors
- Open a pull request for review before merging into `main`.

## Commit Convention (Conventional Commits)

Every commit message must follow:

```
<type>(<optional scope>): <short imperative summary>
```

Allowed types:
- `feat`: new feature or capability
- `fix`: bug fix
- `docs`: documentation changes
- `chore`: build, tooling, dependencies, repo maintenance
- `refactor`: code change that neither fixes a bug nor adds a feature
- `test`: adding or updating tests
- `style`: formatting only (no logic change)

Examples:
- `chore(gradle): configure version catalog with CameraX 1.6.2`
- `feat(timer): add deterministic FocusSessionStateMachine`
- `docs: add AGENTS.md, PROJECT_STATE.md, and architecture spec`

## Privacy & Safety Rule

- Raw camera frames processed by `camera/` and `ai/` must remain strictly in-memory on-device and must never be written to disk or transmitted over the network.
