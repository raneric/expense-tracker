package com.app.expensetracker.model

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** Where a bottle is in its life. There is one [Current] and one [Previous] bottle at most. */
enum class GasStage { Current, Previous, Done }

data class GasBottle(
    /** Null until it has been saved. */
    val id: String?,
    val start: Instant,
    /** Null while the bottle is in use. */
    val end: Instant?,
    /** How long it lasted. 0 while the bottle is in use. */
    val totalDays: Int,
    val stage: GasStage,
    val price: Double,
    /** Saved on this phone but not confirmed by the server yet. */
    val isPending: Boolean = false,
)

data class GasStatus(
    val current: GasBottle?,
    val previous: GasBottle?,
    /** Whole days since the current bottle was started. */
    val daysInUse: Int,
    /** When the current bottle runs out if it lasts as long as the previous one. Null without a previous one. */
    val runsOutOn: LocalDate?,
    /** Every day a bottle was started. */
    val startDays: Set<LocalDate>,
    val isPending: Boolean,
) {
    val isOverForecast = runsOutOn != null && previous != null && daysInUse > previous.totalDays
}

/** Same rules as the website (`generateGasStatusInfo` and `generateGasEventData`). */
fun gasStatus(bottles: List<GasBottle>, now: Instant, zone: ZoneId): GasStatus {
    val current = bottles.lastOrNull { it.stage == GasStage.Current }
    val previous = bottles.lastOrNull { it.stage == GasStage.Previous }
    return GasStatus(
        current = current,
        previous = previous,
        daysInUse = current?.let { daysBetween(it.start, now, zone) } ?: 0,
        runsOutOn = if (current != null && previous != null && previous.totalDays > 0) {
            current.start.atZone(zone).toLocalDate().plusDays(previous.totalDays.toLong())
        } else {
            null
        },
        startDays = bottles.mapTo(mutableSetOf()) { it.start.atZone(zone).toLocalDate() },
        isPending = bottles.any { it.isPending },
    )
}

/** A reminder that was shown for a bottle, [daysBefore] its forecast. */
data class SentReminder(val bottleId: String, val daysBefore: Int)

/**
 * The reminder to show today, or null. Each one is for a single time per
 * bottle, and the 14-day one is skipped once the 7-day one is due.
 */
fun GasStatus.reminderDue(today: LocalDate, lastSent: SentReminder?): SentReminder? {
    val bottleId = current?.id ?: return null
    val daysLeft = ChronoUnit.DAYS.between(today, runsOutOn ?: return null)
    val daysBefore = REMINDER_DAYS.firstOrNull { daysLeft <= it } ?: return null
    val wasSent = lastSent != null && lastSent.bottleId == bottleId && lastSent.daysBefore <= daysBefore
    return if (wasSent) null else SentReminder(bottleId, daysBefore)
}

/** Smallest first. */
private val REMINDER_DAYS = listOf(7, 14)

/** The records to save together when a new bottle is started. */
data class GasChange(
    val started: GasBottle,
    /** The bottle that was in use, now the previous one. */
    val finished: GasBottle?,
    /** The bottle that was the previous one, now archived. */
    val archived: GasBottle?,
)

/** Same rules as the website (`useGasEventSubmit`). */
fun GasStatus.startBottle(start: Instant, price: Double, zone: ZoneId) = GasChange(
    started = GasBottle(id = null, start = start, end = null, totalDays = 0, stage = GasStage.Current, price = price),
    finished = current?.copy(
        end = start,
        totalDays = daysBetween(current.start, start, zone),
        stage = GasStage.Previous,
    ),
    archived = previous?.copy(stage = GasStage.Done),
)

private fun daysBetween(from: Instant, to: Instant, zone: ZoneId): Int =
    ChronoUnit.DAYS.between(from.atZone(zone), to.atZone(zone)).toInt()
