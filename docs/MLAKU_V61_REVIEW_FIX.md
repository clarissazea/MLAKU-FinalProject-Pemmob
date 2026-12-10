# Mlaku V6.1 — Revision report

Baseline: FP-Pemmob-Mlaku(1).zip. Original Home, Explore, Saved Trips, Poppins and green palette retained; new components are added in place. No commit, push or merge was performed. The output is a standalone clean source project (not a Git clone).

| Area | Changes | Verification |
|---|---|---|
| MainActivity | Form category/date/time/origin/budget type, participant controls, background planner, alternatives, editing, cost breakdown, route screen, photo recognition, startup splash, GPS/sensor status | Source syntax parsed; Android runtime pending |
| GPS | Removed synthetic Location creation, coarse/fine permissions, provider updates, stale fix handling, manual origin/map/address alternatives, live Explore marker | Android device/emulator pending |
| TripPlanner / TripSchedule | Retained local catalog and search; persisted input budget type and meal preferences; retain options for infeasible plan; no budget overflow | Isolated Java model smoke tests passed |
| TripStore | Stable row ID for save/update/delete; save reports success/failure; same database schema | Android SQLite runtime pending |
| Ui | Fixed missing alpha on border/nav colors; existing fonts and color palette retained | Visual emulator pending |
| Backend | Retained endpoints; configurable Gemini 3.8 Flash default, updated client timeout, UI health check | Live Gemini/API pending |
| Gradle | Removed duplicate include app; added Foojay resolver 1.0.0; retained wrapper, checksum, AGP and existing JDK criteria; added org.json test dependency | Gradle download blocked by network, not built |
| Repository hygiene | Excluded build outputs, .git, machine-specific caches/IDE settings/local.properties and redundant nested directory from full distribution; gitignore extended | Archive validation |

## Model smoke test
Compiled actual revised TripPlanner.java and TripSchedule.java using OpenJDK 21 javac --release 17, with a temporary in-memory org.json shim external to the Android project. This isolates model logic and in-memory serialization; not an Android runtime or actual JSON parser test. A JUnit real-JSON round-trip test has been added but is pending Gradle execution.

The randomized planner may produce other valid combinations. The test checks budget invariants, required meals, time windows and retained input options. Allocation includes reserve and optional shopping.

PASS budget=100000 travelers=1 allocated=95000 stops=6 categories=[]
PASS budget=200000 travelers=2 allocated=195000 stops=5 categories=[]
PASS budget=300000 travelers=1 allocated=288000 stops=8 categories=[]
PASS budget=400000 travelers=2 allocated=385000 stops=8 categories=[]
PASS budget=500000 travelers=3 allocated=490000 stops=8 categories=[]
PASS budget=500000 travelers=1 allocated=440000 stops=5 categories=[Pantai, Mall & Shopping]
PASS budget=20000 travelers=1 allocated=0 stops=0 categories=[]
PASS budget=200000 travelers=1 allocated=115000 stops=6 categories=[Alam]

## Static checks
- Java parser: 14 Java source/test files parsed successfully using javac compiler API (Java 17 syntax). This does not resolve Android dependencies or guarantee type correctness.
- XML parser: 14 app XML files parsed successfully.
- Full build attempt: Gradle wrapper could not fetch its distribution (`UnknownHostException: services.gradle.org`). Android SDK/emulator unavailable in this environment. Build, JUnit, app run and live integrations remain pending.

## Remaining manual acceptance tests
1. Open clean archive in Android Studio and sync with compatible AGP/SDK/JDK.
2. Build and install on Pixel 6; verify every original page layout and splash.
3. Test total/per-person budget, category combinations, dates, impossible requests, alternative/edit/save/delete, and full route/segment.
4. Test GPS permission allowed/denied, approximate location, provider disabled, stale location, emulator coordinate and real phone. Validate map/address picker.
5. Test camera and gallery, cancel, image replacement, offline backend, configured backend and actual Gemini response.
6. Test sensor permission, unsupported sensors, foreground tracking and lifecycle.
7. If any failure occurs, retain source and capture the first relevant Gradle/compiler/logcat error.

Scope intentionally not expanded to new authentication/payment, real-time attraction prices/hours, transit routing, or continuous background tracking. Existing UI is preserved rather than completely redesigned. No claims of pixel-identical UI or end-to-end Android functionality are made before device validation.
