# TidePipe changelog

TidePipe is a privacy-focused fork of NewPipe. This file lists only
**TidePipe's own changes** relative to the pinned upstream base recorded in
`BASE`. Upstream changes are documented in NewPipe's release notes.

## Unreleased — based on NewPipe dev `a3e8fdeb` (0.29.3 series)

### Privacy

- Removed ACRA crash reporting entirely (sender/factory classes,
  `ch.acra:acra-core`, and the auto-service deps that existed only for it;
  `App.initACRA()` deleted). Errors remain local UI; reporting is always an
  explicit user action with a user-chosen recipient.
- Disabled automatic update checks (`ReleaseVersionUtil.isReleaseApk`
  pinned `false`): TidePipe never contacts an update server. Updates are
  manual via GitHub Releases / F-Droid / self-build.
- `android:allowBackup="false"` — history/subscriptions/settings are no
  longer swept into device/cloud backups.
- ErrorActivity: removed preset `crashreport@newpipe.schabi.org` recipient;
  issue link now points to the TidePipe tracker.
- `ShareUtils.installApp` web fallback: f-droid.org instead of Google Play.
- Privacy-policy link points to TidePipe `docs/PRIVACY.md`.

### TidePipe AI (new, off by default)

- Settings → TidePipe AI: master switch, on-device tools switch, opt-in
  remote AI switch with user-configured base URL/model/API key.
- On-device (offline, no new dependencies): extractive summary and keyword
  extraction (`LocalSummarizer`, unit-tested).
- Remote (opt-in only): OpenAI-compatible chat completions to the user's
  own endpoint; HTTPS enforced (loopback HTTP excepted); dedicated OkHttp
  client without the app downloader's cookies/interceptors.
- Assistant screen (`TideAiActivity`) reachable from settings and from a
  video page's secondary controls ("AI" button) with the video's
  title/description/URL as context.

### Performance

- `FeedDAO.getStreams`: history existence via `NOT EXISTS` instead of a
  row-multiplying `LEFT JOIN stream_history` (duplicates + arbitrary
  `LIMIT 500` truncation fixed).
- Batch stream-state loading (`getStatesByIds`, chunked `IN` queries)
  replaces per-item N+1 in `loadLocalStreamStateBatch`.
- `loadStreamState(InfoItem)`: single JOIN query instead of two sequential
  blocking queries in the bind path.
- Playlist metadata queries rewritten from correlated subqueries to JOINs.
- Room DB v10 (`MIGRATION_9_10`): indexes on
  `search_history(service_id, creation_date)` and `subscriptions(name)`;
  dropped redundant `stream_history(stream_id)` index.
- `InfoListAdapter`/`LocalItemListAdapter`: targeted
  range/item notifications instead of `notifyDataSetChanged()` on
  clear/header changes.

### Branding

- Renamed to TidePipe; application id `org.tidepipe` (installs side-by-side
  with NewPipe; migrate via backup export/import). Version
  `0.29.3-tide.1`. New wave adaptive icon.
- The `:shared` (Compose) and `:desktopApp` modules remain upstream
  NewPipe code, unchanged.

### Documentation & verification

- `README.md` (TidePipe), `docs/{PRIVACY,AI,BUILD,PERFORMANCE,AUDIT,REBASING,VERIFICATION}.md`,
  `scripts/verify_no_telemetry.sh`, this changelog. Upstream README kept at
  `docs/UPSTREAM_README.md`.
- CI workflow `.github/workflows/tidepipe-build.yml`.
