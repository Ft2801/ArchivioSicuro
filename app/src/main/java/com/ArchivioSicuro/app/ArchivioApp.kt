package com.archiviosicuro.app

import android.app.Application
import com.archiviosicuro.app.data.AppDatabase
import com.archiviosicuro.app.data.PreferencesManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class ArchivioApp : Application() {

    val database by lazy { AppDatabase.getDatabase(this) }
    val preferencesManager by lazy { PreferencesManager(this) }
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    var isAuthenticated = false

    // Timestamp dell'ultimo momento in cui l'app era in foreground
    var lastForegroundTime = 0L

    // Tempo di grazia: 30 secondi
    // Entro questo tempo non chiede la password (es. quando torni dal file picker)
    companion object {
        const val LOCK_TIMEOUT_MS = 30_000L // 30 secondi
    }

    override fun onCreate() {
        super.onCreate()
        applicationScope.launch {
            val cutoff = System.currentTimeMillis() - (30L * 24 * 60 * 60 * 1000)
            database.archiveDao().deleteOldTrashItems(cutoff)
        }
    }

    fun shouldLock(): Boolean {
        if (!isAuthenticated) return true
        val elapsed = System.currentTimeMillis() - lastForegroundTime
        return elapsed > LOCK_TIMEOUT_MS
    }
}