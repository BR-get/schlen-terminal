package top.schlen.terminal.coremodel

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase

@Entity(tableName = "runtime_state")
data class RuntimeStateRow(
    @PrimaryKey val key: String,
    val value: String,
)

@Dao
interface RuntimeStateDao {
    @Query("SELECT value FROM runtime_state WHERE key = :key")
    suspend fun get(key: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(row: RuntimeStateRow)
}

@Database(entities = [RuntimeStateRow::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun runtimeStateDao(): RuntimeStateDao
}
