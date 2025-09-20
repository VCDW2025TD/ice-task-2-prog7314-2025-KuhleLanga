package student.projects.memestreamapp.data

import android.content.Context
import android.os.Build
import androidx.annotation.RequiresApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import student.projects.memestreamapp.data.local.Meme
import student.projects.memestreamapp.data.local.MemeDao
import student.projects.memestreamapp.data.remote.MemeApi
import student.projects.memestreamapp.data.remote.MemeDto
import student.projects.memestreamapp.util.NetworkUtils
import java.lang.Exception

class MemeRepository(
    private val context: Context,
    private val memeDao: MemeDao,
    private val api: MemeApi
) {

    fun getCachedMemes() = memeDao.getAllMemesFlow()

    suspend fun addMemeOffline(meme: Meme) {
        // save locally as unsynced
        memeDao.insert(meme.copy(synced = false))
    }

    @RequiresApi(Build.VERSION_CODES.M)
    suspend fun createMeme(m: Meme) {
        // Try online if available
        if (NetworkUtils.isOnline(context)) {
            try {
                val dto = MemeDto(
                    id = m.remoteId,
                    caption = m.caption,
                    imageUrl = m.imagePath,
                    location = m.location,
                    timestamp = m.timestamp,
                    userId = m.userId
                )
                val resp = api.postMeme(dto)
                if (resp.isSuccessful) {
                    val body = resp.body()
                    // save locally as synced, set remoteId from server
                    val saved = m.copy(
                        remoteId = body?.id,
                        synced = true,
                        imagePath = body?.imageUrl ?: m.imagePath
                    )
                    memeDao.insert(saved)
                } else {
                    // fallback: save locally as unsynced
                    memeDao.insert(m.copy(synced = false))
                }
            } catch (e: Exception) {
                // network failure -> save locally
                memeDao.insert(m.copy(synced = false))
            }
        } else {
            // offline => only local
            memeDao.insert(m.copy(synced = false))
        }
    }

    // Pull from server and replace local DB (or merge intelligently)
    @RequiresApi(Build.VERSION_CODES.M)
    suspend fun fetchAndCacheLatest() = withContext(Dispatchers.IO) {
        if (!NetworkUtils.isOnline(context)) return@withContext
        try {
            val resp = api.getMemes()
            if (resp.isSuccessful) {
                val list = resp.body() ?: emptyList()
                // For simplicity, replace local DB with server list
                // You may merge in production to preserve local unsynced memes
                memeDao.clearAll()
                list.forEach { dto ->
                    val entity = Meme(
                        remoteId = dto.id,
                        caption = dto.caption,
                        imagePath = dto.imageUrl,
                        location = dto.location,
                        timestamp = dto.timestamp,
                        userId = dto.userId,
                        synced = true
                    )
                    memeDao.insert(entity)
                }
            }
        } catch (e: Exception) {
            // ignore / log
        }
    }

    // Push unsynced local memes to server
    @RequiresApi(Build.VERSION_CODES.M)
    suspend fun pushPendingToServer() = withContext(Dispatchers.IO) {
        if (!NetworkUtils.isOnline(context)) return@withContext
        val pending = memeDao.getUnsyncedMemes()
        pending.forEach { localMeme ->
            try {
                val dto = MemeDto(
                    id = localMeme.remoteId,
                    caption = localMeme.caption,
                    imageUrl = localMeme.imagePath,
                    location = localMeme.location,
                    timestamp = localMeme.timestamp,
                    userId = localMeme.userId
                )
                val resp = api.postMeme(dto)
                if (resp.isSuccessful) {
                    val body = resp.body()
                    // mark as synced and update remoteId if provided
                    val updated = localMeme.copy(
                        remoteId = body?.id ?: localMeme.remoteId,
                        synced = true,
                        imagePath = body?.imageUrl ?: localMeme.imagePath
                    )
                    memeDao.update(updated)
                }
            } catch (e: Exception) {
                // keep unsynced, will retry later
            }
        }
    }

    // Convenience sync method that first pushes pending, then fetches latest
    @RequiresApi(Build.VERSION_CODES.M)
    suspend fun sync() {
        try {
            pushPendingToServer()
            fetchAndCacheLatest()
        } catch (e: Exception) {
            // log or handle
        }
    }
}
