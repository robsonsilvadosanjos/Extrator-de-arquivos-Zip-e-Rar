package com.example.data.db

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "archive_history")
data class ArchiveHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fileName: String,
    val formatId: String,
    val operationType: String,
    val uriString: String,
    val sizeBytes: Long,
    val itemCount: Int,
    val timestampMillis: Long
)

@Dao
interface ArchiveHistoryDao {
    @Query("SELECT * FROM archive_history ORDER BY timestampMillis DESC LIMIT 30")
    fun observeRecent(): Flow<List<ArchiveHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: ArchiveHistoryEntity)

    @Query("DELETE FROM archive_history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM archive_history")
    suspend fun clearAll()
}

@Database(entities = [ArchiveHistoryEntity::class], version = 1, exportSchema = false)
abstract class HistoryDatabase : RoomDatabase() {
    abstract fun archiveHistoryDao(): ArchiveHistoryDao

    companion object {
        @Volatile
        private var INSTANCE: HistoryDatabase? = null

        fun getInstance(context: Context): HistoryDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    HistoryDatabase::class.java,
                    "zip_rar_extractor_history.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
