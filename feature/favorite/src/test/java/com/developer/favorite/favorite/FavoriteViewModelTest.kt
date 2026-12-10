package com.developer.favorite.favorite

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
class FavoriteViewModelTest {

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
    fun updateLocalCurrencyIsForwardedToRepository() = runTest(dispatcher) {
        val localRepository = FakeCurrencyLocalRepository()
        val viewModel = FavoriteViewModel(
            CurrencyUseCase(FakeCurrencyRemoteRepository(), localRepository)
        )
        val updated = usd.copy(favorite = 0, converter = 1)

        viewModel.updateLocalCurrency(updated)
        advanceUntilIdle()

        assertEquals(listOf(updated), localRepository.updated)
    }

    @Test
    fun fetchFavoritesAndConvertersUseDifferentSources() = runTest(dispatcher) {
        val localRepository = FakeCurrencyLocalRepository(
            favorites = flowOf(listOf(usd)),
            converters = flowOf(listOf(eur))
        )
        val viewModel = FavoriteViewModel(
            CurrencyUseCase(FakeCurrencyRemoteRepository(), localRepository)
        )

        assertEquals("USD", viewModel.fetchFavorites().first().single().charCode)
        assertEquals("EUR", viewModel.fetchConverters().first().single().charCode)
    }

    private class FakeCurrencyLocalRepository(
        private val favorites: Flow<List<Currency>> = flowOf(emptyList()),
        private val converters: Flow<List<Currency>> = flowOf(emptyList())
    ) : CurrencyLocalRepository {
        val updated = mutableListOf<Currency>()

        override fun getLocalCurrencies(): Flow<List<Currency>> = flowOf(emptyList())

        override fun getFavoriteLocalCurrencies(): Flow<List<Currency>> = favorites

        override fun getConverterLocalCurrencies(): Flow<List<Currency>> = converters

        override suspend fun getLocalCurrencyById(valId: Int): Currency = usd

        override suspend fun updateLocalCurrency(currency: Currency) {
            updated += currency
        }

        override suspend fun deleteLocalCurrencies() = Unit
    }

    private class FakeCurrencyRemoteRepository : CurrencyRemoteRepository {
        override suspend fun getCurrencies(date: String, exp: String): List<Currency> = emptyList()

        override suspend fun getHistories(d1: String, d2: String, cn: Int, cs: String, exp: String) = Unit
    }

    private companion object {
        val usd = Currency(
            id = 1,
            valId = 840,
            charCode = "USD",
            nominal = 1,
            name = "Доллар США",
            value = "9.2912",
            favorite = 1
        )
        val eur = Currency(
            id = 2,
            valId = 978,
            charCode = "EUR",
            nominal = 1,
            name = "ЕВРО",
            value = "10.0930",
            converter = 1
        )
    }
}
