package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Local operation history entry.
 * Intentionally stores ONLY carrier identifier, timestamp, and operation status.
 * Card numbers and USSD codes are NEVER persisted.
 */
@Entity(tableName = "recharge_history")
data class RechargeHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val carrierId: String,
    val timestampMillis: Long,
    val status: String
)
