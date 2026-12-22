package com.periodrecord.app

import android.app.Application
import com.periodrecord.app.notify.Notifications

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        Notifications.createChannel(this)
    }
}
