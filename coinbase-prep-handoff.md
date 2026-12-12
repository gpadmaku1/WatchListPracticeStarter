# Context handoff: Coinbase Mobile SWE interview prep

Read this first. It summarizes a previous conversation so you can pick up where it left off.

## About me
- 7 years of industry experience, mainly Android (Kotlin, Jetpack Compose).
- Recently laid off. Long term I want to move toward generalist / backend software engineering roles, using Kotlin/JVM as the bridge.
- Right now I'm preparing for a **Coinbase Mobile SWE virtual onsite**, about a week away.

## The Coinbase loop (from their prep slides)
1. **Tech Execution (60 min):** pair-program a small, staged, single-screen feature in Jetpack Compose from a starter project they provide. Covers state, user input, async behavior, and one focused test. Graded on correctness, code quality, testing and error handling, debugging, communication, and AI usage where allowed. Get a working core feature first; finishing every extension isn't required.
2. **Domain (60 min):** build a native Kotlin feature using live public data (network requests). Any AI tool is allowed.
3. **System Design (60 min):** design a frontend/mobile system from scratch on the CodeSignal whiteboard. Covers architecture and patterns, scalability, performance, reliability, component and data model design, and trade-offs.
4. **Behavioral (45 min, with an eng leader):** career progression, a complex project, technical communication, adaptability, and **specific examples of using AI tools** and their impact.

Coinbase values: mission is "increase economic freedom in the world"; candid and kind feedback; efficient, data-informed execution; comfort with ambiguity.

## One-week plan we agreed on
- Day 1: download the starter project, confirm it runs, set up an AI tool, timed warm-up.
- Days 2–3: timed coding practice (live-data crypto price app; staged features with a ViewModel test).
- Days 4–5: mobile system design framework, practised on Coinbase-style prompts (live prices/watchlist, buy/sell flow with idempotency, offline portfolio, paginated transaction history).
- Day 6: behavioral stories in STAR format (including two AI-usage stories and a short layoff/career narrative).
- Day 7: full mock, then rest.

## Where we are now: Tech Execution practice
I'm working on a mock round in `WatchlistPracticeStarter` (a "Crypto Watchlist" feature):
- Stage 1: load assets from a flaky `FakeAssetRepository`, with loading and error states plus retry.
- Stage 2: case-insensitive search by name or symbol, an empty state, and a 300 ms debounce as a bonus.
- Stage 3: favorite star with an optimistic update, rollback and a Snackbar on failure, and correct behavior on rapid double taps.
- Stage 4: one ViewModel unit test with `runTest` and a deterministic fake (for example, the rollback when `setFavorite` fails).
- Extras: favorites-first sort, pull to refresh.

The rules: 60-minute timer, one stage at a time, narrate out loud.

## How I want you to help
- **Act as the interviewer.** Don't write the solution for me unless I ask. When I share code, review it against the rubric: what's strong, what would cost points, and how a senior engineer would handle the tricky parts (single `StateFlow<UiState>`, sealed UI states, per-item pending favorite updates or job cancellation, not swallowing `CancellationException`, `BigDecimal` for money, deterministic tests).
- Then help with the next practice round (Domain-style live-data app), system design mocks, and behavioral stories.
