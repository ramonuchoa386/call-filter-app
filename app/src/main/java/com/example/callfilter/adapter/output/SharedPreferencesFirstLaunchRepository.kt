package com.example.callfilter.adapter.output

import android.content.SharedPreferences
import com.example.callfilter.domain.port.output.FirstLaunchRepository
import javax.inject.Inject

class SharedPreferencesFirstLaunchRepository @Inject constructor(
    private val prefs: SharedPreferences
) : FirstLaunchRepository {
    override fun getOrMark(now: Long): Long {
        val saved = prefs.getLong(KEY, 0L)
        if (saved > 0L) return saved
        prefs.edit().putLong(KEY, now).apply()
        return now
    }

    private companion object {
        const val KEY = "first_launch_at"
    }
}
