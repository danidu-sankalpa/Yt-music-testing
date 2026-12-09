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

@Entity(tableName = "searches")
data class SearchEntry(
    @PrimaryKey val query: String,
    val searchedAt: Long,
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long,
)

@Entity(tableName = "playlist_songs", primaryKeys = ["playlistId", "songId"])
data class PlaylistSongEntry(
    val playlistId: Long,
    val songId: String,
    val title: String,
    val artist: String,
    val thumbnailUrl: String?,
    val durationSec: Long,
    val addedAt: Long,
)

@Dao
interface MusicDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSearch(entry: SearchEntry)

    @Query("SELECT * FROM searches ORDER BY searchedAt DESC LIMIT 15")
    fun searches(): Flow<List<SearchEntry>>

    @Query("DELETE FROM searches WHERE `query` = :query")
    suspend fun deleteSearch(query: String)

    @Query("DELETE FROM searches")
    suspend fun clearSearches()

    @Insert
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Query("SELECT * FROM playlists ORDER BY createdAt DESC")
    fun playlists(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlist_songs ORDER BY addedAt ASC")
    fun playlistSongs(): Flow<List<PlaylistSongEntry>>

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun deletePlaylist(id: Long)

    @Query("DELETE FROM playlist_songs WHERE playlistId = :id")
    suspend fun deletePlaylistSongs(id: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addToPlaylist(entry: PlaylistSongEntry)

    @Query("DELETE FROM playlist_songs WHERE playlistId = :playlistId AND songId = :songId")
    suspend fun removeFromPlaylist(playlistId: Long, songId: String)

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

@Database(entities = [HistoryEntry::class, LikedEntry::class, SearchEntry::class, PlaylistEntity::class, PlaylistSongEntry::class], version = 2, exportSchema = false)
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
                ).fallbackToDestructiveMigration().build().also { instance = it }
            }
    }
}

fun HistoryEntry.toSong() = Song(songId, title, artist, thumbnailUrl, durationSec)

fun LikedEntry.toSong() = Song(songId, title, artist, thumbnailUrl, durationSec)

fun PlaylistSongEntry.toSong() = Song(songId, title, artist, thumbnailUrl, durationSec)
