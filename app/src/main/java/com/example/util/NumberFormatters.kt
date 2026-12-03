package com.example.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object NumberFormatters {
    private val spanishSymbols = DecimalFormatSymbols(Locale.forLanguageTag("es-ES")).apply {
        decimalSeparator = ','
        groupingSeparator = '.'
    }

    private val currencyFormat = DecimalFormat("#,##0.00", spanishSymbols)
    private val dieTwoDecimalFormat = DecimalFormat("0.00", spanishSymbols)
    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    fun formatCurrency(value: Double): String = currencyFormat.format(value)

    fun formatSignedDelta(value: Double): String {
        val formatted = currencyFormat.format(abs(value))
        return when {
            value > 0.0001 -> "+$formatted"
            value < -0.0001 -> "-$formatted"
            else -> "0,00"
        }
    }

    fun formatSignedPercent(value: Double): String {
        val formatted = currencyFormat.format(abs(value))
        return when {
            value > 0.0001 -> "+$formatted%"
            value < -0.0001 -> "-$formatted%"
            else -> "0,00%"
        }
    }

    fun formatDieFace(value: Double): String {
        val formatted = dieTwoDecimalFormat.format(abs(value))
        return when {
            value > 0.0001 -> "+$formatted"
            value < -0.0001 -> "-$formatted"
            else -> "0,00"
        }
    }

    fun formatEditableDecimal(value: Double): String {
        val formatted = dieTwoDecimalFormat.format(abs(value))
        return if (value < -0.0001) "-$formatted" else formatted
    }

    fun formatEditableOneDecimal(value: Double): String {
        val oneDec = DecimalFormat("0.0", spanishSymbols)
        val formatted = oneDec.format(abs(value))
        return if (value < -0.05) "-$formatted" else formatted
    }

    fun formatRatePercent(value: Double): String {
        val oneDec = DecimalFormat("0.0", spanishSymbols)
        val formatted = oneDec.format(abs(value))
        return when {
            value > 0.05 -> "+$formatted%"
            value < -0.05 -> "-$formatted%"
            else -> "0,0%"
        }
    }

    fun parseDecimalInput(raw: String): Double? {
        val normalized = raw.trim()
            .replace(" ", "")
            .replace(',', '.')
        if (normalized.isEmpty() || normalized == "-" || normalized == "+" || normalized == ".") {
            return null
        }
        return normalized.toDoubleOrNull()?.takeIf { it.isFinite() }
    }

    fun currentTimestamp(): String = timeFormat.format(Date())
}
