package com.developer.home

import androidx.lifecycle.viewModelScope
import com.developer.domain.model.Currency
import com.developer.domain.repository.CurrencyLocalRepository
import com.developer.domain.repository.CurrencyRemoteRepository
import com.developer.domain.usecases.CurrencyUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun favoritesComeFromLocalRepository() = runTest(dispatcher) {
        val viewModel = createViewModel(favorites = listOf(usd))

        val result = viewModel.fetchFavoriteCurrencies().first()

        assertEquals(listOf("USD"), result.map { it.charCode })
    }

    @Test
    fun refreshRequestsRemoteCurrenciesWithGivenDate() = runTest(dispatcher) {
        val remoteRepository = FakeCurrencyRemoteRepository()
        val viewModel = createViewModel(remoteRepository = remoteRepository)

        viewModel.getRemoteCurrencies(DATE, EXP)
        advanceUntilIdle()

        assertEquals(DATE to EXP, remoteRepository.requested)
    }

    @Test
    fun emptyFavoritesArePropagated() = runTest(dispatcher) {
        val viewModel = createViewModel(favorites = emptyList())

        assertEquals(emptyList<Currency>(), viewModel.fetchFavoriteCurrencies().first())
    }

    private fun createViewModel(
        favorites: List<Currency> = emptyList(),
        remoteRepository: FakeCurrencyRemoteRepository = FakeCurrencyRemoteRepository()
    ) = HomeViewModel(
        CurrencyUseCase(remoteRepository, FakeCurrencyLocalRepository(favorites))
    )

    private class FakeCurrencyLocalRepository(
        private val favorites: List<Currency>
    ) : CurrencyLocalRepository {
        override fun getLocalCurrencies(): Flow<List<Currency>> = flowOf(favorites)

        override fun getFavoriteLocalCurrencies(): Flow<List<Currency>> = flowOf(favorites)

        override fun getConverterLocalCurrencies(): Flow<List<Currency>> = flowOf(emptyList())

        override suspend fun getLocalCurrencyById(valId: Int): Currency = favorites.first { it.valId == valId }

        override suspend fun updateLocalCurrency(currency: Currency) = Unit

        override suspend fun deleteLocalCurrencies() = Unit
    }

    private class FakeCurrencyRemoteRepository : CurrencyRemoteRepository {
        var requested: Pair<String, String>? = null

        override suspend fun getCurrencies(date: String, exp: String): List<Currency> {
            requested = date to exp
            return emptyList()
        }

        override suspend fun getHistories(d1: String, d2: String, cn: Int, cs: String, exp: String) = Unit
    }

    private companion object {
        const val DATE = "2026-12-10"
        const val EXP = "xmlout"

        val usd = Currency(
            id = 1,
            valId = 840,
            charCode = "USD",
            nominal = 1,
            name = "Доллар США",
            value = "9.2912",
            favorite = 1
        )
    }
}
