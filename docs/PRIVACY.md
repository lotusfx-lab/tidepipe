# TidePipe privacy model

TidePipe is a privacy-focused fork of [NewPipe](https://github.com/TeamNewPipe/NewPipe)
(pinned upstream base: see `BASE`). This document states exactly what TidePipe
does and does not send anywhere, and what remains true of the upstream design
that a fork cannot change. Read `docs/AUDIT.md` for the per-surface inventory
with file references.

## What TidePipe never does

- **No analytics, no telemetry, no ads SDKs.** TidePipe's dependency list
  contains no Firebase, Sentry, Crashlytics, Amplitude, Mixpanel or similar
  SDK (verified by `scripts/verify_no_telemetry.sh` against
  `gradle/libs.versions.toml` and the module build files).
- **No crash reporting.** Upstream's ACRA integration (`ch.acra:acra-core`,
  `AcraReportSender`/`AcraReportSenderFactory`, `App.initACRA()`) is
  **removed**, together with the `auto-service` dependencies that existed
  only for it. Uncaught exceptions are handled by Android itself. In-app
  errors still display locally via `ErrorActivity`; *sending* a report is
  always an explicit user action (share sheet with a recipient the user
  picks, or the TidePipe issue tracker in a browser) — never automatic.
- **No automatic update checks.** `ReleaseVersionUtil.isReleaseApk` is
  permanently `false` in TidePipe, which disables `NewVersionWorker` and
  hides the upstream update screens. TidePipe never contacts an update
  server to discover new versions. You update by reinstalling from wherever
  you got TidePipe (GitHub Releases, F-Droid when published, or your own
  build). The shared module's Compose `BuildInfo.isReleaseApk` certificate
  check is unchanged upstream code; in practice a TidePipe-signed build
  never matches TeamNewPipe's certificate, so that path is off too.
- **No backup leakage.** `android:allowBackup="false"`: watch history,
  subscriptions and preferences are not silently copied into device/cloud
  backups. Export manually via Settings → Backup and restore if needed.
- **No AI network traffic by default.** All TidePipe AI features are off by
  default. On-device tools never use the network. Remote AI only ever
  contacts the endpoint *you* configure, only after you enable it and enter
  a base URL + model. See `docs/AI.md`.
- **No Google Play fallback.** The "install suggested app" web fallback
  points to f-droid.org instead of play.google.com (`ShareUtils.installApp`).

## What still leaves the device (by design of the app itself)

NewPipe/TidePipe is a streaming front-end: to play/search content it must
contact the services you browse (YouTube, PeerTube instances you add,
Bandcamp, SoundCloud, media.ccc.de). Those services see your IP address and
the content you request — that is inherent to the app's purpose and is not
changed by this fork. Things to know:

- **YouTube** requests go to Google's servers exactly as upstream (the
  extractor library is unmodified). A VPN/Tor is the only way to hide your
  IP from them; TidePipe cannot do that for you.
- **PeerTube** instances are user-added; each instance sees its own traffic.
- **Thumbnails/images** are fetched from the same services (via Coil +
  OkHttp, upstream behavior).
- **Shared links / "open in browser"** are user-initiated.
- **Error reports** only leave the device when *you* tap share/report, to a
  recipient *you* choose (no preset upstream crash-report inbox anymore).

## Threat model & non-goals

In scope: third-party telemetry/analytics SDKs shipped in the APK, automatic
crash-report collection, automatic update-check phone-homes, backup copies of
history/subscriptions, accidental AI traffic.

Out of scope / non-goals: the extractor talking to the services you browse
(above), a compromised/malicious build host or signing key, websites seeing
your IP, ISP-level observation (use a VPN/Tor), and upstream NewPipe's own
privacy properties (which are already strong: no accounts, data stored
locally). TidePipe does not add accounts, sync, or any TidePipe-operated
server. There is no TidePipe backend.

## Honest limitations

- **Removed ≠ never existed upstream.** ACRA removal is a real source-level
  removal in TidePipe (code + dependency deleted), unlike config-only
  forks. The `aboutlibraries.json` generated asset may still list ACRA
  until the next full build regenerates it; the dependency itself is gone.
- **Local AI is not an LLM.** The on-device tools are deterministic,
  dependency-free text algorithms (extractive summary + keywords). They run
  offline but do not "understand" text like a language model.
- **Remote AI sends content to your chosen endpoint.** Title/description of
  the video and your prompt will be visible to that provider, under its
  privacy policy. Defaults protect you; enabling remote AI is your choice.
- **API keys are stored in the app's private SharedPreferences** (not
  hardware-backed encrypted storage). Any app with root access to the
  device can read them. Use a scoped/limited key.
- **Updates are manual, forever, by design.** You own the update cadence;
  check GitHub Releases of this fork.
- **The shared/desktop modules are upstream code**, including the Compose
  settings `BuildInfo` implementation. TidePipe's Android app is the
  supported surface; desktop/iOS builds are not rebranded.
