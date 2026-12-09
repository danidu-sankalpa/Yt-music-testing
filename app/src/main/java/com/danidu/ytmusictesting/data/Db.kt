package com.danidu.ytmusictesting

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

/** One row per play. Used for Recently played, History and (later) Wrapped stats. */
@Entity(tableName = "history")
data class HistoryEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val songId: String,
    val title: String,
    val artist: String,
    val thumbnailUrl: String?,
    val durationSec: Long,
    val playedAt: Long,
)

@Entity(tableName = "liked")
data class LikedEntry(
    @PrimaryKey val songId: String,
    val title: String,
    val artist: String,
    val thumbnailUrl: String?,
    val durationSec: Long,
    val likedAt: Long,
)

@Dao
interface MusicDao {
    @Insert
    suspend fun insertHistory(entry: HistoryEntry)

    // one row per song, newest play first
    @Query(
        "SELECT id, songId, title, artist, thumbnailUrl, durationSec, MAX(playedAt) AS playedAt " +
            "FROM history GROUP BY songId ORDER BY playedAt DESC LIMIT :limit"
    )
    fun recent(limit: Int): Flow<List<HistoryEntry>>

    @Query("SELECT * FROM history ORDER BY playedAt DESC LIMIT :limit")
    fun fullHistory(limit: Int): Flow<List<HistoryEntry>>

    @Query("DELETE FROM history")
    suspend fun clearHistory()

    @Query("SELECT * FROM liked ORDER BY likedAt DESC")
    fun liked(): Flow<List<LikedEntry>>

    @Query("SELECT songId FROM liked")
    fun likedIds(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun like(entry: LikedEntry)

    @Query("DELETE FROM liked WHERE songId = :songId")
    suspend fun unlike(songId: String)
}

@Database(entities = [HistoryEntry::class, LikedEntry::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dao(): MusicDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "ytmusic.db",
                ).build().also { instance = it }
            }
    }
}

fun HistoryEntry.toSong() = Song(songId, title, artist, thumbnailUrl, durationSec)

fun LikedEntry.toSong() = Song(songId, title, artist, thumbnailUrl, durationSec)
