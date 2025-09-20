package student.projects.memestreamapp.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import student.projects.memestreamapp.data.MemeRepository
import student.projects.memestreamapp.data.local.AppDatabase
import student.projects.memestreamapp.data.remote.MemeApi
import student.projects.memestreamapp.data.remote.RetrofitClient // you supply retrofit client

class SyncWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        // Build repository here (or use DI)
        val db = AppDatabase.getDatabase(applicationContext)
        val api = RetrofitClient.instance.create(MemeApi::class.java) // adapt as needed
        val repo = MemeRepository(applicationContext, db.memeDao(), api)

        return try {
            repo.sync()
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }

    companion object {
        const val TAG = "MemeSyncWorker"
    }
}
