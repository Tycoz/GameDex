package com.example.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs

/**
 * Shared French currency formatting utility using non-breaking space thousands separators
 * and French decimal commas (e.g., `7 710,40 €`, `+5 468,40 €`, `-120,00 €`).
 */
object CurrencyFormatUtil {

    private const val NBSP = '\u00A0'

    private fun createFrenchSymbols(): DecimalFormatSymbols =
        DecimalFormatSymbols(Locale.FRANCE).apply {
            groupingSeparator = NBSP
            decimalSeparator = ','
        }

    private fun createTwoDecimalFormatter(): DecimalFormat =
        DecimalFormat("#,##0.00", createFrenchSymbols()).apply {
            isGroupingUsed = true
        }

    private fun createWholeNumberFormatter(): DecimalFormat =
        DecimalFormat("#,##0", createFrenchSymbols()).apply {
            isGroupingUsed = true
        }

    /**
     * Formats an amount in euros with French thousands grouping and two decimals
     * (e.g. `7 710,40 €`).
     */
    fun formatEuro(amount: Double): String {
        val safe = sanitizeAmount(amount)
        return "${createTwoDecimalFormatter().format(safe)}${NBSP}€"
    }

    /**
     * Formats a signed delta in euros with explicit `+` / `-` sign, French thousands grouping,
     * and two decimals (e.g. `+5 468,40 €`, `-120,50 €`).
     */
    fun formatSignedEuro(amount: Double): String {
        val safe = sanitizeAmount(amount)
        val sign = if (safe >= 0.0) "+" else "-"
        return "$sign${createTwoDecimalFormatter().format(abs(safe))}${NBSP}€"
    }

    /**
     * Formats a rounded whole-euro amount with French thousands grouping (e.g. `7 500 €`).
     */
    fun formatEuroWhole(amount: Double): String {
        val safe = sanitizeAmount(amount)
        return "${createWholeNumberFormatter().format(safe)}${NBSP}€"
    }

    /**
     * Formats a signed whole-euro delta with French thousands grouping (e.g. `+5 468 €`).
     */
    fun formatSignedEuroWhole(amount: Double): String {
        val safe = sanitizeAmount(amount)
        val sign = if (safe >= 0.0) "+" else "-"
        return "$sign${createWholeNumberFormatter().format(abs(safe))}${NBSP}€"
    }

    private fun sanitizeAmount(value: Double): Double {
        if (!value.isFinite() || abs(value) < 0.0005) return 0.0
        return value
    }
}
