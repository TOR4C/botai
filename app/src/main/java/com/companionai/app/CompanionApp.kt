package com.companionai.app

import android.app.Application
import app.rive.runtime.kotlin.core.Rive
import com.companionai.app.di.appModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class CompanionApp : Application() {
    override fun onCreate() {
        super.onCreate()
        runCatching { Rive.init(this) }
        startKoin {
            androidContext(this@CompanionApp)
            modules(appModule)
        }
    }
}
