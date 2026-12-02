package com.sos.studentonstudy

import android.app.Application
import android.content.Context
import com.sos.studentonstudy.data.AppSettings
import com.sos.studentonstudy.data.AppSettingsImpl
import com.sos.studentonstudy.data.RequestImageFiles
import com.sos.studentonstudy.data.SessionManager
import com.sos.studentonstudy.data.seedDatabase
import com.sos.studentonstudy.data.local.SosDatabase
import com.sos.studentonstudy.data.remote.SupabaseProvider
import com.sos.studentonstudy.data.repository.AuthRepositoryImpl
import com.sos.studentonstudy.data.repository.ChatRepositoryImpl
import com.sos.studentonstudy.data.repository.HelperRepositoryImpl
import com.sos.studentonstudy.data.repository.ReplyRepository
import com.sos.studentonstudy.data.repository.RequestRepositoryImpl
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

class SosApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

/** Manual dependency container shared by every ViewModel. */
class AppContainer(context: Context) {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val database = SosDatabase.create(context)
    private val session = SessionManager(context)
    /** Null when local.properties has no Supabase keys: the app then runs offline only. */
    private val supabase = SupabaseProvider.createOrNull()
    val settings: AppSettings = AppSettingsImpl(context)
    val authRepository = AuthRepositoryImpl(database.userDao(), database.transactionDao(), session, supabase, appScope)
    val helperRepository = HelperRepositoryImpl(database.helperDao(), supabase)
    val replyRepository = ReplyRepository(
        database.replyDao(), database.requestDao(), database.helperDao(), database.userDao(), session, supabase
    )
    val requestRepository = RequestRepositoryImpl(
        database.requestDao(), database.userDao(), database.helperDao(), database.transactionDao(), session,
        RequestImageFiles(context, database.requestDao()), supabase,
        onRefreshed = { replyRepository.refresh() }
    ).apply { onBalanceChanged = { authRepository.refreshWallet() } }
    val chatRepository = ChatRepositoryImpl(database.chatDao(), database.requestDao(), database.helperDao(), session, supabase)

    init {
        appScope.launch {
            seedDatabase(database, online = supabase != null)
            requestRepository.sweepImages()
            authRepository.syncSession()
        }
        if (supabase != null) {
            // Pull the user's data from Supabase whenever someone logs in (and once at start when already logged in).
            // Helpers first: private requests and chats refer to them. Replies follow the request refresh.
            appScope.launch {
                session.userId.filterNotNull().distinctUntilChanged().collect {
                    helperRepository.refresh()
                    requestRepository.refresh()
                    chatRepository.refresh()
                }
            }
            // New chat messages arrive over Supabase Realtime while someone is logged in.
            appScope.launch {
                session.userId.collectLatest { id -> if (id != null) chatRepository.listen() }
            }
        }
    }
}
