package com.example.callfilter

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.example.callfilter.adapter.output.AndroidNotificationAdapter
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class CallFilterApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(
                NotificationChannel(
                    AndroidNotificationAdapter.CANAL_EXPIRACAO,
                    "Avisos de expiração",
                    NotificationManager.IMPORTANCE_DEFAULT
                )
            )
            manager.createNotificationChannel(
                NotificationChannel(
                    AndroidNotificationAdapter.CANAL_BLOQUEIO,
                    "Chamadas bloqueadas",
                    NotificationManager.IMPORTANCE_LOW
                )
            )
        }
    }
}