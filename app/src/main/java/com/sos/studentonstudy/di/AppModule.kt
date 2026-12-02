package com.sos.studentonstudy.di

import android.content.Context
import com.sos.studentonstudy.data.AppSettings
import com.sos.studentonstudy.data.AppSettingsImpl
import com.sos.studentonstudy.data.RequestImageFiles
import com.sos.studentonstudy.data.SessionManager
import com.sos.studentonstudy.data.local.ChatDao
import com.sos.studentonstudy.data.local.HelperDao
import com.sos.studentonstudy.data.local.ReplyDao
import com.sos.studentonstudy.data.local.RequestDao
import com.sos.studentonstudy.data.local.SosDatabase
import com.sos.studentonstudy.data.local.TransactionDao
import com.sos.studentonstudy.data.local.UserDao
import com.sos.studentonstudy.data.remote.SupabaseProvider
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.jan.supabase.SupabaseClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import javax.inject.Qualifier
import javax.inject.Singleton

/** Scope for app-wide background work (syncing, Realtime) that outlives any screen. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ApplicationScope

/**
 * Holds the Supabase client, or null when local.properties has no Supabase keys
 * and the app runs offline on Room only.
 */
class RemoteClient(val client: SupabaseClient?)

/** App-wide singletons: database and its DAOs, session, settings, Supabase client. */
@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides @Singleton
    fun provideDatabase(@ApplicationContext context: Context): SosDatabase = SosDatabase.create(context)

    @Provides fun provideUserDao(db: SosDatabase): UserDao = db.userDao()
    @Provides fun provideRequestDao(db: SosDatabase): RequestDao = db.requestDao()
    @Provides fun provideHelperDao(db: SosDatabase): HelperDao = db.helperDao()
    @Provides fun provideReplyDao(db: SosDatabase): ReplyDao = db.replyDao()
    @Provides fun provideChatDao(db: SosDatabase): ChatDao = db.chatDao()
    @Provides fun provideTransactionDao(db: SosDatabase): TransactionDao = db.transactionDao()

    @Provides @Singleton
    fun provideSession(@ApplicationContext context: Context): SessionManager = SessionManager(context)

    @Provides @Singleton
    fun provideSettings(@ApplicationContext context: Context): AppSettings = AppSettingsImpl(context)

    @Provides @Singleton
    fun provideRemoteClient(): RemoteClient = RemoteClient(SupabaseProvider.createOrNull())

    @Provides @Singleton
    fun provideRequestImageFiles(@ApplicationContext context: Context, requestDao: RequestDao): RequestImageFiles =
        RequestImageFiles(context, requestDao)

    @Provides @Singleton @ApplicationScope
    fun provideApplicationScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
}
