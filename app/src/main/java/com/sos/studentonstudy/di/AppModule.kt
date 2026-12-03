package com.sos.studentonstudy.di

import android.content.Context
import com.sos.studentonstudy.data.AppSettings
import com.sos.studentonstudy.data.AppSettingsImpl
import com.sos.studentonstudy.data.RequestImageFiles
import com.sos.studentonstudy.data.SessionManager
import com.sos.studentonstudy.data.local.SosDatabase
import com.sos.studentonstudy.data.remote.SupabaseProvider
import com.sos.studentonstudy.data.repository.AnswerRepository
import com.sos.studentonstudy.data.repository.AnswerRepositoryImpl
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
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.jan.supabase.SupabaseClient
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * Tells Hilt how to build the app's dependencies. Everything is @Singleton: one instance
 * for the whole app, shared by every ViewModel (the same objects the old AppContainer made).
 */
@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    /** Background scope for work that outlives a screen (seeding, session sync). */
    @Provides @Singleton
    fun provideAppScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Provides @Singleton
    fun provideDatabase(@ApplicationContext context: Context): SosDatabase = SosDatabase.create(context)

    @Provides @Singleton
    fun provideSession(@ApplicationContext context: Context): SessionManager = SessionManager(context)

    /** Null when local.properties has no Supabase keys: the app then runs offline only. */
    @Provides @Singleton
    fun provideSupabase(): SupabaseClient? = SupabaseProvider.createOrNull()

    @Provides @Singleton
    fun provideSettings(@ApplicationContext context: Context): AppSettings = AppSettingsImpl(context)

    @Provides @Singleton
    fun provideAuthRepository(
        database: SosDatabase,
        session: SessionManager,
        supabase: SupabaseClient?,
        appScope: CoroutineScope
    ): AuthRepository = AuthRepositoryImpl(database.userDao(), session, supabase, appScope)

    @Provides @Singleton
    fun provideRequestRepository(
        @ApplicationContext context: Context,
        database: SosDatabase,
        session: SessionManager,
        supabase: SupabaseClient?
    ): RequestRepository = RequestRepositoryImpl(
        database.requestDao(), database.userDao(), session, RequestImageFiles(context, database.requestDao()), supabase
    )

    @Provides @Singleton
    fun provideHelperRepository(database: SosDatabase): HelperRepository = HelperRepositoryImpl(database.helperDao())

    @Provides @Singleton
    fun provideReplyRepository(database: SosDatabase, session: SessionManager): ReplyRepository =
        ReplyRepository(database.replyDao(), session)

    @Provides @Singleton
    fun provideAnswerRepository(
        database: SosDatabase,
        session: SessionManager,
        supabase: SupabaseClient?
    ): AnswerRepository = AnswerRepositoryImpl(
        database.answerDao(), database.transactionDao(), database.requestDao(), database.userDao(), session, supabase
    )

    @Provides @Singleton
    fun provideChatRepository(database: SosDatabase, session: SessionManager): ChatRepository =
        ChatRepositoryImpl(database.chatDao(), database.requestDao(), session)
}
