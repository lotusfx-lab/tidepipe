#!/bin/sh
# TidePipe privacy verification.
#
# Mechanically checks the load-bearing claims of docs/PRIVACY.md:
#   1. ACRA crash reporting fully removed (sources + build files)
#   2. auto-service (ACRA-only) gone
#   3. upstream crash-report inbox address gone
#   4. automatic update checks disabled at the gate (isReleaseApk == false)
#   5. android:allowBackup=false
#   6. every TidePipe AI preference defaults to false
#   7. no default remote-AI endpoint baked into code/resources
#
# Exit 0 = all checks pass. Run from the repo root; safe anywhere (no SDK).

set -u
cd "$(dirname "$0")/.." || exit 1

failures=0

check_absent() {
    # $1 = description, $2 = grep pattern, $3.. = paths
    desc="$1"; pattern="$2"; shift 2
    if grep -rniE "$pattern" "$@" >/dev/null 2>&1; then
        echo "FAIL: $desc"
        grep -rniE "$pattern" "$@" | head -5 | sed 's/^/    /'
        failures=$((failures + 1))
    else
        echo "ok:   $desc"
    fi
}

check_present() {
    desc="$1"; pattern="$2"; shift 2
    if grep -rE "$pattern" "$@" >/dev/null 2>&1; then
        echo "ok:   $desc"
    else
        echo "FAIL: $desc (pattern not found: $pattern)"
        failures=$((failures + 1))
    fi
}

# 1+2. ACRA and auto-service removed everywhere they used to live
# Matches dependency declarations only (comments mentioning the removal are fine).
check_absent "ACRA removed from build files" \
    'libs\.acra|ch\.acra|autoservice-(google|zacsweers)|google-autoservice|zacsweers-autoservice' gradle/libs.versions.toml app/build.gradle.kts build.gradle.kts shared/build.gradle.kts desktopApp/build.gradle.kts 2>/dev/null
check_absent "no ACRA classes in app sources" \
    'org\.acra|AcraReportSender' app/src/main/java
check_absent "App.kt has no ACRA init" \
    'initACRA|isACRASenderServiceProcess|CoreConfigurationBuilder' app/src/main/java/org/schabi/newpipe/App.kt

# 3. Upstream crash-report inbox must not be preset anywhere in app sources
check_absent "no preset upstream crash-report address" \
    'crashreport@newpipe\.schabi\.org' app/src/main/java shared/src/commonMain shared/src/androidMain

# 4. Update-check gate pinned off
check_present "ReleaseVersionUtil.isReleaseApk forced false" \
    'val isReleaseApk: Boolean = false' app/src/main/java/org/schabi/newpipe/util/ReleaseVersionUtil.kt

# 5. Backups disabled
check_present "allowBackup=false in manifest" \
    'android:allowBackup="false"' app/src/main/AndroidManifest.xml

# 6. TidePipe AI defaults all false (master, local, remote)
ai_defaults=$(grep -c 'android:defaultValue="false"' app/src/main/res/xml/tide_ai_settings.xml)
if [ "$ai_defaults" -ge 3 ]; then
    echo "ok:   TidePipe AI switches default to false ($ai_defaults found)"
else
    echo "FAIL: TidePipe AI switches must default to false (found $ai_defaults defaultValue=false)"
    failures=$((failures + 1))
fi
check_absent "no preference defaults to true in tide_ai_settings.xml" \
    'defaultValue="true"' app/src/main/res/xml/tide_ai_settings.xml

# 7. No baked-in remote AI endpoint (example text in summaries exempted by
#    checking Kotlin sources only; the settings XML example is documentation)
check_absent "no default AI endpoint in Kotlin sources" \
    'api\.openai\.com|api\.anthropic\.com' app/src/main/java/org/schabi/newpipe/tideai

# Bonus: TideAiSettings gate requires explicit configuration
check_present "remote AI gated on enabled+baseUrl+model" \
    'isRemoteConfigured' app/src/main/java/org/schabi/newpipe/tideai/TideAiSettings.kt

echo
if [ "$failures" -gt 0 ]; then
    echo "RESULT: $failures check(s) FAILED"
    exit 1
fi
echo "RESULT: all TidePipe privacy checks passed"
