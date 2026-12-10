package com.developer.converter

import com.developer.domain.model.Currency
import com.developer.domain.repository.CurrencyLocalRepository
import com.developer.domain.repository.CurrencyRemoteRepository
import com.developer.domain.usecases.CurrencyUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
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
import kotlinx.coroutines.withTimeoutOrNull

@OptIn(ExperimentalCoroutinesApi::class)
class ConverterViewModelTest {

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
    fun converterCurrenciesComeFromRepository() = runTest(dispatcher) {
        val viewModel = createViewModel(usd)
        // stateIn(WhileSubscribed) публикует значение только при наличии подписчика
        backgroundScope.launch { viewModel.currencies.collect { } }
        advanceUntilIdle()

        assertEquals(listOf("USD"), viewModel.currencies.value.map { it.charCode })
    }

    @Test
    fun tjsInputConvertsToEachForeignCurrency() = runTest(dispatcher) {
        val viewModel = createViewModel(usd, eur, jpy)
        backgroundScope.launch { viewModel.currencies.collect { } }
        advanceUntilIdle()

        viewModel.submitConverterInput(id = 0, amount = 100.0, nominal = 1, value = 0.0)
        advanceUntilIdle()

        val values = viewModel.foreignCurrencyState.first().associate { it.charCode to it.value.parseAmount() }
        assertEquals(100.0 / 9.2912, values.getValue("USD"), TOLERANCE)
        assertEquals(100.0 / 10.0930, values.getValue("EUR"), TOLERANCE)
        // Для JPY номинал 10: 100 TJS * 10 / 0.5759
        assertEquals(100.0 * 10 / 0.5759, values.getValue("JPY"), TOLERANCE)
    }

    @Test
    fun foreignInputConvertsToTjsAndOtherCurrencies() = runTest(dispatcher) {
        val viewModel = createViewModel(usd, eur)
        backgroundScope.launch { viewModel.currencies.collect { } }
        advanceUntilIdle()

        // 10 USD -> TJS: 10 * 9.2912 / 1
        viewModel.submitConverterInput(id = usd.id, amount = 10.0, nominal = 1, value = 9.2912)
        advanceUntilIdle()

        assertEquals(92.912, viewModel.nationalCurrencyState.first().parseAmount(), TOLERANCE)
        val eurValue = viewModel.foreignCurrencyState.first().single { it.charCode == "EUR" }.value.parseAmount()
        assertEquals(92.912 / 10.0930, eurValue, TOLERANCE)
    }

    @Test
    fun zeroAmountResetsAllValuesInForeignMode() = runTest(dispatcher) {
        val viewModel = createViewModel(usd, eur)
        backgroundScope.launch { viewModel.currencies.collect { } }
        advanceUntilIdle()

        viewModel.submitConverterInput(id = usd.id, amount = 0.0, nominal = 1, value = 9.2912)
        advanceUntilIdle()

        assertEquals("0.0", viewModel.nationalCurrencyState.first())
        assertEquals(listOf("0.0", "0.0"), viewModel.foreignCurrencyState.first().map { it.value })
    }

    @Test
    fun submissionIsIgnoredWhenConverterHasNoCurrencies() = runTest(dispatcher) {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.submitConverterInput(id = 0, amount = 100.0, nominal = 1, value = 0.0)
        advanceUntilIdle()

        val emission = withTimeoutOrNull(NO_EMISSION_TIMEOUT_MS) { viewModel.foreignCurrencyState.first() }
        assertNull(emission)
    }

    /**
     * Utils.format() использует DecimalFormat с локалью устройства, поэтому в ru-локали
     * результат приходит с запятой. Парсим через локаль-независимое приведение.
     */
    private fun String.parseAmount(): Double = replace(',', '.').toDouble()

    private fun createViewModel(vararg currencies: Currency): ConverterViewModel {
        val localRepository = FakeCurrencyLocalRepository(currencies.toList())
        val useCase = CurrencyUseCase(FakeCurrencyRemoteRepository(), localRepository)
        return ConverterViewModel(useCase)
    }

    private class FakeCurrencyLocalRepository(
        private val converterCurrencies: List<Currency>
    ) : CurrencyLocalRepository {
        override fun getLocalCurrencies(): Flow<List<Currency>> = flowOf(converterCurrencies)

        override fun getFavoriteLocalCurrencies(): Flow<List<Currency>> = flowOf(converterCurrencies)

        override fun getConverterLocalCurrencies(): Flow<List<Currency>> = flowOf(converterCurrencies)

        override suspend fun getLocalCurrencyById(valId: Int): Currency =
            converterCurrencies.first { it.valId == valId }

        override suspend fun updateLocalCurrency(currency: Currency) = Unit

        override suspend fun deleteLocalCurrencies() = Unit
    }

    private class FakeCurrencyRemoteRepository : CurrencyRemoteRepository {
        override suspend fun getCurrencies(date: String, exp: String): List<Currency> = emptyList()

        override suspend fun getHistories(d1: String, d2: String, cn: Int, cs: String, exp: String) = Unit
    }

    private companion object {
        const val TOLERANCE = 0.0001
        const val NO_EMISSION_TIMEOUT_MS = 100L

        val usd = Currency(
            id = 1,
            valId = 840,
            charCode = "USD",
            nominal = 1,
            name = "Доллар США",
            value = "9.2912",
            converter = 1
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
        val jpy = Currency(
            id = 3,
            valId = 392,
            charCode = "JPY",
            nominal = 10,
            name = "Японская йена",
            value = "0.5759",
            converter = 1
        )
    }
}
