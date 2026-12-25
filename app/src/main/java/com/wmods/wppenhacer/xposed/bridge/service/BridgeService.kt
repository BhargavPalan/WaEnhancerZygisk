package com.wmods.wppenhacer.xposed.bridge.service

import android.app.Service
import android.content.Intent
import android.os.IBinder
import com.wmods.wppenhacer.provider.ProviderCallerGuard

class BridgeService : Service() {
    override fun onCreate() {
        super.onCreate()
        HookBinder.attach(applicationContext)
    }

    override fun onBind(intent: Intent?): IBinder? {
        return if (ProviderCallerGuard.isAllowed(this)) HookBinder else null
    }
}
