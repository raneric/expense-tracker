package com.app.expensetracker

import com.app.expensetracker.model.Withdrawal
import com.app.expensetracker.model.WithdrawalDetail
import java.time.Clock
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

/** Same time zone as the website's tests (UTC+3). */
val MADAGASCAR: ZoneId = ZoneId.of("Indian/Antananarivo")

fun at(dateTime: String): Instant = LocalDateTime.parse(dateTime).atZone(MADAGASCAR).toInstant()

fun clockAt(dateTime: String): Clock = Clock.fixed(at(dateTime), MADAGASCAR)

fun withdrawal(
    id: String? = "w1",
    reasons: List<String> = listOf("Food"),
    date: Instant = at("2026-12-10T08:30"),
    amount: Double = 25_000.0,
    location: String = "Market",
    isForecast: Boolean = false,
    comments: String = "",
    details: List<WithdrawalDetail> = emptyList(),
    isPending: Boolean = false,
) = Withdrawal(id, reasons, date, amount, location, isForecast, comments, details, isPending)
