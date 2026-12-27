package com.app.expensetracker.ui.common

import java.math.RoundingMode
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Ariary with French number formatting, like the website: 12500.5 gives "12 500,5 Ar". */
fun formatAriary(amount: Double): String {
    val format = NumberFormat.getNumberInstance(Locale.FRANCE).apply {
        maximumFractionDigits = 2
        roundingMode = RoundingMode.HALF_UP
    }
    return "${format.format(amount)} Ar"
}

/** Reads an amount typed with a comma or a dot. Null when it isn't a number of 0 or more. */
fun parseAmount(text: String): Double? {
    val cleaned = text.filterNot { it.isWhitespace() }.replace(',', '.')
    return cleaned.takeIf { AMOUNT.matches(it) }?.toDouble()
}

/** The text to put in an amount field: "2500", or "2500.5" with decimals. */
fun amountToInput(amount: Double): String = amount.toBigDecimal().stripTrailingZeros().toPlainString()

// The app is in English, so dates are too, whatever the phone's language.
private val DAY = DateTimeFormatter.ofPattern("EEE d MMM yyyy", Locale.ENGLISH)
private val SHORT_DAY = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)

fun formatDay(date: LocalDate): String = DAY.format(date)

fun formatDay(date: Instant, zone: ZoneId = ZoneId.systemDefault()): String = formatDay(date.atZone(zone).toLocalDate())

fun formatShortDay(date: LocalDate): String = SHORT_DAY.format(date)

private val AMOUNT = Regex("\\d{1,15}(\\.\\d*)?")
