package com.developer.currencies

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.developer.domain.model.Currency
import com.developer.domain.usecases.CurrencyUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CurrenciesViewModel @Inject constructor(private val currencyUseCase: CurrencyUseCase) : ViewModel() {
    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    val allCurrencies: StateFlow<List<Currency>> = currencyUseCase.getLocalCurrencies()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    internal fun getRemoteCurrencies(date: String, exp: String) = viewModelScope.launch {
        currencyUseCase.getRemoteCurrencies(date, exp)
    }

    fun refresh(date: String, exp: String) = viewModelScope.launch {
        _isRefreshing.value = true
        try {
            currencyUseCase.getRemoteCurrencies(date, exp)
        } finally {
            _isRefreshing.value = false
        }
    }

    internal fun fetchLocalCurrencies(): Flow<List<Currency>> = currencyUseCase.getLocalCurrencies()
}
