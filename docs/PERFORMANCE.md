# TidePipe performance changes

Performance work in TidePipe targets measured hot spots in upstream
NewPipe's list/feed bind paths and Room layer. Every change below is a
source-level fix; there are no "tuning" flags. Room compiles and validates
all DAO SQL at build time.

## Implemented in TidePipe

### Database (Room)

1. **Feed duplicate-row fix** (`FeedDAO.getStreams`): the query used to
   `LEFT JOIN stream_history` only to test existence (`sh.stream_id IS NULL`).
   Because `stream_history`'s PK is `(stream_id, access_date)`, every past
   watch multiplied output rows and the `LIMIT 500` truncated arbitrarily.
   Existence is now tested with `NOT EXISTS (SELECT 1 FROM stream_history …)`
   — one row per feed stream, PK-prefix lookup.
2. **Batch stream-state loading** (`StreamStateDAO.getStatesByIds` +
   `HistoryRecordManager.loadLocalStreamStateBatch`): was one blocking query
   per playlist item (N+1) inside a `Single.fromCallable`. Now ids are
   collected, fetched with chunked `IN (…)` queries (500 ids/chunk, below
   SQLite's variable limit), and mapped back preserving order/nulls.
3. **Single-JOIN stream-state lookup** (`StreamStateDAO.getStateForServiceUrl`):
   `loadStreamState(InfoItem)` previously ran two sequential blocking
   queries (stream by (service,url), then state by uid). One JOIN now
   resolves it — this runs in item-bind paths.
4. **Playlist metadata JOINs** (`PlaylistStreamDAO.getPlaylistMetadata`,
   `getPlaylistDuplicatesMetadata`): thumbnail URL was a correlated scalar
   subquery per playlist row; rewritten as `LEFT JOIN streams` on the
   thumbnail stream id.
5. **DB v10 indices + migration 9→10** (`Migrations.MIGRATION_9_10`):
   - `search_history(service_id, creation_date)` — covers
     `SearchHistoryDAO.listByService` and `ORDER BY creation_date DESC`.
   - `subscriptions(name)` — supports `ORDER BY name` in `SubscriptionDAO`.
   - Dropped redundant `index_stream_history_stream_id` (duplicated the
     `(stream_id, access_date)` PK prefix).
   Migration is three index statements; schema JSON (`10.json`) is generated
   by Room during the build. Existing databases migrate automatically;
   user data is untouched.

### UI / adapters

6. **Targeted adapter notifications** (`InfoListAdapter`,
   `LocalItemListAdapter`): `clearStreamItemList()` now emits
   `notifyItemRangeRemoved(offset, count)` and `setHeaderSupplier()` emits
   insert/remove/change at position 0 instead of `notifyDataSetChanged()`
   (which rebinds every visible row).

### Removal wins

7. **ACRA dependency removed** — one fewer library initialized at startup
   (see `docs/PRIVACY.md`); also removes its sender-service process checks
   from `Application.attachBaseContext`.

## Known remaining opportunities (documented, not yet implemented)

From the TidePipe performance audit of the pinned upstream base. These were
deliberately left out of the first TidePipe release because each needs
either wider refactors or device-level benchmarking this environment
cannot provide:

- **Bind-path DB access remains** in `StreamMiniInfoItemHolder` /
  `LocalPlaylistStreamItemHolder` / `LocalStatisticStreamItemHolder`
  (`loadStreamState(...).blockingGet()` per bind, now 1 query instead of 2).
  Proper fix: preload a `Map<streamId, state>` in the adapter layer.
- **`StreamDAO.upsertAll` / `SubscriptionDAO.upsertAll`** still resolve
  insert-conflicts with one query per conflicting row. Batch via row-value
  `IN` after the silent insert; needs care with the merge semantics in
  `compareAndUpdateStream`.
- **`LocalPlaylistViewModel.removeWatchedStreams`** still blocks on
  `firstElement()`/`blockingGet()` and queries the playlist thumbnail
  inside a loop (constant per playlist — hoist it). Restructure to
  `Flowable.zip` + `subscribeOn(Schedulers.io())`.
- **`runBlocking` sites**: `NewPipeDatabase.checkpoint()`,
  `LocalPlaylistManager.appendToPlaylist()`,
  `FeedLoadManager`'s `DatabaseConsumer` — replace with coroutine/Rx
  IO-scheduled transactions.
- **Full-list rebinds** in `FeedFragment.updateRelativeTimeViews()` and
  `highlightNewItemsAfter()` (whole-range `notifyItemRangeChanged(0, …)` on
  every resume/feed update); limit to visible/changed items.
- **Per-bind SharedPreferences reads** via
  `DependentPreferenceHelper.getPositionsInListsEnabled()` in holders —
  cache with invalidation on preference change.
- **Coil requests without target size** in
  `CoilHelper.getImageRequest()` decode full-resolution list thumbnails;
  add view-based sizing (needs visual regression checks).
- **Pagination**: `FeedDAO.getStreams` still caps at 500 rows;
  playlist/history list queries load full tables. Add
  `LIMIT/OFFSET` parameters with stable ordering where callers stream pages.
- **`LIKE '%…%'` scans** in `SubscriptionDAO` name filters (small tables;
  FTS or prefix matching if they grow).

Contributions implementing any of the above are welcome — please include
before/after observations (e.g. `adb shell dumpsys gfxinfo`, Room query
plans via `EXPLAIN QUERY PLAN`) in the PR.
