package com.example.data

import com.example.domain.Carrier
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class RechargeHistoryItem(
    val id: Long,
    val carrier: Carrier,
    val timestampMillis: Long,
    val status: OperationStatus
)

class RechargeHistoryRepository(
    private val dao: RechargeHistoryDao
) {
    val historyItems: Flow<List<RechargeHistoryItem>> = dao.observeAll().map { entities ->
        entities.mapNotNull { entity ->
            val carrier = Carrier.fromId(entity.carrierId) ?: return@mapNotNull null
            val status = runCatching { OperationStatus.valueOf(entity.status) }
                .getOrDefault(OperationStatus.PREPARED)
            RechargeHistoryItem(
                id = entity.id,
                carrier = carrier,
                timestampMillis = entity.timestampMillis,
                status = status
            )
        }
    }

    suspend fun recordOperation(
        carrier: Carrier,
        status: OperationStatus,
        timestampMillis: Long = System.currentTimeMillis()
    ) {
        dao.insert(
            RechargeHistoryEntity(
                carrierId = carrier.id,
                timestampMillis = timestampMillis,
                status = status.name
            )
        )
    }

    suspend fun clearHistory() {
        dao.clearAll()
    }
}
