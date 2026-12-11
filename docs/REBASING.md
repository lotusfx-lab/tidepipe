# Rebasing TidePipe onto a newer NewPipe

TidePipe is a source fork. Its changes live on the `tidepipe` branch as a
small number of topical commits on top of the pinned upstream commit
recorded in `BASE`. Rebase by replaying those commits onto the new base —
the same workflow used for any maintained fork.

## Layout of the change set

```
upstream <new-base>
  └─ TidePipe commits (in order):
       1. Pin upstream NewPipe base for TidePipe fork        (BASE)
       2. privacy: remove ACRA crash reporting, disable update phone-home
       3. perf: batch stream-state queries, feed dedupe, playlist JOINs,
          DB indices v10, targeted adapter notifications
       4. feat(ai): TidePipe AI (local + opt-in remote)      (new package, additive)
       5. branding: TidePipe name / applicationId / version  (build files + strings)
       6. docs: README/docs/scripts/CHANGELOG                 (documentation only)
```

Commits 2–5 are the only ones that can conflict. Commit 4 is additive (new
package + one button + settings registration) and should rebase cleanly
unless upstream reorganizes settings or the video-detail layout.

## Procedure

```bash
git fetch upstream
git checkout tidepipe
git rebase --onto upstream/<new-branch-or-tag> <old-BASE-commit> tidepipe
# resolve conflicts (see per-area notes below), then:
./scripts/verify_no_telemetry.sh
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

Then update `BASE` (commit hash/date/subject) in a new "Pin upstream…"
commit, or amend commit 1's `BASE` file. Record the new pin in `CHANGELOG.md`.

## Per-area conflict notes

- **Privacy (commit 2):** if upstream changes `App.kt` initialization,
  re-apply the ACRA excisions (imports, `initACRA`, `attachBaseContext`).
  If upstream adds a new telemetry/crash SDK, remove it the same way and
  extend `docs/AUDIT.md` + `scripts/verify_no_telemetry.sh`.
  `ReleaseVersionUtil.isReleaseApk` must stay `false` — if upstream refactors
  update checks, re-pin the gate at the earliest scheduling point.
- **Performance (commit 3):** watch `FeedDAO.getStreams` (SQL text conflicts
  likely if upstream touches the feed query — keep the `NOT EXISTS` form),
  `PlaylistStreamDAO` metadata queries, and the DB layer. If upstream bumps
  `DB_VER` past 10, renumber `MIGRATION_9_10` accordingly and keep the index
  changes; regenerate/commit the new Room schema JSON. If upstream already
  added the same indices, drop the duplicate migration steps (Room schema
  diff will show it).
- **AI (commit 4):** settings registration points are
  `SettingsResourceRegistry`, `res/xml/main_settings.xml`, and the secondary
  controls in `res/layout/fragment_video_detail.xml` +
  `VideoDetailFragment` click wiring. Re-anchor if upstream moves them.
- **Branding (commit 5):** `buildSrc/ProjectConfig.kt` (version name),
  `app/build.gradle.kts` (`applicationId`, `resValue app_name`), strings.
  Upstream version-code/name bumps will conflict here by design — take
  upstream's numbers, re-append the TidePipe suffix.

## After rebasing

1. `./scripts/verify_no_telemetry.sh` must pass.
2. `:app:testDebugUnitTest` (includes `LocalSummarizerTest` and upstream's
   `NewVersionManagerTest`).
3. `:app:assembleDebug` (validates all DAO SQL via Room).
4. Manual smoke on device: feed loads without duplicates, playlist list
   thumbnails correct, player progress bars in lists correct, AI settings
   defaults all off, video-page AI button opens assistant.
5. Update `BASE`, `CHANGELOG.md`, and the base line in `docs/AUDIT.md`.

## Branch hygiene

- `dev` in this fork mirrors upstream `dev` (fast-forward only; used as the
  rebase staging branch).
- `tidepipe` is the release branch and the repo's default branch. Never
  force-push it; rebase locally and push normally during development, or
  merge (not rebase) if the branch has been released from.
