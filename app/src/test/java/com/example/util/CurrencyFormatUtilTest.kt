package com.example.util

import org.junit.Assert.assertEquals
import org.junit.Test

class CurrencyFormatUtilTest {

    @Test
    fun formatEuro_usesFrenchNonBreakingSpaceGroupingAndTwoDecimals() {
        assertEquals("7\u00A0710,40\u00A0€", CurrencyFormatUtil.formatEuro(7710.40))
        assertEquals("2\u00A0242,00\u00A0€", CurrencyFormatUtil.formatEuro(2242.0))
        assertEquals("0,00\u00A0€", CurrencyFormatUtil.formatEuro(0.0))
        assertEquals("0,00\u00A0€", CurrencyFormatUtil.formatEuro(Double.NaN))
    }

    @Test
    fun formatSignedEuro_includesExplicitSignAndFrenchGrouping() {
        assertEquals("+5\u00A0468,40\u00A0€", CurrencyFormatUtil.formatSignedEuro(5468.40))
        assertEquals("-1\u00A0250,75\u00A0€", CurrencyFormatUtil.formatSignedEuro(-1250.75))
        assertEquals("+0,00\u00A0€", CurrencyFormatUtil.formatSignedEuro(-0.0001))
    }

    @Test
    fun formatEuroWhole_usesFrenchNonBreakingSpaceGroupingWithoutDecimals() {
        assertEquals("7\u00A0500\u00A0€", CurrencyFormatUtil.formatEuroWhole(7500.0))
        assertEquals("10\u00A0000\u00A0€", CurrencyFormatUtil.formatEuroWhole(10000.0))
        assertEquals("85\u00A0€", CurrencyFormatUtil.formatEuroWhole(85.2))
    }

    @Test
    fun formatSignedEuroWhole_includesExplicitSignWithoutDecimals() {
        assertEquals("+1\u00A0250\u00A0€", CurrencyFormatUtil.formatSignedEuroWhole(1250.0))
        assertEquals("-340\u00A0€", CurrencyFormatUtil.formatSignedEuroWhole(-340.0))
    }
}
