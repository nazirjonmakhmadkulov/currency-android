package com.developer.currency.ui.widget

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.developer.domain.model.Currency
import com.developer.domain.usecases.CurrencyUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class WidgetViewModel
    @Inject
    constructor(
        currencyUseCase: CurrencyUseCase,
    ) : ViewModel() {
        val currencies: StateFlow<List<Currency>> =
            currencyUseCase
                .getLocalCurrencies()
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    }