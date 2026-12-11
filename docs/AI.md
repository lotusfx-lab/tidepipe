# TidePipe AI

TidePipe adds an optional AI assistant ("TidePipe AI") with two modes:

1. **On-device tools (offline)** — extractive summary + keyword extraction.
2. **Remote AI (opt-in)** — chat completions against an OpenAI-compatible
   endpoint **you** configure.

**Everything is off by default.** A master switch plus per-mode switches in
Settings → TidePipe AI must all be enabled before anything runs. See
`docs/PRIVACY.md` for the full privacy contract.

## Where to find it

- Settings → **TidePipe AI** (master switch, per-mode switches, remote
  configuration, and "Open TidePipe AI assistant").
- On a video page: tap the title to reveal secondary controls, then **AI**.
  The assistant opens with that video's title, description and URL as
  context.
- The assistant screen also works standalone (from settings): paste any text
  to summarize/keyword locally, or ask a question remotely about pasted text.

## On-device tools (local mode)

Implemented in pure Kotlin with zero new dependencies
(`org.schabi.newpipe.tideai.LocalSummarizer`):

- **Summarize (on-device)** — extractive summarization: sentences are scored
  by content-word frequency (stopwords and URLs removed first) with a small
  bonus for early sentences; the top sentences are returned in original
  order.
- **Keywords (on-device)** — most frequent content words of the text.

Honest scope: these are deterministic text algorithms, **not** a generative
language model. No model is downloaded, no ML framework is bundled, and no
network request is made — local mode works fully offline (airplane mode
included). Quality is "useful skim", not "understands the video".

## Remote AI (opt-in mode)

Implemented in `org.schabi.newpipe.tideai.RemoteAiClient` (OkHttp, already a
dependency; a dedicated client with no cookies/interceptors from the app
downloader):

- Protocol: OpenAI-compatible `POST {base}/chat/completions` with
  `model`, `messages` (system + user), `temperature 0.3`.
- Configuration (Settings → TidePipe AI): enable remote AI, enter **base
  URL** (e.g. `https://api.openai.com/v1`, `https://ollama.example.com/v1`,
  or a self-hosted gateway; a trailing `/chat/completions` is also accepted),
  **model** name, and an optional **API key** (sent as
  `Authorization: Bearer …` only to your endpoint).
- HTTPS is enforced; plain HTTP is accepted only for loopback hosts
  (`localhost`, `127.0.0.1`, `10.0.2.2`). Requests timeout at 15s connect /
  60s read / 90s total.
- What is sent: your prompt, plus (when opened from a video page) the video
  title, the first ~8000 characters of its description, and its URL as
  context. **Your chosen provider sees all of that**, under its own privacy
  policy. There is no TidePipe server in between — TidePipe operates no AI
  backend and has no default endpoint.
- Defaults that protect you: remote AI requires the master switch **and**
  the remote switch **and** a non-empty base URL + model before the button
  is even enabled (`TideAiSettings.isRemoteConfigured`).

### API key storage — limitation

The API key is stored in the app's private `SharedPreferences` on-device
only (seeded from the settings screen). It is not hardware-encrypted.
Anyone with root/device access can read it. Prefer provider keys with
spending limits/scopes, and self-hosted endpoints where possible.

## Files

| File | Role |
|---|---|
| `app/src/main/java/org/schabi/newpipe/tideai/TideAiSettings.kt` | preference keys + gating logic |
| `app/src/main/java/org/schabi/newpipe/tideai/LocalSummarizer.kt` | offline extractive summary/keywords (pure Kotlin, unit-tested) |
| `app/src/main/java/org/schabi/newpipe/tideai/RemoteAiClient.kt` | opt-in OpenAI-compatible client |
| `app/src/main/java/org/schabi/newpipe/tideai/TideAiActivity.kt` | assistant UI (programmatic views) |
| `app/src/main/java/org/schabi/newpipe/settings/TideAiSettingsFragment.java` | settings screen logic |
| `app/src/main/res/xml/tide_ai_settings.xml` | settings preferences XML |
| `app/src/main/res/xml/main_settings.xml` | "TidePipe AI" entry in main settings |
| `app/src/main/java/org/schabi/newpipe/fragments/detail/VideoDetailFragment.java` | "AI" button in secondary controls |
| `app/src/test/java/org/schabi/newpipe/tideai/LocalSummarizerTest.kt` | unit tests for local mode |

## Verification

- `scripts/verify_no_telemetry.sh` asserts all AI preference defaults are
  `false` and no default remote endpoint exists in code.
- Unit tests: `./gradlew :app:testDebugUnitTest --tests "*LocalSummarizerTest*"`
