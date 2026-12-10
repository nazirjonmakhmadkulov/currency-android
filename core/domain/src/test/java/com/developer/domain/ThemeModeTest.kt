package com.developer.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class ThemeModeTest {

    @Test
    fun fromValueIsCaseInsensitive() {
        assertEquals(ThemeMode.DARK, ThemeMode.fromValue("dark"))
        assertEquals(ThemeMode.DARK, ThemeMode.fromValue("DARK"))
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromValue("Light"))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromValue("system"))
    }

    @Test
    fun unknownOrNullValueFallsBackToSystem() {
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromValue(null))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromValue(""))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromValue("BLUE"))
    }
}
