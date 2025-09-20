package student.projects.memestreamapp.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "memes")
data class Meme(
    @PrimaryKey(autoGenerate = true)
    val localId: Long = 0L,
    val remoteId: String? = null,
    val caption: String,
    val imagePath: String,
    val location: String?,
    val timestamp: Long,
    val userId: String,
    val synced: Boolean = false
)
