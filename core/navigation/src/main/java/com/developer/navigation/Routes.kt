package com.developer.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
data object HomeRoute : NavKey

@Serializable
data object ConverterRoute : NavKey

@Serializable
data object CurrenciesRoute : NavKey

@Serializable
data object SettingsRoute : NavKey

@Serializable
data class ChartRoute(
    val valId: Int,
    val charCode: String,
) : NavKey

@Serializable
data class CurrencyPickerRoute(
    val mode: String,
) : NavKey

@Serializable
data object WidgetRoute : NavKey
