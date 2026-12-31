package com.example.util

import com.example.data.model.HistoryRange
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object CurrencyFormatter {
    private val germanLocale = Locale.GERMANY
    private val germanSymbols = DecimalFormatSymbols(germanLocale).apply {
        groupingSeparator = '.'
        decimalSeparator = ','
    }

    /**
     * Converts raw canonical numeric input (using '.' for decimal) into
     * German formatted display text while preserving trailing comma or decimal zeros.
     */
    fun formatEditableInput(raw: String): String {
        if (raw.isEmpty()) return "0"
        val parts = raw.split(".")
        val intPart = parts[0].ifEmpty { "0" }
        val formattedInt = formatIntegerGrouping(intPart)
        return if (parts.size > 1) {
            "$formattedInt,${parts[1]}"
        } else {
            formattedInt
        }
    }

    private fun formatIntegerGrouping(digits: String): String {
        val clean = digits.trimStart('0').ifEmpty { "0" }
        val sb = StringBuilder()
        var count = 0
        for (i in clean.length - 1 downTo 0) {
            if (count > 0 && count % 3 == 0) {
                sb.append('.')
            }
            sb.append(clean[i])
            count++
        }
        return sb.reverse().toString()
    }

    /**
     * Formats a converted numeric value cleanly for German locale.
     */
    fun formatConvertedAmount(value: Double, isHighMagnitude: Boolean): String {
        if (value.isNaN() || value.isInfinite()) return "0,00"
        val absVal = abs(value)
        val pattern = when {
            absVal == 0.0 -> "0,00"
            isHighMagnitude && absVal >= 100.0 -> "#,##0"
            absVal >= 1000.0 -> "#,##0.00"
            absVal >= 1.0 -> "#,##0.00"
            absVal >= 0.01 -> "#,##0.000"
            else -> "#,##0.0000"
        }
        return if (pattern == "0,00") {
            if (isHighMagnitude) "0" else "0,00"
        } else {
            DecimalFormat(pattern, germanSymbols).format(value)
        }
    }

    /**
     * Formats a unit exchange rate (e.g. 1 EUR = 27.609 VND or 1 EUR = 1,0870 USD).
     */
    fun formatUnitRate(rate: Double): String {
        if (rate.isNaN() || rate.isInfinite() || rate <= 0.0) return "—"
        val pattern = when {
            rate >= 1000.0 -> "#,##0"
            rate >= 10.0 -> "#,##0.00"
            rate >= 0.1 -> "#,##0.0000"
            rate >= 0.001 -> "#,##0.00000"
            else -> "#,##0.000000"
        }
        return DecimalFormat(pattern, germanSymbols).format(rate)
    }

    /**
     * Picks an intuitive base unit (1, 100, or 1000) so high-magnitude currencies
     * display meaningfully (e.g., "1.000 VND = 0,036 EUR" instead of "1 VND = 0,000036 EUR").
     */
    fun smartBaseUnit(unitRate: Double): Int {
        if (unitRate <= 0.0 || unitRate.isNaN() || unitRate.isInfinite()) return 1
        return when {
            unitRate < 0.005 -> 1000
            unitRate < 0.02 -> 100
            else -> 1
        }
    }

    /**
     * Formats a compact rate equality such as "1 EUR = 1,09 USD" or "1.000 VND = 0,036 EUR".
     */
    fun formatSmartPairEquality(
        fromCode: String,
        toCode: String,
        unitRate: Double
    ): String {
        if (unitRate <= 0.0 || unitRate.isNaN() || unitRate.isInfinite()) {
            return "1 $fromCode = — $toCode"
        }
        val baseUnit = smartBaseUnit(unitRate)
        val scaledResult = unitRate * baseUnit
        val baseText = DecimalFormat("#,##0", germanSymbols).format(baseUnit)
        val valuePattern = when {
            scaledResult >= 1000.0 -> "#,##0"
            scaledResult >= 10.0 -> "#,##0.0"
            scaledResult >= 0.1 -> "#,##0.00"
            else -> "#,##0.000"
        }
        val valueText = DecimalFormat(valuePattern, germanSymbols).format(scaledResult)
        return "$baseText $fromCode = $valueText $toCode"
    }

    fun formatPercentChange(changePercent: Double): String {
        if (changePercent.isNaN() || changePercent.isInfinite()) return "0,00 %"
        val prefix = if (changePercent > 0.0) "+" else ""
        return "$prefix${DecimalFormat("0.00", germanSymbols).format(changePercent)} %"
    }

    fun formatHistoryDateLabel(dateIso: String, range: HistoryRange): String {
        if (dateIso == "Aktuell") return "Aktuell"
        return runCatching {
            val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val parsed = parser.parse(dateIso) ?: return dateIso
            val pattern = when (range) {
                HistoryRange.ONE_DAY, HistoryRange.ONE_WEEK, HistoryRange.ONE_MONTH -> "dd.MM."
                HistoryRange.SIX_MONTHS, HistoryRange.FORECAST -> "MMM yy"
                HistoryRange.LONG_TERM -> "MM/yyyy"
            }
            SimpleDateFormat(pattern, germanLocale).format(parsed)
        }.getOrDefault(dateIso)
    }

    fun formatHistoryDateFull(dateIso: String): String {
        if (dateIso == "Aktuell") return "Aktueller Kurs"
        return runCatching {
            val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val parsed = parser.parse(dateIso) ?: return dateIso
            SimpleDateFormat("dd.MM.yyyy", germanLocale).format(parsed)
        }.getOrDefault(dateIso)
    }

    fun formatTimestamp(millis: Long): String {
        if (millis <= 0L) return ""
        val sdf = SimpleDateFormat("dd.MM.yyyy, HH:mm 'Uhr'", germanLocale)
        return sdf.format(Date(millis))
    }

    fun formatShortTime(millis: Long): String {
        if (millis <= 0L) return ""
        val sdf = SimpleDateFormat("HH:mm 'Uhr'", germanLocale)
        return sdf.format(Date(millis))
    }
}
