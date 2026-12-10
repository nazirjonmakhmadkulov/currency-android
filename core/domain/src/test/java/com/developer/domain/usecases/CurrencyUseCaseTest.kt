package com.developer.domain.usecases

import com.developer.domain.model.Currency
import com.developer.domain.repository.CurrencyLocalRepository
import com.developer.domain.repository.CurrencyRemoteRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CurrencyUseCaseTest {

    private val usd = Currency(
        id = 1,
        valId = 840,
        charCode = "USD",
        nominal = 1,
        name = "Доллар США",
        value = "9.2912"
    )
    private val eur = Currency(
        id = 2,
        valId = 978,
        charCode = "EUR",
        nominal = 1,
        name = "ЕВРО",
        value = "10.0930"
    )

    private val localRepository = FakeCurrencyLocalRepository(mutableListOf(usd, eur))
    private val remoteRepository = FakeCurrencyRemoteRepository()
    private val useCase = CurrencyUseCase(remoteRepository, localRepository)

    @Test
    fun getRemoteCurrenciesDelegatesDateAndExpToRemoteRepository() = runTest {
        val result = useCase.getRemoteCurrencies(DATE, EXP)

        assertEquals(DATE to EXP, remoteRepository.requested)
        assertEquals(listOf(usd), result)
    }

    @Test
    fun localCurrenciesAreExposedThroughFlows() = runTest {
        localRepository.currencies = mutableListOf(usd, eur)

        assertEquals(2, useCase.getLocalCurrencies().first().size)
        assertEquals(2, useCase.getFavoriteLocalCurrencies().first().size)
        assertEquals(2, useCase.getConverterLocalCurrencies().first().size)
    }

    @Test
    fun getLocalCurrencyByIdDelegatesToRepository() = runTest {
        assertEquals(eur, useCase.getLocalCurrencyById(eur.valId))
    }

    @Test
    fun updateLocalCurrencyDelegatesToRepository() = runTest {
        val updated = usd.copy(favorite = 1)

        useCase.updateLocalCurrency(updated)

        assertEquals(listOf(updated), localRepository.updated)
    }

    @Test
    fun emptyFavoritesAreExposedAsEmptyList() = runTest {
        localRepository.favorites = mutableListOf()

        assertTrue(useCase.getFavoriteLocalCurrencies().first().isEmpty())
    }

    private inner class FakeCurrencyLocalRepository(
        var currencies: MutableList<Currency>,
        var favorites: MutableList<Currency> = currencies.toMutableList(),
        var converters: MutableList<Currency> = currencies.toMutableList()
    ) : CurrencyLocalRepository {
        val updated = mutableListOf<Currency>()

        override fun getLocalCurrencies(): Flow<List<Currency>> = flowOf(currencies)

        override fun getFavoriteLocalCurrencies(): Flow<List<Currency>> = flowOf(favorites)

        override fun getConverterLocalCurrencies(): Flow<List<Currency>> = flowOf(converters)

        override suspend fun getLocalCurrencyById(valId: Int): Currency = currencies.first { it.valId == valId }

        override suspend fun updateLocalCurrency(currency: Currency) {
            updated += currency
        }

        override suspend fun deleteLocalCurrencies() {
            currencies.clear()
        }
    }

    private inner class FakeCurrencyRemoteRepository : CurrencyRemoteRepository {
        var requested: Pair<String, String>? = null

        override suspend fun getCurrencies(date: String, exp: String): List<Currency> {
            requested = date to exp
            return listOf(usd)
        }

        override suspend fun getHistories(d1: String, d2: String, cn: Int, cs: String, exp: String) = Unit
    }

    private companion object {
        const val DATE = "2026-12-10"
        const val EXP = "xmlout"
    }
}
