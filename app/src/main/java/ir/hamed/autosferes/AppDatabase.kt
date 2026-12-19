package ir.hamed.autosferes

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "activity_logs")
data class ActivityLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val eventType: String,
    val title: String,
    val details: String,
    val ruleName: String? = null,
    val senderLabel: String? = null,
    val destinationLabels: String = "",
    val status: String,
    val errorMessage: String? = null
)

@Entity(tableName = "forward_rules")
data class ForwardRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val keyword: String,
    val enabled: Boolean = true,
    val requiresReview: Boolean = true
)

@Entity(tableName = "approved_destinations")
data class ApprovedDestinationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,
    val phoneNumber: String,
    val confirmedByOwner: Boolean = false
)

@Dao
interface ActivityLogDao {
    @Insert
    suspend fun insert(entry: ActivityLogEntity)

    @Query("SELECT * FROM activity_logs ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<ActivityLogEntity>>

    @Query("DELETE FROM activity_logs WHERE createdAt < :before")
    suspend fun deleteOlderThan(before: Long)

    @Query("DELETE FROM activity_logs")
    suspend fun clearAll()
}

@Dao
interface ForwardRuleDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(rule: ForwardRuleEntity): Long

    @Query("SELECT * FROM forward_rules ORDER BY id DESC")
    fun observeAll(): Flow<List<ForwardRuleEntity>>

    @Query("SELECT * FROM forward_rules WHERE enabled = 1")
    suspend fun getEnabledRules(): List<ForwardRuleEntity>

    @Query("SELECT * FROM forward_rules WHERE enabled = 1")
    suspend fun getEnabledRules(): List<ForwardRuleEntity>

    @Query("DELETE FROM forward_rules WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface ApprovedDestinationDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(destination: ApprovedDestinationEntity): Long

    @Query("SELECT * FROM approved_destinations ORDER BY id DESC")
    fun observeAll(): Flow<List<ApprovedDestinationEntity>>

    @Query("DELETE FROM approved_destinations WHERE id = :id")
    suspend fun delete(id: Long)
}

@Database(
    entities = [ActivityLogEntity::class, ForwardRuleEntity::class, ApprovedDestinationEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AutoSferesDatabase : RoomDatabase() {
    abstract fun activityLogDao(): ActivityLogDao
    abstract fun forwardRuleDao(): ForwardRuleDao
    abstract fun approvedDestinationDao(): ApprovedDestinationDao

    companion object {
        @Volatile private var INSTANCE: AutoSferesDatabase? = null

        fun get(context: Context): AutoSferesDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AutoSferesDatabase::class.java,
                    "autosferes.db"
                ).build().also { INSTANCE = it }
            }
    }
}
