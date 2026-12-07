package com.blankpages.trackify

import android.app.Application
import android.util.Log
import com.blankpages.trackify.data.performance.PerformanceRuntime
import com.blankpages.trackify.performance.TpgFrameLogger
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class TrackifyApp : Application() {
    private val frameLogger by lazy { TpgFrameLogger(PerformanceRuntime.governor) }

    override fun onCreate() {
        super.onCreate()

        // (Startup) > Bind profile first; DB/UI use it.
        PerformanceRuntime.bind(this)

        // (TPG) > Observe frame grade changes only.
        frameLogger.attach()

        // (Crash) > Keep default handler behavior.
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            Log.e("TrackifyCrash", "FATAL EXCEPTION in thread ${thread.name}", throwable)
            previousHandler?.uncaughtException(thread, throwable)
        }
    }
}
