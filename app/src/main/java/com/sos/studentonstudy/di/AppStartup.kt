package com.sos.studentonstudy.di

import com.sos.studentonstudy.data.SessionManager
import com.sos.studentonstudy.data.local.SosDatabase
import com.sos.studentonstudy.data.repository.AuthRepository
import com.sos.studentonstudy.data.repository.ChatRepository
import com.sos.studentonstudy.data.repository.HelperRepository
import com.sos.studentonstudy.data.repository.RequestRepository
import com.sos.studentonstudy.data.seedDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/** Background work started once when the app process starts (seeding, sync, Realtime). */
@Singleton
class AppStartup @Inject constructor(
    private val database: SosDatabase,
    private val session: SessionManager,
    private val remote: RemoteClient,
    private val authRepository: AuthRepository,
    private val helperRepository: HelperRepository,
    private val requestRepository: RequestRepository,
    private val chatRepository: ChatRepository,
    @ApplicationScope private val appScope: CoroutineScope
) {
    fun start() {
        val online = remote.client != null
        appScope.launch {
            seedDatabase(database, online = online)
            requestRepository.sweepImages()
            authRepository.syncSession()
        }
        if (online) {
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
