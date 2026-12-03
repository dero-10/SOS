package com.sos.studentonstudy.di

import com.sos.studentonstudy.data.RequestImageFiles
import com.sos.studentonstudy.data.SessionManager
import com.sos.studentonstudy.data.local.ChatDao
import com.sos.studentonstudy.data.local.HelperDao
import com.sos.studentonstudy.data.local.ReplyDao
import com.sos.studentonstudy.data.local.RequestDao
import com.sos.studentonstudy.data.local.TransactionDao
import com.sos.studentonstudy.data.local.UserDao
import com.sos.studentonstudy.data.repository.AuthRepository
import com.sos.studentonstudy.data.repository.AuthRepositoryImpl
import com.sos.studentonstudy.data.repository.ChatRepository
import com.sos.studentonstudy.data.repository.ChatRepositoryImpl
import com.sos.studentonstudy.data.repository.HelperRepository
import com.sos.studentonstudy.data.repository.HelperRepositoryImpl
import com.sos.studentonstudy.data.repository.ReplyRepository
import com.sos.studentonstudy.data.repository.RequestRepository
import com.sos.studentonstudy.data.repository.RequestRepositoryImpl
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import javax.inject.Singleton

/**
 * Binds each repository interface to its implementation. All are singletons so every
 * screen shares one cache and one Supabase session; ViewModels only see the interfaces.
 */
@Module
@InstallIn(SingletonComponent::class)
object RepositoryModule {
    @Provides @Singleton
    fun provideAuthRepository(
        userDao: UserDao,
        transactionDao: TransactionDao,
        session: SessionManager,
        remote: RemoteClient,
        @ApplicationScope appScope: CoroutineScope
    ): AuthRepository = AuthRepositoryImpl(userDao, transactionDao, session, remote.client, appScope)

    @Provides @Singleton
    fun provideHelperRepository(helperDao: HelperDao, remote: RemoteClient): HelperRepository =
        HelperRepositoryImpl(helperDao, remote.client)

    @Provides @Singleton
    fun provideReplyRepository(
        replyDao: ReplyDao,
        requestDao: RequestDao,
        helperDao: HelperDao,
        userDao: UserDao,
        session: SessionManager,
        remote: RemoteClient
    ): ReplyRepository = ReplyRepository(replyDao, requestDao, helperDao, userDao, session, remote.client)

    @Provides @Singleton
    fun provideRequestRepository(
        requestDao: RequestDao,
        userDao: UserDao,
        helperDao: HelperDao,
        transactionDao: TransactionDao,
        session: SessionManager,
        imageFiles: RequestImageFiles,
        remote: RemoteClient,
        replyRepository: ReplyRepository,
        authRepository: AuthRepository
    ): RequestRepository = RequestRepositoryImpl(
        requestDao, userDao, helperDao, transactionDao, session, imageFiles, remote.client,
        // Replies follow a request refresh.
        onRefreshed = { replyRepository.refresh() }
    ).apply {
        // A money move (Verify & pay) pulls the new balance and wallet history.
        onBalanceChanged = { authRepository.refreshWallet() }
    }

    @Provides @Singleton
    fun provideChatRepository(
        chatDao: ChatDao,
        requestDao: RequestDao,
        helperDao: HelperDao,
        session: SessionManager,
        remote: RemoteClient
    ): ChatRepository = ChatRepositoryImpl(chatDao, requestDao, helperDao, session, remote.client)
}
