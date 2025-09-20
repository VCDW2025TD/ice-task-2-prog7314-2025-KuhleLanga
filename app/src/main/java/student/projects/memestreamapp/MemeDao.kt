package student.projects.memestreamapp.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface MemeDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(meme: Meme): Long

    @Update
    suspend fun update(meme: Meme)

    @Delete
    suspend fun delete(meme: Meme)

    @Query("SELECT * FROM memes ORDER BY timestamp DESC")
    fun getAllMemesFlow(): Flow<List<Meme>>

    @Query("SELECT * FROM memes WHERE localId = :localId LIMIT 1")
    suspend fun getByLocalId(localId: Long): Meme?

    @Query("SELECT * FROM memes WHERE synced = 0 ORDER BY timestamp ASC")
    suspend fun getUnsyncedMemes(): List<Meme>

    @Query("DELETE FROM memes")
    suspend fun clearAll()
}
