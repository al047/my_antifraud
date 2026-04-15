package com.example.my_antifraud

import android.app.Application

class MyAntiFraudApp : Application() {
    override fun onCreate() {
        super.onCreate()
        CallSettings.init(this)
        AlertRepository.init(this)
        FraudAlertNotifier.ensureChannel(this)
    }
}
