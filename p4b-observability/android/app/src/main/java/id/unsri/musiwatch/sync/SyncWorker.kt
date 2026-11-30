// Sumber: Modul Praktikum P3, Langkah 4.
// TAMBAHAN: dependensi (api, syncPrefs) dibuat konkret agar bisa dikompilasi.
package id.unsri.musiwatch.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import id.unsri.musiwatch.auth.AuthInterceptor
import id.unsri.musiwatch.auth.AuthSession
import id.unsri.musiwatch.data.AppDb
import id.unsri.musiwatch.net.BASE_URL
import id.unsri.musiwatch.net.buildClient
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class SyncWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        syncLock.withLock {
            val session = AuthSession.load(applicationContext) ?: return@withLock Result.failure()
            val auth = AuthInterceptor(
                tokenProvider = { session.accessToken },
                onUnauthorized = { AuthSession.reject(applicationContext, it) },
            )
            val api = SyncApi(buildClient(withRetry = false, auth = auth), BASE_URL)
            val prefs = applicationContext.getSharedPreferences("sync-p4", Context.MODE_PRIVATE)
            val cursorKey = "cursor:${session.userId}"
            try {
                val dao = AppDb.get(applicationContext, session.userId).measurementDao()
                while (true) {
                    val pending = dao.pending()
                    if (pending.isEmpty()) break
                    val response = api.push(PushBatch(pending.map { it.toChange() }))
                    dao.applyPushResults(response.results)
                }
                var cursor = prefs.getLong(cursorKey, 0L)
                do {
                    val page = api.pull(cursor)
                    dao.upsertFromServer(page.changes)
                    cursor = page.nextCursor
                    prefs.edit().putLong(cursorKey, cursor).apply()
                } while (page.hasMore)
                Result.success()
            } catch (_: UnauthorizedSync) {
                Result.failure()
            } catch (_: IOException) {
                Result.retry()
            }
        }
    }

    companion object {
        // Pekerjaan berkala dan pekerjaan segera memakai cursor yang sama.
        private val syncLock = Mutex()
    }
}
