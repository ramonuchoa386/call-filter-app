package com.example.callfilter.adapter.output

import android.content.SharedPreferences
import com.example.callfilter.domain.model.GlobalBlockSession
import com.example.callfilter.domain.port.output.GlobalBlockSessionRepository
import javax.inject.Inject

class SharedPreferencesGlobalBlockSessionRepository @Inject constructor(
    private val prefs: SharedPreferences
) : GlobalBlockSessionRepository {
    override fun get(): GlobalBlockSession = GlobalBlockSession(
        prefs.getLong(KEY_EXPIRES_AT, 0L),
        prefs.getLong(KEY_LAST_SEEN, 0L)
    )

    override fun save(sessao: GlobalBlockSession) {
        prefs.edit()
            .putLong(KEY_EXPIRES_AT, sessao.expiresAt)
            .putLong(KEY_LAST_SEEN, sessao.lastSeenAt)
            .apply()
    }

    private companion object {
        const val KEY_EXPIRES_AT = "global_block_expires_at"
        const val KEY_LAST_SEEN = "global_block_last_seen"
    }
}
