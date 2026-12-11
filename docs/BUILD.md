# Building TidePipe

TidePipe is a source fork of NewPipe (Android app module `:app`, plus the
upstream `:shared` and `:desktopApp` modules). It builds with the standard
NewPipe toolchain — no custom build system.

## Requirements

- JDK 21 (the build pins `jvmToolchain(21)`)
- Android SDK with:
  - platform `android-37` (compile SDK 37; the platform package is
    `platforms;android-37` — on some mirrors it is distributed as
    `android-37.2`, in which case symlink/rename it to `android-37`)
  - build-tools (37.x)
  - platform-tools (for `adb`)
- ~29 GB free disk for SDK + Gradle caches + build outputs (dependencies
  download on first build).

`ANDROID_HOME` (or `ANDROID_SDK_ROOT`) must point at the SDK, or set
`sdk.dir` in `local.properties` (git-ignored).

## Build

```bash
# Debug APK (app id org.tidepipe.debug)
./gradlew :app:assembleDebug

# Release-type build with R8 (continuous flavor uses the debug key)
./gradlew :app:assembleContinuous

# Unit tests (includes TidePipe's LocalSummarizerTest)
./gradlew :app:testDebugUnitTest --tests "*LocalSummarizerTest*"

# Privacy verification (no Android SDK needed)
./scripts/verify_no_telemetry.sh
```

Notes:

- The `preDebugBuild` task by default also runs checkstyle/ktlint
  (ktlint may reformat sources). To compile without the format step:
  `./gradlew -DskipFormatKtlint :app:compileDebugKotlin`.
- On low-memory hosts (~4 GB RAM), limit the build:
  `./gradlew --no-daemon --max-workers=2 -Dorg.gradle.jvmargs=-Xmx1400m -Dkotlin.incremental=false :app:assembleDebug`
- The desktop (`:desktopApp`) and iOS (`:shared` apple targets) modules are
  upstream NewPipe code and are not TidePipe's supported surface; the
  Android app is what releases ship.

## Install / migrate from NewPipe

TidePipe uses its own application id (`org.tidepipe`), so it installs
side-by-side with NewPipe and does **not** inherit NewPipe's data
automatically. To migrate: in NewPipe use Settings → Backup and restore →
Export, then in TidePipe import the backup file.

## CI

`.github/workflows/tidepipe-build.yml` builds `:app:assembleDebug` on a
GitHub-hosted runner on push/PR to the `tidepipe` branch, and
`scripts/verify_no_telemetry.sh` runs there too. Local results and CI
results should agree; if they don't, trust the local clean build first
(cache state differs).

## Signing releases

Release signing configuration is the user's own responsibility (upstream
NewPipe signs with its own key; TidePipe builds must never be signed with
it). Configure your own keystore locally (not committed) and keep it out of
git. See `docs/REBASING.md` before changing signing setup.
