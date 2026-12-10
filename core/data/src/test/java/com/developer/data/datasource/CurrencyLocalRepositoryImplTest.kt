package com.developer.data.datasource

import com.developer.database.dao.CurrencyDao
import com.developer.database.entities.CurrencyEntity
import com.developer.domain.model.Currency
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CurrencyLocalRepositoryImplTest {

    private val dao = FakeCurrencyDao()
    private val repository = CurrencyLocalRepositoryImpl(dao)

    @Test
    fun getLocalCurrenciesMapsEntitiesToModels() = runTest {
        dao.currencies.value = listOf(usdEntity, eurEntity)

        val result = repository.getLocalCurrencies().first()

        assertEquals(listOf("USD", "EUR"), result.map { it.charCode })
        assertEquals("9.2912", result.first().value)
        assertEquals("9.2912", result.first().value2)
    }

    @Test
    fun favoritesAreFilteredByDao() = runTest {
        dao.currencies.value = listOf(usdEntity.copy(favoritesValute = 1), eurEntity)

        val result = repository.getFavoriteLocalCurrencies().first()

        assertEquals(listOf("USD"), result.map { it.charCode })
        assertEquals(1, result.single().favorite)
    }

    @Test
    fun converterCurrenciesAreFilteredByDao() = runTest {
        dao.currencies.value = listOf(usdEntity, eurEntity.copy(favoritesConverter = 1))

        val result = repository.getConverterLocalCurrencies().first()

        assertEquals(listOf("EUR"), result.map { it.charCode })
        assertEquals(1, result.single().converter)
    }

    @Test
    fun getLocalCurrencyByIdReturnsMappedModel() = runTest {
        dao.currencies.value = listOf(usdEntity, eurEntity)

        val result = repository.getLocalCurrencyById(eurEntity.valId)

        assertEquals("EUR", result.charCode)
        assertEquals(eurEntity.name, result.name)
    }

    @Test
    fun updateLocalCurrencyPassesEntityToDao() = runTest {
        repository.updateLocalCurrency(usdModel.copy(favorite = 1, converter = 0))

        val updated = requireNotNull(dao.updated)
        assertEquals(usdEntity.valId, updated.valId)
        assertEquals(1, updated.favoritesValute)
        assertEquals(0, updated.favoritesConverter)
    }

    @Test
    fun deleteLocalCurrenciesClearsTable() = runTest {
        repository.deleteLocalCurrencies()

        assertTrue(dao.cleared)
    }

    private val usdEntity = CurrencyEntity(
        id = 1,
        valId = 840,
        charCode = "USD",
        nominal = 1,
        name = "Доллар США",
        value = "9.2912",
        dates = "10.12.2026"
    )
    private val eurEntity = CurrencyEntity(
        id = 2,
        valId = 978,
        charCode = "EUR",
        nominal = 1,
        name = "ЕВРО",
        value = "10.0930",
        dates = "10.12.2026"
    )
    private val usdModel = Currency(
        id = 1,
        valId = 840,
        charCode = "USD",
        nominal = 1,
        name = "Доллар США",
        value = "9.2912",
        dates = "10.12.2026"
    )

    private class FakeCurrencyDao : CurrencyDao {
        val currencies = MutableStateFlow<List<CurrencyEntity>>(emptyList())
        var updated: CurrencyEntity? = null
        var cleared = false

        override suspend fun getCurrencyById(valId: Int): CurrencyEntity =
            currencies.value.first { it.valId == valId }

        override suspend fun isCurrencyExist(valId: Int): Boolean = currencies.value.any { it.valId == valId }

        override fun getCurrencies(): Flow<List<CurrencyEntity>> = currencies

        override fun getConverterCurrencies(): Flow<List<CurrencyEntity>> =
            currencies.map { list -> list.filter { it.favoritesConverter == 1 } }

        override fun getFavoritesCurrencies(): Flow<List<CurrencyEntity>> =
            currencies.map { list -> list.filter { it.favoritesValute == 1 } }

        override suspend fun insertCurrency(valute: CurrencyEntity) = Unit

        override suspend fun updateCurrency(valutes: CurrencyEntity) {
            updated = valutes
        }

        override suspend fun updateCurrency(
            code: String,
            nomi: Int,
            name: String,
            value: String,
            dates: String,
            id: Int
        ) = Unit

        override suspend fun deleteCurrency(valutes: CurrencyEntity) = Unit

        override suspend fun deleteCurrencies() {
            cleared = true
        }
    }
}
