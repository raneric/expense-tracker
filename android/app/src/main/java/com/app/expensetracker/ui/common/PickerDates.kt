package com.app.expensetracker.ui.common

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

// Material date pickers describe a day as midnight UTC, whatever the phone's time zone.
fun LocalDate.toPickerMillis(): Long = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

fun Long.toLocalDate(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()
