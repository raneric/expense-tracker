package com.app.expensetracker.ui.common

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

/** Ariary with French number formatting, like the website: 12500.5 gives "12 500,5 Ar". */
fun formatAriary(amount: Double): String = "${formatFrench(amount, maxDecimals = 2)} Ar"

/** French number formatting too: 1.5 gives "1,5". */
fun formatQuantity(quantity: Double): String = formatFrench(quantity, maxDecimals = 3)

/** Short form for charts, like the website: 2500000 gives "2,5M Ar" and 1500 gives "1,5k Ar". */
fun formatAriaryCompact(amount: Double): String = when {
    amount >= 1_000_000 -> "${formatFrench(amount / 1_000_000, maxDecimals = 1)}M Ar"
    amount >= 1_000 -> "${formatFrench(amount / 1_000, maxDecimals = 1)}k Ar"
    else -> "${formatFrench(amount, maxDecimals = 1)} Ar"
}

// Rounds the decimals as written, like the website: 344.95 to 345, although
// the closest binary number is just under it.
private fun formatFrench(number: Double, maxDecimals: Int): String =
    NumberFormat.getNumberInstance(Locale.FRANCE).apply {
        maximumFractionDigits = maxDecimals
        roundingMode = RoundingMode.HALF_UP
    }.format(BigDecimal.valueOf(number))

/** Change in percent, like the website: from 200 to 250 gives "+25.00%". From 0 it counts as 100%. */
fun formatTrend(previous: Double, current: Double): String {
    val percent = when {
        previous != 0.0 -> (current - previous) / previous * 100
        current == 0.0 -> return "0.00%"
        else -> 100.0
    }
    val sign = if (percent >= 0) "+" else "-"
    return "$sign${BigDecimal(abs(percent)).setScale(2, RoundingMode.HALF_UP)}%"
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
private val MONTH_DAY = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH)
private val MONTH = DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH)

fun formatDay(date: LocalDate): String = DAY.format(date)

fun formatDay(date: Instant, zone: ZoneId = ZoneId.systemDefault()): String = formatDay(date.atZone(zone).toLocalDate())

fun formatShortDay(date: LocalDate): String = SHORT_DAY.format(date)

/** The week starting on [monday], like the website: "Dec 7 – 13", or "Dec 28 – Jan 3" across months. */
fun formatWeek(monday: LocalDate): String {
    val sunday = monday.plusDays(6)
    val end = if (sunday.month == monday.month) sunday.dayOfMonth.toString() else MONTH_DAY.format(sunday)
    return "${MONTH_DAY.format(monday)} – $end"
}

fun formatMonth(date: Instant, zone: ZoneId = ZoneId.systemDefault()): String = MONTH.format(date.atZone(zone))

fun formatMonth(date: LocalDate): String = MONTH.format(date)

private val AMOUNT = Regex("\\d{1,15}(\\.\\d*)?")
