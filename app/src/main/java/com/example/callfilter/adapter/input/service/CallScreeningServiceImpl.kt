package com.example.callfilter.adapter.input.service

import android.net.Uri
import android.os.Build
import android.telecom.Call
import android.telecom.CallScreeningService
import android.content.SharedPreferences
import androidx.annotation.RequiresApi
import com.example.callfilter.di.IoDispatcher
import com.example.callfilter.domain.port.input.EvaluateCallUseCase
import com.example.callfilter.domain.port.input.LogCallUseCase
import com.example.callfilter.domain.port.input.PurgeExpiredCallLogsUseCase
import com.example.callfilter.domain.port.input.GlobalBlockStatusUseCase
import com.example.callfilter.domain.model.CallScreeningPolicy
import com.example.callfilter.domain.model.RepeatedCallPolicy
import com.example.callfilter.adapter.output.CallLogSnapshotCache
import com.example.callfilter.domain.model.ScreeningDecision
import com.example.callfilter.domain.model.ScreeningInput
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

    @Inject
    lateinit var globalBlockStatusUseCase: GlobalBlockStatusUseCase

    @Inject
    lateinit var prefs: SharedPreferences

    @Inject
    lateinit var callLogSnapshotCache: CallLogSnapshotCache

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

        val settings = settingsRepository.getSettings()
        val statusGlobal = globalBlockStatusUseCase.execute()
        val bypassEnabled = prefs.getBoolean("repeated_call_bypass_enabled", false)
        val decisao = CallScreeningPolicy.decide(
            ScreeningInput(
                isSpecificallyBlocked = settings.blockedNumbers.any {
                    com.example.callfilter.domain.model.PhoneNumberNormalizer.areEquivalent(phoneNumber, it)
                },
                isGlobalBlockEnabled = settings.blockUnknown,
                isGlobalBlockInForce = statusGlobal.isInForce,
                isContact = { contactLookupPort.isContact(phoneNumber) },
                isRepeatedCall = {
                    if (!bypassEnabled) false
                    else RepeatedCallPolicy.isRepeated(
                        callLogSnapshotCache.recentTimestamps(phoneNumber, System.currentTimeMillis() - 15 * 60_000L),
                        System.currentTimeMillis(),
                        15 * 60_000L
                    )
                }
            )
        )
        val shouldBlock = decisao == ScreeningDecision.BLOCK_SPECIFIC || decisao == ScreeningDecision.BLOCK_GLOBAL
        val status = when (decisao) {
            ScreeningDecision.BLOCK_SPECIFIC -> "BLOCKED"
            ScreeningDecision.BLOCK_GLOBAL -> "BLOCKED"
            ScreeningDecision.ALLOW -> if (bypassEnabled) "BYPASSED" else "ACCEPTED"
        }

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