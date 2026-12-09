package com.danidu.ytmusictesting

import android.app.Application
import android.content.Context
import android.util.Log
import java.io.File

class YtApp : Application() {
    override fun onCreate() {
        super.onCreate()
        CrashLog.install(this)
    }
}

/** Saves the stack trace of a crash so the next launch can show it. */
object CrashLog {

    private fun file(context: Context) = File(context.applicationContext.filesDir, "last_crash.txt")

    fun install(context: Context) {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            try {
                file(context).writeText("Thread: ${thread.name}\n" + Log.getStackTraceString(error))
            } catch (_: Throwable) {
                // nothing more we can do
            }
            previous?.uncaughtException(thread, error)
        }
    }

    fun read(context: Context): String? =
        file(context).takeIf { it.exists() }?.readText()?.take(8000)

    fun clear(context: Context) {
        file(context).delete()
    }
}
