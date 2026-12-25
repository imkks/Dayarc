package com.dayarc.journal.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "entries")
data class Entry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val epochDay: Long,
    val createdAt: Long,
    val type: String, // checkin | journal | thought | breathing
    val slot: String? = null, // MORNING | AFTERNOON | EVENING
    val title: String,
    val body: String,
    val mood: Int? = null // 0..4 Heavy..Bright
)

@Entity(tableName = "favourites")
data class Favourite(@PrimaryKey val quoteId: String, val addedAt: Long)

@Dao
interface EntryDao {
    @Query("SELECT * FROM entries ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<Entry>>

    @Insert suspend fun insert(entry: Entry): Long
    @Update suspend fun update(entry: Entry)
    @Query("DELETE FROM entries WHERE id = :id") suspend fun delete(id: Long)
}

@Dao
interface FavouriteDao {
    @Query("SELECT quoteId FROM favourites")
    fun observeIds(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun add(f: Favourite)
    @Query("DELETE FROM favourites WHERE quoteId = :id") suspend fun remove(id: String)
}

@Database(entities = [Entry::class, Favourite::class], version = 1, exportSchema = false)
abstract class DayarcDb : RoomDatabase() {
    abstract fun entries(): EntryDao
    abstract fun favourites(): FavouriteDao

    companion object {
        @Volatile private var instance: DayarcDb? = null
        fun get(context: Context): DayarcDb = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, DayarcDb::class.java, "dayarc.db")
                .build().also { instance = it }
        }
    }
}
