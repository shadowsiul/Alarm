package com.shadowsiul.alarm.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class StorageSpaceTest {

    @Test
    fun formatBytesUsesDecimalUnits() {
        val locale = Locale.US
        assertEquals("0 B", StorageSpace.formatBytes(0, locale))
        assertEquals("0 B", StorageSpace.formatBytes(-5, locale))
        assertEquals("999 B", StorageSpace.formatBytes(999, locale))
        assertEquals("1.0 KB", StorageSpace.formatBytes(1_000, locale))
        assertEquals("1.5 KB", StorageSpace.formatBytes(1_500, locale))
        assertEquals("18.2 GB", StorageSpace.formatBytes(18_200_000_000, locale))
        assertEquals("128 GB", StorageSpace.formatBytes(128_000_000_000, locale))
    }

    @Test
    fun usedPercentClampsToTheVolume() {
        assertEquals(0, StorageSpace.usedPercent(freeBytes = 0, totalBytes = 0))
        assertEquals(0, StorageSpace.usedPercent(freeBytes = 200, totalBytes = 100))
        assertEquals(50, StorageSpace.usedPercent(freeBytes = 64, totalBytes = 128))
        assertEquals(100, StorageSpace.usedPercent(freeBytes = 0, totalBytes = 128))
    }

    @Test
    fun lowMeansLessThanTenPercentFree() {
        assertFalse(StorageSpace.isLow(freeBytes = 20, totalBytes = 100))
        assertFalse(StorageSpace.isLow(freeBytes = 10, totalBytes = 100))
        assertTrue(StorageSpace.isLow(freeBytes = 9, totalBytes = 100))
        assertFalse(StorageSpace.isLow(freeBytes = 0, totalBytes = 0))
    }
}
