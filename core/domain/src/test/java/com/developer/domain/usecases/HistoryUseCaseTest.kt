package com.developer.domain.usecases

import com.developer.domain.model.Currency
import com.developer.domain.model.History
import com.developer.domain.repository.CurrencyRemoteRepository
import com.developer.domain.repository.HistoryLocalRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class HistoryUseCaseTest {

    private val history = History(
        id = "id",
        dates = "2026-12-10",
        valId = 840,
        charCode = "USD",
        nominal = 1,
        value = "9.2912"
    )

    private val localRepository = FakeHistoryLocalRepository(listOf(history))
    private val remoteRepository = FakeCurrencyRemoteRepository()
    private val useCase = HistoryUseCase(localRepository, remoteRepository)

    @Test
    fun getRemoteHistoriesPassesAllParameters() = runTest {
        useCase.getRemoteHistories(DATE_FROM, DATE_TO, VAL_ID, CHAR_CODE, EXP)

        assertEquals(
            HistoryRequest(DATE_FROM, DATE_TO, VAL_ID, CHAR_CODE, EXP),
            remoteRepository.historyRequest
        )
    }

    @Test
    fun getLocalHistoriesPassesValIdAndLimit() = runTest {
        val result = useCase.getLocalHistories(VAL_ID, DAYS).first()

        assertEquals(listOf(history), result)
        assertEquals(VAL_ID to DAYS, localRepository.requested)
    }

    private class FakeHistoryLocalRepository(
        private val histories: List<History>
    ) : HistoryLocalRepository {
        var requested: Pair<Int, Int>? = null

        override fun getLocalHistories(valId: Int, day: Int): Flow<List<History>> {
            requested = valId to day
            return flowOf(histories)
        }

        override suspend fun deleteLocalHistory() = Unit

        override suspend fun deleteLocalHistories() = Unit
    }

    private class FakeCurrencyRemoteRepository : CurrencyRemoteRepository {
        var historyRequest: HistoryRequest? = null

        override suspend fun getCurrencies(date: String, exp: String): List<Currency> = emptyList()

        override suspend fun getHistories(d1: String, d2: String, cn: Int, cs: String, exp: String) {
            historyRequest = HistoryRequest(d1, d2, cn, cs, exp)
        }
    }

    private data class HistoryRequest(
        val d1: String,
        val d2: String,
        val cn: Int,
        val cs: String,
        val exp: String
    )

    private companion object {
        const val DATE_FROM = "2025-12-10"
        const val DATE_TO = "2026-12-10"
        const val VAL_ID = 840
        const val CHAR_CODE = "USD"
        const val EXP = "xmlout"
        const val DAYS = 7
    }
}
