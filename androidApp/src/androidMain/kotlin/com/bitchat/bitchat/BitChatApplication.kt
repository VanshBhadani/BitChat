package com.bitchat.bitchat

import android.app.Application
import android.content.Context

class BitChatApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        instance = this
    }

    companion object {
        lateinit var instance: BitChatApplication
            private set

        val context: Context
            get() = instance.applicationContext
    }
}
