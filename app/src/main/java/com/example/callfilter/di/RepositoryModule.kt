package com.example.callfilter.di

import android.content.Context
import android.content.SharedPreferences
import com.example.callfilter.adapter.output.AndroidContactLookupAdapter
import com.example.callfilter.adapter.output.RoomBlockedContactRepositoryImpl
import com.example.callfilter.adapter.output.RoomCallLogRepositoryImpl
import com.example.callfilter.adapter.output.RoomSettingsRepositoryImpl
import com.example.callfilter.adapter.output.SharedPreferencesPremiumRepositoryImpl
import com.example.callfilter.adapter.output.ScreeningSnapshotCache
import com.example.callfilter.adapter.output.SharedPreferencesGlobalBlockSessionRepository
import com.example.callfilter.adapter.output.SharedPreferencesFirstLaunchRepository
import com.example.callfilter.adapter.output.SystemClockAdapter
import com.example.callfilter.adapter.output.FirebaseAppConfigAdapter
import com.example.callfilter.adapter.output.FirebaseAnalyticsAdapter
import com.example.callfilter.adapter.output.PlayBillingAdapter
import com.example.callfilter.adapter.output.AndroidNotificationAdapter
import com.example.callfilter.adapter.output.SharedPreferencesNotificationPreferencesRepository
import com.example.callfilter.adapter.output.CallLogSnapshotCache
import com.example.callfilter.domain.port.input.ActivateGlobalBlockUseCase
import com.example.callfilter.domain.port.input.GlobalBlockStatusUseCase
import com.example.callfilter.domain.port.input.ReconcilePremiumUseCase
import com.example.callfilter.adapter.output.db.dao.BlockedContactDao
import com.example.callfilter.adapter.output.db.dao.CallLogDao
import com.example.callfilter.domain.port.output.BlockedContactRepository
import com.example.callfilter.domain.port.output.CallLogRepository
import com.example.callfilter.domain.port.output.CallSettingsRepository
import com.example.callfilter.domain.port.output.ContactLookupPort
import com.example.callfilter.domain.port.output.PremiumRepository
import com.example.callfilter.domain.port.output.AppConfigPort
import com.example.callfilter.domain.port.output.ClockPort
import com.example.callfilter.domain.port.output.FirstLaunchRepository
import com.example.callfilter.domain.port.output.GlobalBlockSessionRepository
import com.example.callfilter.domain.port.output.AnalyticsPort
import com.example.callfilter.domain.port.output.EntitlementPort
import com.example.callfilter.domain.port.output.NotificationPort
import com.example.callfilter.domain.port.output.NotificationPreferencesRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object RepositoryModule {
    @Provides
    @Singleton
    fun provideCallSettingsRepository(
        prefs: SharedPreferences,
        blockedContactDao: BlockedContactDao,
        snapshotCache: ScreeningSnapshotCache
    ): CallSettingsRepository = RoomSettingsRepositoryImpl(prefs, blockedContactDao, snapshotCache)

    @Provides
    @Singleton
    fun provideContactLookupPort(@ApplicationContext context: Context): ContactLookupPort = AndroidContactLookupAdapter(context)

    @Provides
    @Singleton
    fun provideCallLogRepository(callLogDao: CallLogDao): CallLogRepository = RoomCallLogRepositoryImpl(callLogDao)

    @Provides
    @Singleton
    fun provideBlockedContactRepository(dao: BlockedContactDao): BlockedContactRepository = RoomBlockedContactRepositoryImpl(dao)
    
    @Provides
    @Singleton
    fun providePremiumRepository(
        prefs: SharedPreferences
    ): PremiumRepository {
        return SharedPreferencesPremiumRepositoryImpl(prefs)
    }

    @Provides
    @Singleton
    fun provideClock(): ClockPort = SystemClockAdapter()

    @Provides
    @Singleton
    fun provideGlobalBlockSessionRepository(
        prefs: SharedPreferences
    ): GlobalBlockSessionRepository = SharedPreferencesGlobalBlockSessionRepository(prefs)

    @Provides
    @Singleton
    fun provideFirstLaunchRepository(
        prefs: SharedPreferences
    ): FirstLaunchRepository = SharedPreferencesFirstLaunchRepository(prefs)

    @Provides
    @Singleton
    fun provideAppConfigPort(
        firebaseRemoteConfigAdapter: com.example.callfilter.adapter.output.FirebaseRemoteConfigAdapter
    ): AppConfigPort = FirebaseAppConfigAdapter(firebaseRemoteConfigAdapter)

    @Provides
    @Singleton
    fun provideAnalyticsPort(adapter: FirebaseAnalyticsAdapter): AnalyticsPort = adapter

    @Provides
    @Singleton
    fun provideEntitlementPort(adapter: PlayBillingAdapter): EntitlementPort = adapter

    @Provides
    @Singleton
    fun provideNotificationPort(
        @ApplicationContext context: Context
    ): NotificationPort = AndroidNotificationAdapter(context)

    @Provides
    @Singleton
    fun provideNotificationPreferencesRepository(
        prefs: SharedPreferences
    ): NotificationPreferencesRepository = SharedPreferencesNotificationPreferencesRepository(prefs)

    @Provides
    fun provideGlobalBlockStatusUseCase(
        clock: ClockPort,
        sessionRepository: GlobalBlockSessionRepository,
        premiumRepository: PremiumRepository,
        firstLaunchRepository: FirstLaunchRepository,
        appConfigPort: AppConfigPort
    ): GlobalBlockStatusUseCase = GlobalBlockStatusUseCase(
        clock,
        sessionRepository,
        premiumRepository,
        firstLaunchRepository,
        appConfigPort
    )

    @Provides
    fun provideActivateGlobalBlockUseCase(
        clock: ClockPort,
        sessionRepository: GlobalBlockSessionRepository,
        appConfigPort: AppConfigPort
    ): ActivateGlobalBlockUseCase = ActivateGlobalBlockUseCase(clock, sessionRepository, appConfigPort)

    @Provides
    fun provideReconcilePremiumUseCase(
        entitlementPort: EntitlementPort,
        premiumRepository: PremiumRepository
    ): ReconcilePremiumUseCase = ReconcilePremiumUseCase(entitlementPort, premiumRepository)
}