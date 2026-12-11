# Verifying TidePipe

How to check the claims in `docs/PRIVACY.md`, `docs/AI.md` and
`docs/PERFORMANCE.md` yourself. Everything here is runnable without trusting
the author.

## 1. Mechanical checks (no device, no SDK needed)

```bash
./scripts/verify_no_telemetry.sh
```

Asserts: no ACRA/auto-service in build files or sources; crash-report
inbox address gone; `ReleaseVersionUtil.isReleaseApk` forced `false`;
`allowBackup=false`; every TidePipe AI preference defaults to `false`;
no default remote-AI endpoint string in code. Exit code 0 = pass.

## 2. Dependency graph (needs SDK/Gradle)

```bash
./gradlew :app:dependencies --configuration debugRuntimeClasspath | grep -i acra
# (expect: no matches)
```

## 3. Unit tests

```bash
./gradlew :app:testDebugUnitTest --tests "*LocalSummarizerTest*"
./gradlew :app:testDebugUnitTest   # full upstream suite + TidePipe tests
```

## 4. Build

```bash
./gradlew :app:assembleDebug
```

Room validates every DAO query during compilation — a green build is
evidence the perf-rewritten SQL (`FeedDAO` NOT EXISTS, playlist JOINs,
batch state queries, DB v10 schema) is well-formed against the schema.

## 5. On-device checks (recommended before release)

1. Fresh install: Settings → TidePipe AI shows master/local/remote all
   **off**; the assistant's buttons are disabled with an explanatory status.
2. Video page → AI button (under secondary controls) opens the assistant
   with the video context; local summarize/keywords work in airplane mode.
3. Enable remote AI without base URL/model → "Ask remote AI" stays disabled.
4. Feed: no duplicated videos after watching the same video repeatedly
   (the old `LEFT JOIN stream_history` bug).
5. Lists: progress bars appear on partially watched items (stream-state
   JOIN) without jank.
6. Packet capture (optional, strong evidence): with update checks and AI
   off, a fresh TidePipe should contact only the content services the user
   browses — no update server, no crash-report host, no AI endpoint.

## 6. Database migration 9→10

Install a v9-era build (or upstream), use it briefly (history/subscriptions
created), then install TidePipe over it and confirm data survives
(automatic `MIGRATION_9_10`: two `CREATE INDEX`, one `DROP INDEX`).
Alternatively run upstream's `DatabaseMigrationTest` plus a manual 9→10
check in Android Studio's Database Inspector.
