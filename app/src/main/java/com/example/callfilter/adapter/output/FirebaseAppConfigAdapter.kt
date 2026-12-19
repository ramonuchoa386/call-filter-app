package com.example.callfilter.adapter.output

import com.example.callfilter.domain.port.output.AppConfig
import com.example.callfilter.domain.port.output.AppConfigPort
import javax.inject.Inject

class FirebaseAppConfigAdapter @Inject constructor(
    private val remoteConfig: FirebaseRemoteConfigAdapter
) : AppConfigPort {
    override fun current(): AppConfig = AppConfig(
        durationHours = 24,
        trialDays = 7,
        adsEnabled = remoteConfig.isAdMobEnabled()
    )
}
