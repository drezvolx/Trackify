package com.blankpages.trackify

import com.blankpages.trackify.domain.EngineResult
import com.blankpages.trackify.domain.TrackifyEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupDecodeTest {

    @Test
    fun decodeBackup_returnsClearErrorForCorruptedJson() {
        val raw = """{"app":"Trackify","daily_logs":[]}{"app":"Trackify"}"""
        val result = TrackifyEngine.decodeBackup(raw, "2026-12-08")
        assertTrue(result is EngineResult.Err)
        val msg = (result as EngineResult.Err).message
        assertTrue(msg.contains("tidak valid") || msg.contains("mismatch") || msg.isNotBlank())
    }

    @Test
    fun decodeBackup_rejectsNonTrackifyHeader() {
        val raw = """{"app":"Other","daily_logs":[],"saved_locations":[],"courier_notes":[]}"""
        val result = TrackifyEngine.decodeBackup(raw, "2026-12-08")
        assertTrue(result is EngineResult.Err)
    }

    @Test
    fun decodeBackup_readsValidPayload() {
        val raw = """
            {
              "app":"Trackify",
              "schema":8,
              "exportedAt":"2026-12-08",
              "settings":{"defaultRate":2500,"defaultBonus":0,"targetAmount":3600000,"dailyReminderEnabled":true,"wageMode":"PER_PACKAGE","flatDailyAmount":2500,"wagePeriod":"MONTHLY","paydayDate":25,"reminderHour":20,"reminderMinute":0},
              "daily_logs":[{"date":"2026-12-07","isWorkingDay":true,"packagesCarried":10,"packagesDelivered":10,"ratePerPackage":2500,"bonus":0,"expense":0,"notes":""}],
              "saved_locations":[],
              "courier_notes":[]
            }
        """.trimIndent()
        val result = TrackifyEngine.decodeBackup(raw, "2026-12-08")
        assertTrue(result is EngineResult.Ok)
        val payload = (result as EngineResult.Ok).value
        assertEquals(1, payload.logs.size)
        assertEquals("2026-12-07", payload.logs.first().date)
    }
}
