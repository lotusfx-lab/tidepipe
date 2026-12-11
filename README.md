# TidePipe

A privacy-focused fork of [NewPipe](https://github.com/TeamNewPipe/NewPipe)
— the libre lightweight streaming front-end for Android — with telemetry
removed, performance fixes, and optional AI (on-device + opt-in remote,
off by default). Fork of `TeamNewPipe/NewPipe` @ `a3e8fdeb` (see `BASE`);
upstream's own README is preserved at [`docs/UPSTREAM_README.md`](docs/UPSTREAM_README.md).

> **Honesty box:** TidePipe does not merely disable upstream telemetry —
> the ACRA crash-reporting code and dependency are **deleted**, and the
> automatic update-check channel is **pinned off** in source. Local AI is
> deterministic extractive text processing, not a language model; remote
> AI talks only to an endpoint **you** configure. Details and limitations:
> [`docs/PRIVACY.md`](docs/PRIVACY.md).

Docs: [Privacy](docs/PRIVACY.md) · [AI](docs/AI.md) ·
[Performance](docs/PERFORMANCE.md) · [Audit](docs/AUDIT.md) ·
[Build](docs/BUILD.md) · [Verification](docs/VERIFICATION.md) ·
[Rebasing](docs/REBASING.md) · [Changelog](CHANGELOG.md)

- **Base (pinned):** `TeamNewPipe/NewPipe` dev @
  `a3e8fdeb0857f5854963a9ece9c3f099d78fc088` (enforced/recorded in `BASE`)
- **Application id:** `org.tidepipe` — installs side-by-side with NewPipe;
  migrate data via Settings → Backup and restore (export in NewPipe,
  import in TidePipe).
- **Version:** `0.29.3-tide.1` (upstream version + TidePipe suffix)
- **License:** GPLv3 (upstream NewPipe license, unchanged)

## TidePipe vs upstream NewPipe

| Surface | Upstream NewPipe | TidePipe |
|---|---|---|
| Crash reporting | ACRA initialized in `App`; custom sender routes stack traces to local error UI; error emails pre-addressed to upstream crash inbox | **Removed entirely** (code + `ch.acra` dependency + auto-service). Errors are local UI only; sharing is an explicit user action with a user-chosen recipient |
| Analytics / telemetry SDKs | None shipped | None shipped (verified by script) |
| Automatic update checks | Worker + consent prompt + update settings for signed release channel | **Disabled in source** (`isReleaseApk` pinned false); manual updates only, zero phone-home |
| Backup leakage | `allowBackup=true` | `allowBackup=false` |
| Suggested-app fallback | `market://` → Google Play web | `market://` → F-Droid web page |
| Privacy policy link | newpipe.net/legal/privacy | TidePipe `docs/PRIVACY.md` |
| AI features | None | **TidePipe AI**: offline extractive summary/keywords + opt-in remote chat (user endpoint). **All off by default** |
| Feed query | `LEFT JOIN stream_history` multiplies rows; `LIMIT 500` truncates arbitrarily | `NOT EXISTS` existence test — no duplicates |
| Stream-state loading | N+1 per-item blocking queries (batch + bind paths) | Chunked `IN (…)` batch + single-JOIN lookup |
| Playlist metadata | Correlated subquery per row | JOIN rewrite |
| DB indices | `stream_history(stream_id)` index duplicating PK prefix; no `search_history(service_id, date)` / `subscriptions(name)` | DB v10 migration: adds the two useful indices, drops the redundant one |
| Adapter updates | `notifyDataSetChanged()` on clear/header change | Targeted range/item notifications |
| App identity | NewPipe / `org.schabi.newpipe` | TidePipe / `org.tidepipe`, teal wave adaptive icon (API 26+) |

Everything not listed is upstream NewPipe behavior, including contacting
the content services you browse (YouTube/PeerTube/…) — see
[`docs/PRIVACY.md`](docs/PRIVACY.md) for exactly what that means.

## Quick start

```bash
# Verify the privacy invariants (no SDK needed)
./scripts/verify_no_telemetry.sh

# Build (JDK 21 + Android SDK 37 required; see docs/BUILD.md)
./gradlew :app:assembleDebug
# Low-memory hosts:
./gradlew --no-daemon --max-workers=2 -Dorg.gradle.jvmargs=-Xmx1400m :app:assembleDebug

# Unit tests (includes TidePipe LocalSummarizerTest)
./gradlew :app:testDebugUnitTest --tests "*LocalSummarizerTest*"
```

Releases: GitHub Releases of this fork (manual-update model — TidePipe
never checks for updates itself). CI: `.github/workflows/tidepipe-build.yml`
builds the continuous APK + runs tests and the privacy verification.

## Layout

Standard NewPipe multi-module layout (`:app`, `:shared`, `:desktopApp`);
TidePipe's Android app is the `:app` module. TidePipe additions:

- `app/src/main/java/org/schabi/newpipe/tideai/` — TidePipe AI package
- `app/src/main/java/org/schabi/newpipe/settings/TideAiSettingsFragment.java` + `res/xml/tide_ai_settings.xml`
- `docs/` — PRIVACY, AI, BUILD, PERFORMANCE, AUDIT, REBASING, VERIFICATION
- `scripts/verify_no_telemetry.sh`, `BASE`, `CHANGELOG.md`

The `:shared` (Compose) and `:desktopApp` modules are upstream code,
unchanged by TidePipe.

## Credits

NewPipe © the NewPipe contributors / NewPipe e.V., GPLv3 — see
`docs/UPSTREAM_README.md` and upstream's NOTICE/history. TidePipe is an
independent fork, not affiliated with TeamNewPipe. Trademark note: the app
is renamed TidePipe (application id `org.tidepipe`) to avoid confusion with
upstream branding; internal package names remain `org.schabi.newpipe`
(upstream's namespace) to minimize fork divergence.
