package com.sepehrirl.phonexray.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DeviceHealthDatabaseTest {
    private lateinit var database: DeviceHealthDatabase

    @Before
    fun createDatabase() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(
            context,
            DeviceHealthDatabase::class.java
        ).allowMainThreadQueries().build()
    }

    @After
    fun closeDatabase() {
        database.close()
    }

    @Test
    fun deletingAssessmentAlsoDeletesItsCategoryRows() = runBlocking {
        val assessmentId = database.healthDao().insertAssessment(
            HealthAssessmentEntity(
                deviceLabel = "test-device",
                overallScore = 90,
                coveragePercent = 100,
                overallConfidence = 1f,
                assessedAtEpochMs = 1_700_000_000_000,
                algorithmVersion = 1
            )
        )
        database.healthDao().insertCategories(
            listOf(
                HealthCategoryEntity(
                    assessmentId = assessmentId,
                    category = "BATTERY",
                    weight = 1,
                    score = 90,
                    status = "AVAILABLE",
                    confidence = 1f,
                    evidence = "test",
                    note = null
                )
            )
        )

        database.healthDao().deleteAssessment(assessmentId)

        val cursor = database.openHelper.readableDatabase.query(
            "SELECT COUNT(*) FROM health_category_results WHERE assessmentId = ?",
            arrayOf(assessmentId.toString())
        )
        cursor.use {
            assertTrue(it.moveToFirst())
            assertEquals(0, it.getInt(0))
        }
    }
}
