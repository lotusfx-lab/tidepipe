/*
 * SPDX-FileCopyrightText: 2018-2021 NewPipe contributors <https://newpipe.net>
 * SPDX-FileCopyrightText: 2025 NewPipe e.V. <https://newpipe-ev.de>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package org.schabi.newpipe.database.stream.dao

import androidx.room3.Dao
import androidx.room3.DaoReturnTypeConverters
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.rxjava3.RxDaoReturnTypeConverters
import io.reactivex.rxjava3.core.Flowable
import org.schabi.newpipe.database.BasicDAO
import org.schabi.newpipe.database.stream.model.StreamStateEntity

@Dao
@DaoReturnTypeConverters(RxDaoReturnTypeConverters::class)
interface StreamStateDAO : BasicDAO<StreamStateEntity> {

    @Query("SELECT * FROM " + StreamStateEntity.STREAM_STATE_TABLE)
    override fun getAll(): Flowable<List<StreamStateEntity>>

    @Query("DELETE FROM " + StreamStateEntity.STREAM_STATE_TABLE)
    override fun deleteAll(): Int

    override fun listByService(serviceId: Int): Flowable<List<StreamStateEntity>> {
        throw UnsupportedOperationException()
    }

    @Query("SELECT * FROM " + StreamStateEntity.STREAM_STATE_TABLE + " WHERE " + StreamStateEntity.JOIN_STREAM_ID + " = :streamId")
    fun getState(streamId: Long): Flowable<MutableList<StreamStateEntity>>

    // TidePipe perf: batch-fetch states for many streams in a single query
    // instead of one query per stream (was an N+1 in
    // HistoryRecordManager.loadLocalStreamStateBatch).
    @Query("SELECT * FROM " + StreamStateEntity.STREAM_STATE_TABLE + " WHERE " + StreamStateEntity.JOIN_STREAM_ID + " IN (:streamIds)")
    fun getStatesByIds(streamIds: List<Long>): Flowable<List<StreamStateEntity>>

    // TidePipe perf: resolve a state straight from (serviceId, url) with one
    // JOIN instead of loading the stream row first and then its state
    // (was two sequential blocking queries in the item-bind path).
    @Query(
        "SELECT ss.* FROM " + StreamStateEntity.STREAM_STATE_TABLE + " ss" +
            " INNER JOIN streams s ON s.uid = ss." + StreamStateEntity.JOIN_STREAM_ID +
            " WHERE s.service_id = :serviceId AND s.url = :url"
    )
    fun getStateForServiceUrl(serviceId: Int, url: String): Flowable<List<StreamStateEntity>>

    @Query("DELETE FROM " + StreamStateEntity.STREAM_STATE_TABLE + " WHERE " + StreamStateEntity.JOIN_STREAM_ID + " = :streamId")
    fun deleteState(streamId: Long): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    fun silentInsertInternal(streamState: StreamStateEntity)

    @Transaction
    fun upsert(stream: StreamStateEntity): Long {
        silentInsertInternal(stream)
        return update(stream).toLong()
    }
}
