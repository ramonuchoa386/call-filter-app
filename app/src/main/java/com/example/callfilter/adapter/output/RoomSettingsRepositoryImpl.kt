package com.example.callfilter.adapter.output

import android.content.SharedPreferences
import com.example.callfilter.adapter.output.db.dao.BlockedContactDao
import com.example.callfilter.adapter.output.db.entity.BlockedContactEntity
import com.example.callfilter.domain.model.CallSettings
import com.example.callfilter.domain.model.HistoryRetention
import com.example.callfilter.domain.port.output.CallSettingsRepository

private const val KEY_BLOCK_UNKNOWN = "block_unknown"
private const val KEY_HISTORY_RETENTION_DAYS = "history_retention_days"

class RoomSettingsRepositoryImpl(
    private val prefs: SharedPreferences,
    private val blockedContactDao: BlockedContactDao,
    private val snapshotCache: ScreeningSnapshotCache
) : CallSettingsRepository {

    override fun getSettings(): CallSettings {
        val blockUnknown = prefs.getBoolean(KEY_BLOCK_UNKNOWN, false)
        val retention = HistoryRetention.fromDays(
            prefs.getInt(KEY_HISTORY_RETENTION_DAYS, HistoryRetention.DEFAULT.days)
        )
        return CallSettings(
            blockUnknown = blockUnknown,
            blockedNumbers = snapshotCache.blockedNumbers,
            historyRetention = retention
        )
    }

    override fun saveSettings(settings: CallSettings) {
        prefs.edit()
            .putBoolean(KEY_BLOCK_UNKNOWN, settings.blockUnknown)
            .putInt(KEY_HISTORY_RETENTION_DAYS, settings.historyRetention.days)
            .apply()
        snapshotCache.updateBlockedNumbers(settings.blockedNumbers)
    }
}