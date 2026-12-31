package com.shadowsiul.alarm.alarm

import com.shadowsiul.alarm.data.AlarmEntity
import com.shadowsiul.alarm.holiday.UsFederalHolidays
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZonedDateTime

object AlarmTimes {

    /** Four weeks, so a once-a-week alarm still finds its next day after two holidays in a row. */
    private const val DAYS_AHEAD = 29

    fun nextTrigger(alarm: AlarmEntity, from: ZonedDateTime = ZonedDateTime.now()): ZonedDateTime? {
        if (!alarm.enabled) return null
        var start = from
        if (alarm.skipAfterMillis > 0) {
            val skipFrom = Instant.ofEpochMilli(alarm.skipAfterMillis).atZone(from.zone)
            if (!skipFrom.isBefore(start)) {
                start = skipFrom
            }
        }
        var candidate = start.withHour(alarm.hour).withMinute(alarm.minute).withSecond(0).withNano(0)
        if (!candidate.isAfter(start)) {
            candidate = candidate.plusDays(1)
        }
        repeat(DAYS_AHEAD) {
            val date = candidate.toLocalDate()
            val matchesRepeat = alarm.repeatDays == 0 || alarm.repeatsOnJavaDay(candidate.dayOfWeek)
            if (matchesRepeat && (alarm.ringOnHolidays || !UsFederalHolidays.isHoliday(date))) {
                return candidate
            }
            candidate = candidate.plusDays(1)
                .withHour(alarm.hour)
                .withMinute(alarm.minute)
                .withSecond(0)
                .withNano(0)
        }
        return null
    }

    fun nextFire(alarm: AlarmEntity, from: ZonedDateTime = ZonedDateTime.now()): ZonedDateTime? {
        val regular = nextTrigger(alarm, from)
        val snooze = alarm.snoozeUntilMillis.takeIf { it > from.toInstant().toEpochMilli() }
            ?.let { Instant.ofEpochMilli(it).atZone(from.zone) }
        return listOfNotNull(regular, snooze).minOrNull()
    }

    fun nextAmong(alarms: List<AlarmEntity>, from: ZonedDateTime = ZonedDateTime.now()): Pair<AlarmEntity, ZonedDateTime>? {
        return alarms.mapNotNull { alarm ->
            nextFire(alarm, from)?.let { alarm to it }
        }.minByOrNull { it.second }
    }
}

/** java.time counts Monday = 1 to Sunday = 7. Calendar counts Sunday = 1 to Saturday = 7. */
private fun AlarmEntity.repeatsOnJavaDay(dayOfWeek: DayOfWeek): Boolean =
    repeatsOn(dayOfWeek.value % 7 + 1)
