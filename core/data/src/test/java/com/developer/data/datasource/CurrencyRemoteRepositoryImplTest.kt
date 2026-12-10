package com.developer.data.datasource

import android.content.SharedPreferences
import com.developer.database.dao.CurrencyDao
import com.developer.database.dao.HistoryDao
import com.developer.database.entities.CurrencyEntity
import com.developer.database.entities.HistoryEntity
import com.developer.domain.AppSettings
import com.developer.network.model.CurrenciesDto
import com.developer.network.model.CurrencyDto
import com.developer.network.model.HistoriesDto
import com.developer.network.model.HistoryDto
import com.developer.network.retrofit.CurrencyService
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class CurrencyRemoteRepositoryImplTest {

    private val currencies = listOf(
        dto(840, "USD", "9.2912"),
        dto(978, "EUR", "10.0930"),
        dto(643, "RUB", "0.1124"),
        dto(156, "CNY", "1.3914"),
        dto(398, "KZT", "0.1985")
    )

    @Test
    fun concurrentSyncDoesNotDuplicateCurrencies() = runTest {
        val dao = FakeCurrencyDao()
        val repository = createRepository(dao)

        coroutineScope {
            repeat(SYNC_CALLS) {
                launch { repository.getCurrencies(DATE, EXP) }
            }
        }

        assertEquals(currencies.size, dao.currencies.size)
        assertEquals(currencies.size, dao.currencies.map { it.valId }.distinct().size)
    }

    @Test
    fun defaultFavoritesAreSetOnlyOnFirstInsert() = runTest {
        val dao = FakeCurrencyDao()
        val repository = createRepository(dao)

        repository.getCurrencies(DATE, EXP)

        val favorites = dao.currencies.filter { it.favoritesValute == 1 }.map { it.valId }.toSet()
        assertEquals(DEFAULT_FAVORITES, favorites)
        assertTrue(dao.currencies.filter { it.valId in DEFAULT_FAVORITES }.all { it.favoritesConverter == 1 })
    }

    @Test
    fun refreshDoesNotResetUserFavoriteFlags() = runTest {
        val dao = FakeCurrencyDao()
        val repository = createRepository(dao)
        repository.getCurrencies(DATE, EXP)
        dao.setFavorites(USD, favorite = 0, converter = 0)

        repository.getCurrencies(DATE, EXP)

        val usd = dao.currencies.single { it.valId == USD }
        assertEquals(currencies.size, dao.currencies.size)
        assertEquals(0, usd.favoritesValute)
        assertEquals(0, usd.favoritesConverter)
    }

    @Test
    fun refreshUpdatesRateAndDate() = runTest {
        val service = FakeCurrencyService(listOf(dto(USD, "USD", "9.0000")))
        val dao = FakeCurrencyDao()
        val repository = createRepository(dao, service)

        repository.getCurrencies(PREVIOUS_DATE, EXP)
        service.currencies = listOf(dto(USD, "USD", "9.2912"))
        repository.getCurrencies(DATE, EXP)

        val usd = dao.currencies.single()
        assertEquals("9.2912", usd.value)
        assertEquals("10.12.2026", usd.dates)
        assertEquals(1, usd.favoritesValute)
    }

    @Test
    fun networkFailureReturnsEmptyList() = runTest {
        val service = FakeCurrencyService(currencies).apply { failure = IOException("no network") }
        val dao = FakeCurrencyDao()
        val repository = createRepository(dao, service)

        val result = repository.getCurrencies(DATE, EXP)

        assertTrue(result.isEmpty())
        assertTrue(dao.currencies.isEmpty())
    }

    @Test
    fun historiesArePersistedWithDbDate() = runTest {
        val service = FakeCurrencyService(emptyList(), listOf(historyDto("10.12.2026")))
        val historyDao = FakeHistoryDao()
        val repository = createRepository(service = service, historyDao = historyDao)

        repository.getHistories(FROM, DATE, USD, "USD", EXP)

        val saved = historyDao.rows.single()
        assertEquals("2026-12-10", saved.dates)
        assertEquals(USD, saved.valId)
        assertEquals("USD", saved.charCode)
        assertEquals(listOf("ru", FROM, DATE, USD, "USD", EXP), service.historyRequest)
    }

    @Test
    fun duplicateHistoryRecordIsNotInsertedTwice() = runTest {
        val service = FakeCurrencyService(emptyList(), listOf(historyDto("10.12.2026")))
        val historyDao = FakeHistoryDao()
        val repository = createRepository(service = service, historyDao = historyDao)

        repository.getHistories(FROM, DATE, USD, "USD", EXP)
        repository.getHistories(FROM, DATE, USD, "USD", EXP)

        assertEquals(1, historyDao.rows.size)
    }

    /**
     * Ветка удаления в репозитории срабатывает только если запись за тот же день уже есть
     * и её дата старше года назад. Для запросов истории она недостижима, поэтому проверяем,
     * что существующая запись просто остаётся и не дублируется.
     */
    @Test
    fun existingHistoryRecordIsKeptAndNotDuplicated() = runTest {
        val service = FakeCurrencyService(emptyList(), listOf(historyDto("10.12.2026")))
        val historyDao = FakeHistoryDao().apply {
            rows += HistoryEntity(
                dates = "2026-12-10",
                valId = USD,
                charCode = "USD",
                nominal = 1,
                value = "9.2000"
            )
        }
        val repository = createRepository(service = service, historyDao = historyDao)

        repository.getHistories(FROM, DATE, USD, "USD", EXP)

        assertTrue(historyDao.deletedValIds.isEmpty())
        assertEquals(1, historyDao.rows.size)
        assertEquals("9.2000", historyDao.rows.single().value)
    }

    @Test
    fun historyNetworkFailureIsIgnored() = runTest {
        val service = FakeCurrencyService(emptyList(), listOf(historyDto("10.12.2026")))
            .apply { failure = IOException("no network") }
        val historyDao = FakeHistoryDao()
        val repository = createRepository(service = service, historyDao = historyDao)

        repository.getHistories(FROM, DATE, USD, "USD", EXP)

        assertTrue(historyDao.rows.isEmpty())
    }

    private fun historyDto(date: String) = HistoryDto(
        dates = date,
        valId = USD,
        charCode = "USD",
        nominal = 1,
        value = "9.2912"
    )

    private fun createRepository(
        dao: FakeCurrencyDao = FakeCurrencyDao(),
        service: FakeCurrencyService = FakeCurrencyService(currencies),
        historyDao: FakeHistoryDao = FakeHistoryDao()
    ) = CurrencyRemoteRepositoryImpl(
        currencyRemoteDataSource = CurrencyRemoteDataSource(service, AppSettings(FakeSharedPreferences())),
        currencyDao = dao,
        historyDao = historyDao
    )

    private fun dto(valId: Int, charCode: String, value: String) = CurrencyDto(
        valId = valId,
        charCode = charCode,
        nominal = 1,
        name = charCode,
        value = value
    )

    private class FakeCurrencyService(
        var currencies: List<CurrencyDto>,
        var histories: List<HistoryDto> = emptyList()
    ) : CurrencyService {
        var failure: Throwable? = null
        var historyRequest: List<Any>? = null

        override suspend fun getRemoteCurrencies(lang: String, date: String, exp: String): CurrenciesDto {
            delay(NETWORK_DELAY_MS)
            failure?.let { throw it }
            return CurrenciesDto(valute = currencies, dates = date, name = "test")
        }

        override suspend fun getRemoteHistories(
            lang: String,
            d1: String,
            d2: String,
            cn: Int,
            cs: String,
            exp: String
        ): HistoriesDto {
            historyRequest = listOf(lang, d1, d2, cn, cs, exp)
            failure?.let { throw it }
            return HistoriesDto(history = histories, date1 = d1, date2 = d2, name = "test")
        }
    }

    /**
     * Задержки в isCurrencyExist/insertCurrency расширяют окно гонки:
     * без Mutex оба корутин-вызова успевают увидеть пустую таблицу и вставить дубликат.
     */
    private class FakeCurrencyDao : CurrencyDao {
        private val rows = mutableListOf<CurrencyEntity>()
        private val state = MutableStateFlow<List<CurrencyEntity>>(emptyList())
        private var nextId = 1

        val currencies: List<CurrencyEntity> get() = rows.toList()

        override suspend fun getCurrencyById(valId: Int): CurrencyEntity = rows.first { it.valId == valId }

        override suspend fun isCurrencyExist(valId: Int): Boolean {
            delay(CHECK_DELAY_MS)
            return rows.any { it.valId == valId }
        }

        override fun getCurrencies(): Flow<List<CurrencyEntity>> = state

        override fun getConverterCurrencies(): Flow<List<CurrencyEntity>> =
            state.map { list -> list.filter { it.favoritesConverter == 1 } }

        override fun getFavoritesCurrencies(): Flow<List<CurrencyEntity>> =
            state.map { list -> list.filter { it.favoritesValute == 1 } }

        override suspend fun insertCurrency(valute: CurrencyEntity) {
            delay(INSERT_DELAY_MS)
            rows += valute.copy(id = nextId++)
            publish()
        }

        override suspend fun updateCurrency(valutes: CurrencyEntity) {
            rows.forEachIndexed { index, entity ->
                if (entity.id == valutes.id) rows[index] = valutes
            }
            publish()
        }

        override suspend fun updateCurrency(
            code: String,
            nomi: Int,
            name: String,
            value: String,
            dates: String,
            id: Int
        ) {
            rows.forEachIndexed { index, entity ->
                if (entity.valId == id) {
                    rows[index] = entity.copy(charCode = code, nominal = nomi, name = name, value = value, dates = dates)
                }
            }
            publish()
        }

        override suspend fun deleteCurrency(valutes: CurrencyEntity) {
            rows.removeAll { it.id == valutes.id }
            publish()
        }

        override suspend fun deleteCurrencies() {
            rows.clear()
            publish()
        }

        fun setFavorites(valId: Int, favorite: Int, converter: Int) {
            rows.forEachIndexed { index, entity ->
                if (entity.valId == valId) {
                    rows[index] = entity.copy(favoritesValute = favorite, favoritesConverter = converter)
                }
            }
            publish()
        }

        private fun publish() {
            state.value = rows.toList()
        }
    }

    private class FakeHistoryDao : HistoryDao {
        val rows = mutableListOf<HistoryEntity>()
        val deletedValIds = mutableListOf<Int>()

        override fun getHistories(valId: Int, limit: Int): Flow<List<HistoryEntity>> = flowOf(rows)

        override suspend fun isCurrencyExist(dates: String, id: Int): Boolean =
            rows.any { it.dates == dates && it.valId == id }

        override suspend fun insertHistory(history: HistoryEntity) {
            rows += history
        }

        override suspend fun updateHistory(history: HistoryEntity) = Unit

        override suspend fun deleteHistory(id: Int) {
            deletedValIds += id
        }

        override suspend fun deleteHistories() = Unit
    }

    private class FakeSharedPreferences : SharedPreferences {
        private val values = mutableMapOf<String, Any?>()

        override fun getAll(): MutableMap<String, *> = values.toMutableMap()

        override fun getString(key: String?, defValue: String?): String? = key?.let { values[it] as? String } ?: defValue

        @Suppress("UNCHECKED_CAST")
        override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? =
            key?.let { values[it] as? MutableSet<String> } ?: defValues

        override fun getInt(key: String?, defValue: Int): Int = key?.let { values[it] as? Int } ?: defValue

        override fun getLong(key: String?, defValue: Long): Long = key?.let { values[it] as? Long } ?: defValue

        override fun getFloat(key: String?, defValue: Float): Float = key?.let { values[it] as? Float } ?: defValue

        override fun getBoolean(key: String?, defValue: Boolean): Boolean =
            key?.let { values[it] as? Boolean } ?: defValue

        override fun contains(key: String?): Boolean = key != null && values.containsKey(key)

        override fun edit(): SharedPreferences.Editor = FakeEditor()

        override fun registerOnSharedPreferenceChangeListener(
            listener: SharedPreferences.OnSharedPreferenceChangeListener?
        ) = Unit

        override fun unregisterOnSharedPreferenceChangeListener(
            listener: SharedPreferences.OnSharedPreferenceChangeListener?
        ) = Unit

        private inner class FakeEditor : SharedPreferences.Editor {
            private val updated = mutableMapOf<String, Any?>()
            private val removed = mutableSetOf<String>()
            private var clearRequested = false

            override fun putString(key: String?, value: String?): SharedPreferences.Editor {
                if (key != null) updated[key] = value
                return this
            }

            override fun putStringSet(key: String?, values: MutableSet<String>?): SharedPreferences.Editor {
                if (key != null) updated[key] = values
                return this
            }

            override fun putInt(key: String?, value: Int): SharedPreferences.Editor {
                if (key != null) updated[key] = value
                return this
            }

            override fun putLong(key: String?, value: Long): SharedPreferences.Editor {
                if (key != null) updated[key] = value
                return this
            }

            override fun putFloat(key: String?, value: Float): SharedPreferences.Editor {
                if (key != null) updated[key] = value
                return this
            }

            override fun putBoolean(key: String?, value: Boolean): SharedPreferences.Editor {
                if (key != null) updated[key] = value
                return this
            }

            override fun remove(key: String?): SharedPreferences.Editor {
                if (key != null) removed += key
                return this
            }

            override fun clear(): SharedPreferences.Editor {
                clearRequested = true
                return this
            }

            override fun commit(): Boolean {
                applyChanges()
                return true
            }

            override fun apply() = applyChanges()

            private fun applyChanges() {
                if (clearRequested) values.clear()
                removed.forEach { values.remove(it) }
                values.putAll(updated)
            }
        }
    }

    private companion object {
        const val DATE = "2026-12-10"
        const val PREVIOUS_DATE = "2026-12-09"
        const val FROM = "2025-12-10"
        const val EXP = "xmlout"
        const val SYNC_CALLS = 4
        const val USD = 840
        const val NETWORK_DELAY_MS = 50L
        const val CHECK_DELAY_MS = 20L
        const val INSERT_DELAY_MS = 20L
        val DEFAULT_FAVORITES = setOf(840, 978, 643)
    }
}
