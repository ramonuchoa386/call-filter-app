package com.example.callfilter.adapter.output

import com.example.callfilter.domain.port.output.ClockPort
import javax.inject.Inject

class SystemClockAdapter @Inject constructor() : ClockPort {
    override fun nowMillis(): Long = System.currentTimeMillis()
}
