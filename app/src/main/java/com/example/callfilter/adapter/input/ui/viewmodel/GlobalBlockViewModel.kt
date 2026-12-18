package com.example.callfilter.adapter.input.ui.viewmodel

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.callfilter.adapter.output.AdMobRewardedAdapter
import com.example.callfilter.domain.port.input.ActivateGlobalBlockUseCase
import com.example.callfilter.domain.port.input.GlobalBlockStatus
import com.example.callfilter.domain.port.input.GlobalBlockStatusUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class GlobalBlockViewModel @Inject constructor(
    private val status: GlobalBlockStatusUseCase,
    private val activate: ActivateGlobalBlockUseCase,
    private val rewardedAd: AdMobRewardedAdapter
) : ViewModel() {
    val uiState: StateFlow<GlobalBlockStatus> = flow {
        while (true) {
            emit(status.execute())
            delay(1_000)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), status.execute())

    fun renovar(activity: Activity) {
        viewModelScope.launch {
            val outcome = rewardedAd.show(activity)
            activate.execute(outcome)
        }
    }
}
