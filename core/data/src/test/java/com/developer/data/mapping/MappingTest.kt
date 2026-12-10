package com.developer.data.mapping

import com.developer.database.entities.CurrencyEntity
import com.developer.database.entities.HistoryEntity
import com.developer.domain.model.Currency
import com.developer.network.model.CurrencyDto
import com.developer.network.model.HistoryDto
import org.junit.Assert.assertEquals
import org.junit.Test

class MappingTest {

    @Test
    fun currencyDtoMapsToEntity() {
        val entity = currencyDto.toEntity()

        assertEquals(valId, entity.valId)
        assertEquals("USD", entity.charCode)
        assertEquals(1, entity.nominal)
        assertEquals("Доллар США", entity.name)
        assertEquals("9.2912", entity.value)
        assertEquals("", entity.dates)
        assertEquals(0, entity.favoritesValute)
        assertEquals(0, entity.favoritesConverter)
    }

    @Test
    fun currencyDtoMapsToModel() {
        val model = currencyDto.toModel()

        assertEquals(valId, model.valId)
        assertEquals("USD", model.charCode)
        assertEquals("9.2912", model.value)
        assertEquals("", model.dates)
        assertEquals(0, model.favorite)
        assertEquals(0, model.converter)
    }

    @Test
    fun currencyEntityMapsToModelKeepingState() {
        val entity = CurrencyEntity(
            id = 7,
            valId = valId,
            charCode = "USD",
            nominal = 1,
            name = "Доллар США",
            value = "9.2912",
            dates = "10.12.2026",
            favoritesValute = 1,
            favoritesConverter = 1
        )

        val model = entity.toModel()

        assertEquals(7, model.id)
        assertEquals(valId, model.valId)
        assertEquals("10.12.2026", model.dates)
        assertEquals(1, model.favorite)
        assertEquals(1, model.converter)
        assertEquals("9.2912", model.value2)
    }

    @Test
    fun currencyModelMapsBackToEntity() {
        val model = Currency(
            id = 7,
            valId = valId,
            charCode = "USD",
            nominal = 1,
            name = "Доллар США",
            value = "9.2912",
            dates = "10.12.2026",
            favorite = 1,
            converter = 1
        )

        val entity = model.toEntity()

        assertEquals(7, entity.id)
        assertEquals(valId, entity.valId)
        assertEquals("10.12.2026", entity.dates)
        assertEquals(1, entity.favoritesValute)
        assertEquals(1, entity.favoritesConverter)
    }

    @Test
    fun historyDtoMapsToEntity() {
        val entity = historyDto.toEntity()

        assertEquals("10.12.2026", entity.dates)
        assertEquals(valId, entity.valId)
        assertEquals("USD", entity.charCode)
        assertEquals(1, entity.nominal)
        assertEquals("9.2912", entity.value)
    }

    @Test
    fun historyEntityMapsToModel() {
        val entity = HistoryEntity(
            id = "history-id",
            dates = "2026-12-10",
            valId = valId,
            charCode = "USD",
            nominal = 1,
            value = "9.2912"
        )

        val model = entity.toModel()

        assertEquals("history-id", model.id)
        assertEquals("2026-12-10", model.dates)
        assertEquals(valId, model.valId)
        assertEquals("9.2912", model.value)
    }

    private val currencyDto = CurrencyDto(
        valId = valId,
        charCode = "USD",
        nominal = 1,
        name = "Доллар США",
        value = "9.2912"
    )

    private val historyDto = HistoryDto(
        dates = "10.12.2026",
        valId = valId,
        charCode = "USD",
        nominal = 1,
        value = "9.2912"
    )

    private companion object {
        const val valId = 840
    }
}
