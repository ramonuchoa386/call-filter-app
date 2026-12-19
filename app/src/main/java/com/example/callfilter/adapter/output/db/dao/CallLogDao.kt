package com.example.callfilter.adapter.output.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.callfilter.adapter.output.db.entity.CallLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CallLogDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCallLog(log: CallLogEntity)

    @Query("SELECT * FROM call_logs ORDER BY timestamp DESC")
    fun getCallLogs(): Flow<List<CallLogEntity>>

    @Query("DELETE FROM call_logs WHERE id IN (:ids)")
    suspend fun deleteCallLogsByIds(ids: List<Long>)

    @Query("DELETE FROM call_logs WHERE timestamp < :timestampMillis")
    suspend fun deleteCallLogsOlderThan(timestampMillis: Long)

    @Query("SELECT timestamp FROM call_logs WHERE timestamp >= :sinceMillis")
    suspend fun getRecentTimestamps(sinceMillis: Long): List<Long>

    @Query("SELECT * FROM call_logs WHERE timestamp >= :sinceMillis")
    suspend fun getRecentCallLogs(sinceMillis: Long): List<CallLogEntity>
}