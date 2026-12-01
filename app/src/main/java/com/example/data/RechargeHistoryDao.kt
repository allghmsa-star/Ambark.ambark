package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RechargeHistoryDao {
    @Query("SELECT * FROM recharge_history ORDER BY timestampMillis DESC")
    fun observeAll(): Flow<List<RechargeHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: RechargeHistoryEntity)

    @Query("DELETE FROM recharge_history")
    suspend fun clearAll()
}
