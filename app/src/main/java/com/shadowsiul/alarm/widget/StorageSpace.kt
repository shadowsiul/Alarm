package com.shadowsiul.alarm.widget

import android.app.usage.StorageStatsManager
import android.content.Context
import android.os.storage.StorageManager
import java.util.Locale

data class StorageSnapshot(
    val freeBytes: Long,
    val totalBytes: Long,
)

object StorageSpace {

    fun read(context: Context): StorageSnapshot? {
        return try {
            val stats = context.getSystemService(StorageStatsManager::class.java) ?: return null
            val free = stats.getFreeBytes(StorageManager.UUID_DEFAULT)
            val total = stats.getTotalBytes(StorageManager.UUID_DEFAULT)
            if (total <= 0L) null else StorageSnapshot(freeBytes = free, totalBytes = total)
        } catch (_: Exception) {
            null
        }
    }

    fun usedPercent(freeBytes: Long, totalBytes: Long): Int {
        if (totalBytes <= 0L) return 0
        val used = (totalBytes - freeBytes).coerceIn(0L, totalBytes)
        return ((used * 100) / totalBytes).toInt()
    }

    fun isLow(freeBytes: Long, totalBytes: Long): Boolean {
        if (totalBytes <= 0L) return false
        val free = freeBytes.coerceAtLeast(0L)
        return free * 100 / totalBytes < LOW_FREE_PERCENT
    }

    /**
     * Decimal units (1000), matching the sizes Android Settings shows.
     * Values of 100 or more drop the decimal so "128.0 GB" reads as "128 GB".
     */
    fun formatBytes(bytes: Long, locale: Locale = Locale.getDefault()): String {
        val safe = bytes.coerceAtLeast(0L)
        var value = safe.toDouble()
        var unit = 0
        while (value >= 1000.0 && unit < UNITS.lastIndex) {
            value /= 1000.0
            unit++
        }
        if (unit == 0) return "$safe ${UNITS[0]}"
        val pattern = if (value >= 100.0) "%.0f %s" else "%.1f %s"
        return String.format(locale, pattern, value, UNITS[unit])
    }

    private const val LOW_FREE_PERCENT = 10
    private val UNITS = arrayOf("B", "KB", "MB", "GB", "TB")
}
