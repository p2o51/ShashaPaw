package com.gpo.shashapaw

import android.app.Application
import com.gpo.shashapaw.core.debug.CrashLog
import com.gpo.shashapaw.core.settings.AppSettings

class ShashaPawApp : Application() {
    override fun onCreate() {
        super.onCreate()
        CrashLog.install(this)
        AppSettings.init(this)
    }
}
