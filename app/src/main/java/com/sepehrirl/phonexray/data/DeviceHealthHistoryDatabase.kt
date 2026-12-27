package com.sepehrirl.phonexray.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.withTransaction
import com.sepehrirl.phonexray.domain.DeviceHealthAssessment
import com.sepehrirl.phonexray.domain.HealthCategory
import com.sepehrirl.phonexray.domain.HealthCategoryResult
import com.sepehrirl.phonexray.domain.HealthDataStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Entity(tableName = "health_assessments")
data class HealthAssessmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val deviceLabel: String,
    val overallScore: Int?,
    val coveragePercent: Int,
    val overallConfidence: Float,
    val assessedAtEpochMs: Long,
    val algorithmVersion: Int
)

@Entity(
    tableName = "health_category_results",
    foreignKeys = [ForeignKey(
        entity = HealthAssessmentEntity::class,
        parentColumns = ["id"],
        childColumns = ["assessmentId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("assessmentId")]
)
data class HealthCategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val assessmentId: Long,
    val category: String,
    val weight: Int,
    val score: Int?,
    val status: String,
    val confidence: Float,
    val evidence: String,
    val note: String?
)

data class HealthAssessmentWithCategories(
    @Embedded val assessment: HealthAssessmentEntity,
    @Relation(parentColumn = "id", entityColumn = "assessmentId")
    val categories: List<HealthCategoryEntity>
)

@Dao
interface DeviceHealthDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAssessment(entity: HealthAssessmentEntity): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCategories(entities: List<HealthCategoryEntity>)

    @Transaction
    @Query("SELECT * FROM health_assessments ORDER BY assessedAtEpochMs DESC")
    fun observeHistory(): Flow<List<HealthAssessmentWithCategories>>

    @Query("DELETE FROM health_assessments WHERE id = :assessmentId")
    suspend fun deleteAssessment(assessmentId: Long)

    @Query("DELETE FROM health_assessments")
    suspend fun deleteAll()
}

@Database(
    entities = [HealthAssessmentEntity::class, HealthCategoryEntity::class],
    version = 1,
    exportSchema = false
)
abstract class DeviceHealthDatabase : RoomDatabase() {
    abstract fun healthDao(): DeviceHealthDao

    companion object {
        @Volatile private var instance: DeviceHealthDatabase? = null

        fun getInstance(context: Context): DeviceHealthDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    DeviceHealthDatabase::class.java,
                    "phonexray_health_history.db"
                ).build().also { instance = it }
            }
    }
}

data class SavedHealthAssessment(
    val id: Long,
    val deviceLabel: String,
    val assessment: DeviceHealthAssessment
)

class DeviceHealthHistoryRepository(context: Context) {
    private val database = DeviceHealthDatabase.getInstance(context)
    private val dao = database.healthDao()

    val history: Flow<List<SavedHealthAssessment>> = dao.observeHistory().map { rows ->
        rows.map { row ->
            SavedHealthAssessment(
                id = row.assessment.id,
                deviceLabel = row.assessment.deviceLabel,
                assessment = DeviceHealthAssessment(
                    overallScore = row.assessment.overallScore,
                    coveragePercent = row.assessment.coveragePercent,
                    overallConfidence = row.assessment.overallConfidence,
                    assessedAtEpochMs = row.assessment.assessedAtEpochMs,
                    algorithmVersion = row.assessment.algorithmVersion,
                    categories = row.categories.mapNotNull { item ->
                        val category = runCatching { HealthCategory.valueOf(item.category) }.getOrNull()
                            ?: return@mapNotNull null
                        HealthCategoryResult(
                            category = category,
                            weight = item.weight,
                            score = item.score,
                            status = runCatching { HealthDataStatus.valueOf(item.status) }
                                .getOrDefault(HealthDataStatus.ERROR),
                            confidence = item.confidence,
                            evidence = item.evidence.split(EVIDENCE_SEPARATOR).filter { it.isNotBlank() },
                            note = item.note
                        )
                    }
                )
            )
        }
    }

    suspend fun save(deviceLabel: String, assessment: DeviceHealthAssessment): Long =
        database.withTransaction {
            val id = dao.insertAssessment(
                HealthAssessmentEntity(
                    deviceLabel = deviceLabel,
                    overallScore = assessment.overallScore,
                    coveragePercent = assessment.coveragePercent,
                    overallConfidence = assessment.overallConfidence,
                    assessedAtEpochMs = assessment.assessedAtEpochMs,
                    algorithmVersion = assessment.algorithmVersion
                )
            )
            dao.insertCategories(assessment.categories.map { item ->
                HealthCategoryEntity(
                    assessmentId = id,
                    category = item.category.name,
                    weight = item.weight,
                    score = item.score,
                    status = item.status.name,
                    confidence = item.confidence,
                    evidence = item.evidence.joinToString(EVIDENCE_SEPARATOR),
                    note = item.note
                )
            })
            id
        }

    suspend fun delete(id: Long) = dao.deleteAssessment(id)
    suspend fun deleteAll() = dao.deleteAll()

    private companion object {
        const val EVIDENCE_SEPARATOR = "\u001F"
    }
}
