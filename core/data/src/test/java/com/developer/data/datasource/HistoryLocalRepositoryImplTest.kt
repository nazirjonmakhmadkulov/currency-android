package com.developer.data.datasource

import com.developer.database.dao.HistoryDao
import com.developer.database.entities.HistoryEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class HistoryLocalRepositoryImplTest {

    private val dao = FakeHistoryDao()
    private val repository = HistoryLocalRepositoryImpl(dao)

    @Test
    fun getLocalHistoriesPassesArgumentsAndMapsEntities() = runTest {
        dao.histories = listOf(
            HistoryEntity(id = "1", dates = "2026-12-10", valId = VAL_ID, charCode = "USD", nominal = 1, value = "9.2"),
            HistoryEntity(id = "2", dates = "2026-12-09", valId = VAL_ID, charCode = "USD", nominal = 1, value = "9.1")
        )

        val result = repository.getLocalHistories(VAL_ID, DAYS).first()

        assertEquals(VAL_ID to DAYS, dao.requested)
        assertEquals(listOf("2026-12-10", "2026-12-09"), result.map { it.dates })
        assertEquals("9.2", result.first().value)
    }

    @Test
    fun emptyHistoryReturnsEmptyList() = runTest {
        val result = repository.getLocalHistories(VAL_ID, DAYS).first()

        assertEquals(emptyList<Any>(), result)
    }

    @Test
    fun deleteLocalHistoryDelegatesToDao() = runTest {
        repository.deleteLocalHistory()

        assertEquals(listOf(0), dao.deletedIds)
    }

    @Test
    fun deleteLocalHistoriesClearsTable() = runTest {
        repository.deleteLocalHistories()

        assertEquals(1, dao.clearCalls)
    }

    private class FakeHistoryDao : HistoryDao {
        var histories: List<HistoryEntity> = emptyList()
        var requested: Pair<Int, Int>? = null
        val deletedIds = mutableListOf<Int>()
        var clearCalls = 0

        override fun getHistories(valId: Int, limit: Int): Flow<List<HistoryEntity>> {
            requested = valId to limit
            return flowOf(histories)
        }

        override suspend fun isCurrencyExist(dates: String, id: Int): Boolean = false

        override suspend fun insertHistory(history: HistoryEntity) = Unit

        override suspend fun updateHistory(history: HistoryEntity) = Unit

        override suspend fun deleteHistory(id: Int) {
            deletedIds += id
        }

        override suspend fun deleteHistories() {
            clearCalls++
        }
    }

    private companion object {
        const val VAL_ID = 840
        const val DAYS = 7
    }
}
