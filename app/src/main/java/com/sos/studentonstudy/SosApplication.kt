package com.sos.studentonstudy

import android.app.Application
import com.sos.studentonstudy.di.AppStartup
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

/** Hilt builds every dependency (see the `di` package); this only kicks off startup work. */
@HiltAndroidApp
class SosApplication : Application() {
    @Inject lateinit var startup: AppStartup

    override fun onCreate() {
        super.onCreate()
        startup.start()
    }
}
