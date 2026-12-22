# Architecture Specification

## Overview

**No Doomscrolling** is an offline-first Android app built with Kotlin, Jetpack Compose, CameraX `1.6.2`, Room `2.8.5`, DataStore `1.3.0`, and Kotlin Coroutines `1.11.0`.

High-level data flow:

```mermaid
flowchart LR
    CAM["camera/ (CameraX 1.6.2)"] --> AI["ai/ (FocusDetector)"]
    AI -->|FocusSignal Flow| TIMER["timer/ (FocusSessionStateMachine)"]
    UI["ui/ (Compose)"] -->|SessionEvent| TIMER
    TIMER -->|SessionState StateFlow| UI
    TIMER -->|SessionState StateFlow| BLOCKER["blocker/ (BlockerController)"]
    TIMER -->|Completed/Summary| DATA["data/ (Room & DataStore)"]
    DATA -->|Preferences & History| UI
    DATA -->|Blocked Packages| BLOCKER
```

## Package Responsibilities

- `ui/` — Jetpack Compose screens, Material 3 theme, and UI state rendering.
- `timer/` — Pure Kotlin session state machine and countdown coordinator (no Android framework dependency).
- `blocker/` — App/screen blocking enforcement and permission verification.
- `camera/` — CameraX `1.6.2` frame acquisition and lifecycle binding.
- `ai/` — On-device attention/distraction inference emitting `FocusSignal`.
- `data/` — Room database (`FocusDatabase`, `FocusSessionDao`, `FocusSessionEntity`) and Preferences DataStore (`UserPreferencesDataStore`).

## Session State Machine

Source of truth: `app/src/main/java/com/nodoomscrolling/app/timer/SessionState.kt` and `FocusSessionStateMachine.kt`.

### States

| State | Meaning | Timer Behavior | Blocker Behavior | Camera/AI Behavior |
|---|---|---|---|---|
| `IDLE` | No active focus session. | Stopped / reset | Disabled | Stopped |
| `RUNNING_FOCUSED` | Active session; user is focused. | Counting down | Enabled | Monitoring |
| `GRACE_PERIOD` | Distraction detected; waiting before pausing so brief glances do not penalize the user. | Countdown continues (or shows warning); grace timer running | Enabled (with warning) | Monitoring |
| `PAUSED_DISTRACTED` | Grace period expired without regaining focus. | Paused | Enabled / escalated prompt | Monitoring (to detect return) |
| `COMPLETED` | Planned focus duration reached. | Stopped; persist summary to Room | Disabled | Stopped |

### State Transition Diagram

```mermaid
stateDiagram-v2
    [*] --> IDLE
    IDLE --> RUNNING_FOCUSED: StartSession

    RUNNING_FOCUSED --> GRACE_PERIOD: DistractionDetected
    RUNNING_FOCUSED --> COMPLETED: TimerCompleted
    RUNNING_FOCUSED --> IDLE: Reset

    GRACE_PERIOD --> RUNNING_FOCUSED: FocusRestored
    GRACE_PERIOD --> PAUSED_DISTRACTED: GracePeriodExpired
    GRACE_PERIOD --> COMPLETED: TimerCompleted
    GRACE_PERIOD --> IDLE: Reset

    PAUSED_DISTRACTED --> RUNNING_FOCUSED: FocusRestored
    PAUSED_DISTRACTED --> IDLE: Reset

    COMPLETED --> IDLE: Reset
    COMPLETED --> RUNNING_FOCUSED: StartSession
```

### Invariants

1. Invalid `(state, event)` pairs are **no-ops** — they return the current state unchanged.
2. `FocusSessionStateMachine` must remain pure Kotlin + Coroutines so it is fast and deterministic to unit test on the JVM.
3. The grace period duration is user-configurable via `UserPreferencesDataStore.gracePeriodSeconds` (default `10` seconds).
4. Raw camera frames never leave memory and are never stored in Room or DataStore.
