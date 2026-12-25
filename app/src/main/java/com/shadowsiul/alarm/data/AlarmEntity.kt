package com.shadowsiul.alarm.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "alarms")
data class AlarmEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val hour: Int,
    val minute: Int,
    val label: String = "",
    val enabled: Boolean = true,
    /** Bitmask of Calendar.SUNDAY (1) through Calendar.SATURDAY (64). Zero means one-time. */
    val repeatDays: Int = 0,
    val soundUri: String? = null,
    val soundName: String = "Default",
    val vibrate: Boolean = true,
    val ringOnHolidays: Boolean = false,
    /** Next trigger must be after this instant. Used to skip the upcoming occurrence. */
    val skipAfterMillis: Long = 0,
    /** If in the future, this alarm should fire at this time (snooze). */
    val snoozeUntilMillis: Long = 0,
    /** Minutes to ring before auto-dismiss. Zero means keep ringing until dismissed. */
    val autoDismissMinutes: Int = 0,
    /** Minutes to snooze when Snooze is tapped. */
    val snoozeMinutes: Int = 10,
    /** How many times this occurrence has already been snoozed. */
    val snoozeCount: Int = 0,
) {
    fun repeatsOn(calendarDay: Int): Boolean = repeatDays and dayBit(calendarDay) != 0
}

fun dayBit(calendarDay: Int): Int = 1 shl (calendarDay - 1)

val AlarmEntity.timeText: String get() = "%02d:%02d".format(hour, minute)

/** Snooze is offered as 5, 10 or 15 minutes. Anything else becomes 10. */
fun validSnoozeMinutes(minutes: Int): Int = if (minutes == 5 || minutes == 15) minutes else 10
