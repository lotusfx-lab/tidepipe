/*
 * SPDX-FileCopyrightText: 2018-2024 NewPipe contributors <https://newpipe.net>
 * SPDX-FileCopyrightText: 2025 NewPipe e.V. <https://newpipe-ev.de>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package org.schabi.newpipe.database.playlist.dao

import androidx.room3.Dao
import androidx.room3.DaoReturnTypeConverters
import androidx.room3.Query
import androidx.room3.RewriteQueriesToDropUnusedColumns
import androidx.room3.Transaction
import androidx.room3.rxjava3.RxDaoReturnTypeConverters
import io.reactivex.rxjava3.core.Flowable
import org.schabi.newpipe.database.BasicDAO
import org.schabi.newpipe.database.playlist.PlaylistDuplicatesEntry
import org.schabi.newpipe.database.playlist.PlaylistMetadataEntry
import org.schabi.newpipe.database.playlist.PlaylistStreamEntry
import org.schabi.newpipe.database.playlist.model.PlaylistEntity.Companion.DEFAULT_THUMBNAIL_ID
import org.schabi.newpipe.database.playlist.model.PlaylistStreamEntity

@Dao
@DaoReturnTypeConverters(RxDaoReturnTypeConverters::class)
interface PlaylistStreamDAO : BasicDAO<PlaylistStreamEntity> {

    @Query("SELECT * FROM playlist_stream_join")
    override fun getAll(): Flowable<List<PlaylistStreamEntity>>

    @Query("DELETE FROM playlist_stream_join")
    override fun deleteAll(): Int

    override fun listByService(serviceId: Int): Flowable<List<PlaylistStreamEntity>> {
        throw UnsupportedOperationException()
    }

    @Query("DELETE FROM playlist_stream_join WHERE playlist_id = :playlistId")
    fun deleteBatch(playlistId: Long)

    @Query("SELECT COALESCE(MAX(join_index), -1) FROM playlist_stream_join WHERE playlist_id = :playlistId")
    fun getMaximumIndexOf(playlistId: Long): Flowable<Int>

    @Query(
        """
        SELECT CASE WHEN COUNT(*) != 0 then stream_id ELSE $DEFAULT_THUMBNAIL_ID END
        FROM streams

        LEFT JOIN playlist_stream_join
        ON uid = stream_id

        WHERE playlist_id = :playlistId LIMIT 1
        """
    )
    fun getAutomaticThumbnailStreamId(playlistId: Long): Flowable<Long>

    // get ids of streams of the given playlist then merge with the stream metadata
    @RewriteQueriesToDropUnusedColumns
    @Transaction
    @Query(
        """
        SELECT * FROM streams

        INNER JOIN (SELECT stream_id, join_index FROM playlist_stream_join WHERE playlist_id = :playlistId)
        ON uid = stream_id

        LEFT JOIN (SELECT stream_id AS stream_id_alias, progress_time FROM stream_state )
        ON uid = stream_id_alias

        ORDER BY join_index ASC
        """
    )
    fun getOrderedStreamsOf(playlistId: Long): Flowable<MutableList<PlaylistStreamEntry>>

    // If a playlist has no streams, there won’t be any rows in the **playlist_stream_join** table
    // that have a foreign key to that playlist. Thus, the **playlist_id** will not have a
    // corresponding value in any rows of the join table. So, if you group by the **playlist_id**,
    // only playlists that contain videos are grouped and displayed. Look at #9642 #13055

    // TidePipe perf: thumbnail_url is fetched with a JOIN instead of a
    // correlated scalar subquery executed once per playlist row.
    @Transaction
    @Query(
        """
        SELECT p.uid, p.name, p.is_thumbnail_permanent, p.thumbnail_stream_id,
        p.display_index, t.thumbnail_url AS thumbnail_url,

        COALESCE(COUNT(ps.playlist_id), 0) AS streamCount FROM playlists p

        LEFT JOIN playlist_stream_join ps
        ON p.uid = ps.playlist_id

        LEFT JOIN streams t
        ON t.uid = p.thumbnail_stream_id

        GROUP BY p.uid
        ORDER BY p.display_index
        """
    )
    fun getPlaylistMetadata(): Flowable<MutableList<PlaylistMetadataEntry>>

    @RewriteQueriesToDropUnusedColumns
    @Transaction
    @Query(
        """
        SELECT *, MIN(join_index) FROM streams

        INNER JOIN (SELECT stream_id, join_index FROM playlist_stream_join WHERE playlist_id = :playlistId)
        ON uid = stream_id

        LEFT JOIN (SELECT stream_id AS stream_id_alias, progress_time FROM stream_state )
        ON uid = stream_id_alias

        GROUP BY uid
        ORDER BY MIN(join_index) ASC
        """
    )
    fun getStreamsWithoutDuplicates(playlistId: Long): Flowable<MutableList<PlaylistStreamEntry>>

    // If a playlist has no streams, there won’t be any rows in the **playlist_stream_join** table
    // that have a foreign key to that playlist. Thus, the **playlist_id** will not have a
    // corresponding value in any rows of the join table. So, if you group by the **playlist_id**,
    // only playlists that contain videos are grouped and displayed. Look at #9642 #13055

    // TidePipe perf: same JOIN rewrite as getPlaylistMetadata above; the
    // containment count joins playlist items (s) while the thumbnail joins
    // the playlist's thumbnail stream (t).
    @Transaction
    @Query(
        """
        SELECT p.uid, p.name, p.is_thumbnail_permanent, p.thumbnail_stream_id,
        p.display_index, t.thumbnail_url AS thumbnail_url,

        COALESCE(COUNT(ps.playlist_id), 0) AS streamCount,
        COALESCE(SUM(s.url = :streamUrl), 0) AS timesStreamIsContained FROM playlists p

        LEFT JOIN playlist_stream_join ps
        ON p.uid = ps.playlist_id

        LEFT JOIN streams s
        ON s.uid = ps.stream_id

        LEFT JOIN streams t
        ON t.uid = p.thumbnail_stream_id

        GROUP BY p.uid
        ORDER BY p.display_index, p.name
        """
    )
    fun getPlaylistDuplicatesMetadata(streamUrl: String): Flowable<MutableList<PlaylistDuplicatesEntry>>

    @Transaction
    fun updatePlaylistStreams(playlistId: Long, joinEntities: List<PlaylistStreamEntity>) {
        deleteBatch(playlistId)
        insertAll(joinEntities)
    }
}
