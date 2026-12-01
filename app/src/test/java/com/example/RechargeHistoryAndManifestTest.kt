package com.example

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppDatabase
import com.example.data.OperationStatus
import com.example.data.RechargeHistoryEntity
import com.example.data.RechargeHistoryRepository
import com.example.domain.Carrier
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RechargeHistoryAndManifestTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var repository: RechargeHistoryRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = RechargeHistoryRepository(db.rechargeHistoryDao())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `history entity schema does not contain card number or ussd code fields`() {
        val fieldNames = RechargeHistoryEntity::class.java.declaredFields
            .filter { !it.isSynthetic && !java.lang.reflect.Modifier.isStatic(it.modifiers) }
            .map { it.name }
            .toSet()
        assertEquals(setOf("id", "carrierId", "timestampMillis", "status"), fieldNames)
    }

    @Test
    fun `repository records and clears local operations without sensitive data`() = runTest {
        repository.recordOperation(Carrier.LIBYANA, OperationStatus.DIAL_LAUNCHED, timestampMillis = 1000L)
        repository.recordOperation(Carrier.ALMADAR, OperationStatus.DIAL_FAILED, timestampMillis = 2000L)

        val items = repository.historyItems.first()
        assertEquals(2, items.size)
        assertEquals(Carrier.ALMADAR, items[0].carrier)
        assertEquals(OperationStatus.DIAL_FAILED, items[0].status)
        assertEquals(Carrier.LIBYANA, items[1].carrier)
        assertEquals(OperationStatus.DIAL_LAUNCHED, items[1].status)

        repository.clearHistory()
        assertTrue(repository.historyItems.first().isEmpty())
    }

    @Test
    fun `manifest declares CAMERA only and excludes INTERNET and CALL_PHONE`() {
        val packageInfo = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_PERMISSIONS
        )
        val requested = packageInfo.requestedPermissions?.toSet().orEmpty()

        assertTrue(Manifest.permission.CAMERA in requested)
        assertFalse(Manifest.permission.INTERNET in requested)
        assertFalse(Manifest.permission.CALL_PHONE in requested)
    }
}
