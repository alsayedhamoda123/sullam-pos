package com.sullam.sullumpos

import android.app.Application
import com.sullam.sullumpos.data.SullamDatabase
import com.sullam.sullumpos.data.SullamRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class SullamApp : Application() {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val database: SullamDatabase by lazy { SullamDatabase.getInstance(this) }
    val repository: SullamRepository by lazy { SullamRepository(database) }

    override fun onCreate() {
        super.onCreate()
        appScope.launch {
            repository.ensureInitialized()
        }
    }
}
