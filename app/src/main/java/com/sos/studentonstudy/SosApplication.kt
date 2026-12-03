package com.sos.studentonstudy

import android.app.Application
import com.sos.studentonstudy.data.SessionManager
import com.sos.studentonstudy.data.local.SosDatabase
import com.sos.studentonstudy.data.repository.AuthRepository
import com.sos.studentonstudy.data.repository.RequestRepository
import com.sos.studentonstudy.data.seedDatabase
import dagger.hilt.android.HiltAndroidApp
import io.github.jan.supabase.SupabaseClient
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

/** Hilt creates every dependency from [com.sos.studentonstudy.di.AppModule]; this class only runs the start-up work. */
@HiltAndroidApp
class SosApplication : Application() {
    @Inject lateinit var appScope: CoroutineScope
    @Inject lateinit var database: SosDatabase
    @Inject lateinit var session: SessionManager
    @Inject lateinit var authRepository: AuthRepository
    @Inject lateinit var requestRepository: RequestRepository
    /** Null when local.properties has no Supabase keys: the app then runs offline only. */
    @JvmField @Inject var supabase: SupabaseClient? = null

    override fun onCreate() {
        super.onCreate() // Hilt fills the @Inject fields here.
        appScope.launch {
            seedDatabase(database, online = supabase != null)
            requestRepository.sweepImages()
            authRepository.syncSession()
        }
        if (supabase != null) {
            // Pull the user's data from Supabase whenever someone logs in (and once at start when already logged in).
            appScope.launch {
                session.userId.filterNotNull().distinctUntilChanged().collect { requestRepository.refresh() }
            }
        }
    }
}
