package com.developer.currency

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.developer.domain.usecases.CurrencyUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.random.Random
import kotlin.time.Duration.Companion.milliseconds

@HiltViewModel
class MainViewModel @Inject constructor(
    private val currencyUseCase: CurrencyUseCase,
) : ViewModel() {
    fun getRemoteCurrencies(date: String, exp: String) = viewModelScope.launch {
        currencyUseCase.getRemoteCurrencies(date, exp)
    }

    private val _minuteChannel = MutableStateFlow(false)
    val minuteChannel = _minuteChannel.asStateFlow()

    fun startMinuteTicker() = viewModelScope.launch {
        while (true) {
            _minuteChannel.update { !_minuteChannel.value }
            val randomDelay = Random.nextLong(30_000L, 60_000L)
            delay(randomDelay.milliseconds)
        }
    }
}