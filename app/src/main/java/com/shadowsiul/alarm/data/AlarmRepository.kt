package com.shadowsiul.alarm.data

import android.content.Context
import com.shadowsiul.alarm.alarm.AlarmNotifications
import com.shadowsiul.alarm.alarm.AlarmScheduler
import com.shadowsiul.alarm.alarm.AlarmTimes
import com.shadowsiul.alarm.holiday.UsFederalHolidays
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.LocalDate

class AlarmRepository(context: Context) {
    private val appContext = context.applicationContext
    private val dao = AlarmDatabase.get(appContext).alarmDao()
    private val scheduler = AlarmScheduler(appContext)

    fun observeAlarms(): Flow<List<AlarmEntity>> = dao.observeAll()

    suspend fun getAlarm(id: Long): AlarmEntity? = dao.getById(id)

    suspend fun save(alarm: AlarmEntity): Long {
        val cleared = alarm.copy(skipAfterMillis = 0, snoozeUntilMillis = 0, snoozeCount = 0)
        val id = dao.upsert(cleared)
        val stored = if (cleared.id == 0L) cleared.copy(id = id) else cleared.copy(id = cleared.id)
        scheduler.schedule(stored)
        scheduler.scheduleHolidayRefresh()
        AlarmPreferences.clearDismissedUpcoming(appContext)
        afterChange()
        return stored.id
    }

    suspend fun setEnabled(alarm: AlarmEntity, enabled: Boolean) {
        setEnabled(alarm.id, enabled)
    }

    suspend fun setEnabled(id: Long, enabled: Boolean) {
        val alarm = dao.getById(id) ?: return
        val updated = alarm.copy(
            enabled = enabled,
            skipAfterMillis = if (enabled) 0 else alarm.skipAfterMillis,
            snoozeUntilMillis = 0,
            snoozeCount = if (enabled) 0 else alarm.snoozeCount,
        )
        dao.update(updated)
        if (enabled) {
            AlarmPreferences.clearDismissedUpcoming(appContext)
            scheduler.schedule(updated)
        } else {
            scheduler.cancel(updated.id)
        }
        afterChange()
    }

    suspend fun delete(alarm: AlarmEntity) {
        dao.delete(alarm)
        scheduler.cancel(alarm.id)
        afterChange()
    }

    suspend fun rescheduleAll() = withContext(Dispatchers.IO) {
        scheduler.scheduleHolidayRefresh()
        dao.getAll().forEach { alarm ->
            if (alarm.enabled) scheduler.schedule(alarm) else scheduler.cancel(alarm.id)
        }
        refreshUpcoming(saveBackup())
    }

    suspend fun disableOneShot(id: Long) {
        val alarm = dao.getById(id) ?: return
        if (alarm.repeatDays == 0) {
            dao.update(alarm.copy(enabled = false, snoozeUntilMillis = 0, snoozeCount = 0))
            scheduler.cancel(id)
        } else {
            val updated = alarm.copy(snoozeUntilMillis = 0, snoozeCount = 0)
            if (updated != alarm) dao.update(updated)
            scheduler.schedule(updated)
        }
        AlarmPreferences.setDismissedUpcoming(appContext, id)
        AlarmNotifications.cancelUpcoming(appContext)
        afterChange()
    }

    suspend fun skipNext(id: Long) {
        val alarm = dao.getById(id) ?: return
        if (!alarm.enabled) {
            refreshUpcomingNotification()
            return
        }
        val now = System.currentTimeMillis()
        val next = AlarmTimes.nextFire(alarm) ?: run {
            afterChange()
            return
        }
        val nextMillis = next.toInstant().toEpochMilli()
        val updated = if (alarm.snoozeUntilMillis > now && nextMillis == alarm.snoozeUntilMillis) {
            alarm.copy(snoozeUntilMillis = 0, snoozeCount = 0)
        } else if (alarm.repeatDays == 0) {
            alarm.copy(enabled = false, snoozeUntilMillis = 0, snoozeCount = 0)
        } else {
            alarm.copy(skipAfterMillis = nextMillis, snoozeUntilMillis = 0, snoozeCount = 0)
        }
        dao.update(updated)
        if (updated.enabled) scheduler.schedule(updated) else scheduler.cancel(id)
        AlarmPreferences.setDismissedUpcoming(appContext, id)
        AlarmNotifications.cancelUpcoming(appContext)
        afterChange()
    }

    suspend fun setSnooze(id: Long, atMillis: Long) {
        val alarm = dao.getById(id) ?: return
        val updated = alarm.copy(snoozeUntilMillis = atMillis, snoozeCount = alarm.snoozeCount + 1)
        dao.update(updated)
        scheduler.schedule(updated)
        afterChange()
    }

    suspend fun onFired(id: Long): AlarmEntity? {
        val alarm = dao.getById(id) ?: return null
        if (!alarm.enabled) return null
        if (UsFederalHolidays.isHoliday(LocalDate.now()) && !alarm.ringOnHolidays) {
            rescheduleAll()
            return null
        }
        val isSnoozeFire = alarm.snoozeUntilMillis > 0
        val cleared = alarm.copy(
            snoozeUntilMillis = 0,
            snoozeCount = if (isSnoozeFire) alarm.snoozeCount else 0,
        )
        if (cleared != alarm) dao.update(cleared)
        scheduler.schedule(cleared)
        return cleared
    }

    suspend fun restoreFromBackupIfEmpty() = withContext(Dispatchers.IO) {
        if (dao.getAll().isNotEmpty()) return@withContext
        val restored = AlarmBackup.read(appContext) ?: return@withContext
        restored.forEach { alarm ->
            dao.upsert(alarm.copy(id = 0, skipAfterMillis = 0, snoozeUntilMillis = 0))
        }
        saveBackup()
    }

    suspend fun refreshUpcomingNotification() = withContext(Dispatchers.IO) {
        refreshUpcoming(dao.getAll())
    }

    private fun refreshUpcoming(alarms: List<AlarmEntity>) {
        val next = AlarmTimes.nextAmong(alarms)
        AlarmNotifications.refreshUpcoming(appContext, next)
        scheduler.scheduleUpcomingReveal(next?.second?.toInstant()?.toEpochMilli())
    }

    /** The screens call this from the main thread, and the backup writes files, so move off it. */
    private suspend fun afterChange() = withContext(Dispatchers.IO) {
        refreshUpcoming(saveBackup())
    }

    /** One at a time, so an older list can't overwrite a newer one. Returns what was saved. */
    private suspend fun saveBackup(): List<AlarmEntity> = backupLock.withLock {
        dao.getAll().also { AlarmBackup.persist(appContext, it) }
    }

    private companion object {
        val backupLock = Mutex()
    }
}
