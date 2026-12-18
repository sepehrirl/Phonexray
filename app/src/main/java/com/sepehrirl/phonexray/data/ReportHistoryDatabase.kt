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
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "diagnostic_reports")
data class ReportEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val deviceLabel: String,
    val generatedAtEpochMs: Long,
    val availableCount: Int,
    val totalCount: Int
)

@Entity(
    tableName = "diagnostic_report_entries",
    foreignKeys = [ForeignKey(
        entity = ReportEntity::class,
        parentColumns = ["id"],
        childColumns = ["reportId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("reportId")]
)
data class ReportEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val reportId: Long,
    val title: String,
    val value: String?,
    val status: String,
    val source: String,
    val confidence: Float,
    val capturedAtEpochMs: Long,
    val note: String?
)

data class ReportWithEntries(
    @Embedded val report: ReportEntity,
    @Relation(parentColumn = "id", entityColumn = "reportId")
    val entries: List<ReportEntryEntity>
)

@Dao
interface ReportHistoryDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertReport(report: ReportEntity): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertEntries(entries: List<ReportEntryEntity>)

    @Transaction
    @Query("SELECT * FROM diagnostic_reports ORDER BY generatedAtEpochMs DESC")
    fun observeReports(): Flow<List<ReportWithEntries>>

    @Query("DELETE FROM diagnostic_reports WHERE id = :reportId")
    suspend fun deleteReport(reportId: Long)

    @Query("DELETE FROM diagnostic_reports")
    suspend fun deleteAll()
}

@Database(
    entities = [ReportEntity::class, ReportEntryEntity::class],
    version = 1,
    exportSchema = false
)
abstract class ReportHistoryDatabase : RoomDatabase() {
    abstract fun reportHistoryDao(): ReportHistoryDao

    companion object {
        @Volatile private var INSTANCE: ReportHistoryDatabase? = null

        fun getInstance(context: Context): ReportHistoryDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ReportHistoryDatabase::class.java,
                    "phonexray_report_history.db"
                ).build().also { INSTANCE = it }
            }
    }
}
