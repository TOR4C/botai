package com.companionai.app

import android.app.Application
import com.companionai.app.di.appModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class CompanionApp : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@CompanionApp)
            modules(appModule)
        }
    }
}
