package com.sinjartv.rstv

import android.app.Application

class SinjarRemoteIconApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        RemoteAppIconSync.initialize(this)
    }
}
