package com.developer.chart

import com.developer.domain.model.Currency
import com.developer.domain.model.History
import com.developer.domain.repository.CurrencyLocalRepository
import com.developer.domain.repository.CurrencyRemoteRepository
import com.developer.domain.repository.HistoryLocalRepository
import com.developer.domain.usecases.CurrencyUseCase
import com.developer.domain.usecases.HistoryUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ChartViewModelTest {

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
    fun getLocalValuteByIdPublishesCurrency() = runTest(dispatcher) {
        val viewModel = createViewModel(listOf(usd))

        assertNull(viewModel.getLocalCurrencyById.value)

        viewModel.getLocalValuteById(USD_ID)
        advanceUntilIdle()

        assertEquals("USD", viewModel.getLocalCurrencyById.value?.charCode)
    }

    @Test
    fun getRemoteHistoriesPassesArgumentsToRemoteRepository() = runTest(dispatcher) {
        val remoteRepository = FakeCurrencyRemoteRepository()
        val viewModel = createViewModel(listOf(usd), remoteRepository = remoteRepository)

        viewModel.getRemoteHistories(FROM, TO, USD_ID, "USD", EXP)
        advanceUntilIdle()

        assertEquals(HistoryRequest(FROM, TO, USD_ID, "USD", EXP), remoteRepository.historyRequest)
    }

    @Test
    fun localHistoriesAreLimitedByTakeEmissions() = runTest(dispatcher) {
        val localRepository = FakeHistoryLocalRepository(
            flow {
                emit(listOf(history("2026-12-10")))
                emit(listOf(history("2026-12-10"), history("2026-12-09")))
            }
        )
        val viewModel = createViewModel(listOf(usd), historyRepository = localRepository)

        // take(day + 1): при day = 0 берётся только первая эмиссия
        val emissions = viewModel.getLocalHistories(USD_ID, day = 0).toList()

        assertEquals(1, emissions.size)
        assertEquals(1, emissions.single().size)
        assertEquals(USD_ID to 0, localRepository.requested)
    }

    private fun createViewModel(
        currencies: List<Currency>,
        remoteRepository: FakeCurrencyRemoteRepository = FakeCurrencyRemoteRepository(),
        historyRepository: FakeHistoryLocalRepository = FakeHistoryLocalRepository(flowOf(emptyList()))
    ) = ChartViewModel(
        currencyUseCase = CurrencyUseCase(remoteRepository, FakeCurrencyLocalRepository(currencies)),
        historyUseCase = HistoryUseCase(historyRepository, remoteRepository)
    )

    private fun history(dates: String) = History(
        id = dates,
        dates = dates,
        valId = USD_ID,
        charCode = "USD",
        nominal = 1,
        value = "9.2912"
    )

    private class FakeCurrencyLocalRepository(
        private val currencies: List<Currency>
    ) : CurrencyLocalRepository {
        override fun getLocalCurrencies(): Flow<List<Currency>> = flowOf(currencies)

        override fun getFavoriteLocalCurrencies(): Flow<List<Currency>> = flowOf(currencies)

        override fun getConverterLocalCurrencies(): Flow<List<Currency>> = flowOf(currencies)

        override suspend fun getLocalCurrencyById(valId: Int): Currency = currencies.first { it.valId == valId }

        override suspend fun updateLocalCurrency(currency: Currency) = Unit

        override suspend fun deleteLocalCurrencies() = Unit
    }

    private class FakeCurrencyRemoteRepository : CurrencyRemoteRepository {
        var historyRequest: HistoryRequest? = null

        override suspend fun getCurrencies(date: String, exp: String): List<Currency> = emptyList()

        override suspend fun getHistories(d1: String, d2: String, cn: Int, cs: String, exp: String) {
            historyRequest = HistoryRequest(d1, d2, cn, cs, exp)
        }
    }

    private class FakeHistoryLocalRepository(
        private val histories: Flow<List<History>>
    ) : HistoryLocalRepository {
        var requested: Pair<Int, Int>? = null

        override fun getLocalHistories(valId: Int, day: Int): Flow<List<History>> {
            requested = valId to day
            return histories
        }

        override suspend fun deleteLocalHistory() = Unit

        override suspend fun deleteLocalHistories() = Unit
    }

    private data class HistoryRequest(
        val d1: String,
        val d2: String,
        val cn: Int,
        val cs: String,
        val exp: String
    )

    private companion object {
        const val USD_ID = 840
        const val FROM = "2025-12-10"
        const val TO = "2026-12-10"
        const val EXP = "xmlout"

        val usd = Currency(
            id = 1,
            valId = USD_ID,
            charCode = "USD",
            nominal = 1,
            name = "Доллар США",
            value = "9.2912"
        )
    }
}
