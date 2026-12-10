package com.example.callfilter.adapter.input.service

import android.net.Uri
import android.os.Build
import android.telecom.Call
import android.telecom.CallScreeningService
import androidx.annotation.RequiresApi
import com.example.callfilter.di.IoDispatcher
import com.example.callfilter.domain.port.input.EvaluateCallUseCase
import com.example.callfilter.domain.port.input.LogCallUseCase
import com.example.callfilter.domain.port.input.PurgeExpiredCallLogsUseCase
import com.example.callfilter.domain.port.output.CallLogRepository
import com.example.callfilter.domain.port.output.CallSettingsRepository
import com.example.callfilter.domain.port.output.ContactLookupPort
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@RequiresApi(Build.VERSION_CODES.Q)
@AndroidEntryPoint
class CallScreeningServiceImpl : CallScreeningService() {

    @Inject
    lateinit var settingsRepository: CallSettingsRepository

    @Inject
    lateinit var contactLookupPort: ContactLookupPort

    @Inject
    lateinit var callLogRepository: CallLogRepository

    @Inject
    @IoDispatcher
    lateinit var ioDispatcher: CoroutineDispatcher

    private val serviceScope by lazy {
        CoroutineScope(SupervisorJob() + ioDispatcher)
    }

    override fun onScreenCall(callDetails: Call.Details) {
        if (callDetails.callDirection != Call.Details.DIRECTION_INCOMING) return

        val rawHandle: Uri? = callDetails.handle
        val phoneNumber = rawHandle?.schemeSpecificPart.orEmpty()

        val evaluateUseCase = EvaluateCallUseCase(settingsRepository, contactLookupPort)
        val logCallUseCase = LogCallUseCase(callLogRepository)
        val purgeExpiredCallLogsUseCase = PurgeExpiredCallLogsUseCase(callLogRepository, settingsRepository)

        val shouldBlock = evaluateUseCase.execute(phoneNumber)
        val status = if (shouldBlock) "BLOCKED" else "ACCEPTED"

        serviceScope.launch {
            logCallUseCase.execute(phoneNumber, status)
            purgeExpiredCallLogsUseCase.execute(System.currentTimeMillis())
        }

        val response = CallResponse.Builder()
        if (shouldBlock) {
            response.setDisallowCall(true)
                .setRejectCall(true)
                .setSkipCallLog(false)
                .setSkipNotification(false)
        }

        respondToCall(callDetails, response.build())
    }
}