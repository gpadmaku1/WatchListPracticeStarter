# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Purpose of this repo

This is an **interview-practice project**, not a product. The user is preparing for a Coinbase Mobile SWE virtual onsite and uses this project for timed mock "Tech Execution" rounds. Read `coinbase-prep-handoff.md` at the start of a session. It has the full context: the interview loop, the one-week plan, and how the user wants help.

**How to help (from the handoff):**
- Act as the **interviewer**. Don't write the solution unless the user asks for it.
- When the user shares code, review it against the rubric: correctness, code quality, testing and error handling, debugging, and communication. Say what's strong, what would cost points, and how a senior engineer would handle the tricky parts:
  - a single `StateFlow<UiState>` with sealed UI states
  - per-item pending favorite updates, or job cancellation, so rapid double taps behave correctly
  - never swallowing `CancellationException` in `catch` blocks
  - `BigDecimal` for money, never `Double`
  - deterministic tests (fake repository, no randomness, `runTest`)
- Work one stage at a time. The user is timing themselves (60 min) and narrating out loud.

## The exercise

`app/src/main/java/com/example/watchlistpracticestarter/WatchlistPracticeStarter.kt` holds the staged task spec in its header comment (Stage 1: load with loading, error and retry; Stage 2: search with debounce; Stage 3: optimistic favorites with rollback and a Snackbar; Stage 4: one ViewModel test). It also holds the `Asset` model, the `AssetRepository` interface and `FakeAssetRepository`.

- `FakeAssetRepository` simulates a flaky network (random delays, 30% failure rate by default). Treat it as **given starter code: don't modify it**. For tests, write a separate deterministic fake, or pass `failureRate = 0.0` or `1.0` and a seeded `Random`.
- Gotcha: that file declares `package com.example.watchlist` but lives in the `watchlistpracticestarter` directory. Code in `com.example.watchlistpracticestarter` (for example `MainActivity`) has to import from `com.example.watchlist`.
- `MainActivity.kt` is still the template's `Greeting`. The watchlist screen has to be wired in there.
- The exercise's extra dependencies are already in the build: `lifecycle-viewmodel-compose`, `lifecycle-runtime-compose` (both on the `lifecycleRuntimeKtx` version) and `kotlinx-coroutines-test` (testImplementation). New dependencies go in `gradle/libs.versions.toml` first, then `app/build.gradle.kts`.
- The user wants to make project changes themselves (build files, exercise code). Show the change; don't apply it unless they ask.

## Build setup

Single `:app` module. AGP 9.x with built-in Kotlin (there is no separate `kotlin-android` plugin, only `kotlin.compose`). Compose BOM, Material3, compileSdk and targetSdk 37, minSdk 24, Java 11. All dependency versions live in `gradle/libs.versions.toml`.

## Commands

```bash
./gradlew assembleDebug                 # build
./gradlew installDebug                  # install on a connected device or emulator
./gradlew testDebugUnitTest             # JVM unit tests (ViewModel tests go in app/src/test)
./gradlew testDebugUnitTest --tests "com.example.watchlistpracticestarter.SomeTest"            # single class
./gradlew testDebugUnitTest --tests "com.example.watchlistpracticestarter.SomeTest.someMethod" # single test
./gradlew connectedDebugAndroidTest     # instrumented and Compose UI tests (needs a device)
./gradlew lint                          # Android lint
```

ViewModel tests that use `viewModelScope` need `Dispatchers.setMain(StandardTestDispatcher())` (or a `MainDispatcherRule`), because JVM unit tests don't have a main looper.
