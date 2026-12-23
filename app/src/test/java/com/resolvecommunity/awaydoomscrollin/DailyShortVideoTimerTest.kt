package com.resolvecommunity.awaydoomscrollin

import android.content.Context
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DailyShortVideoTimerTest {
    private val prefs = RuntimeEnvironment.getApplication()
        .getSharedPreferences("test_short_video_timer", Context.MODE_PRIVATE)
    private val reels = ProtectedApp.INSTAGRAM
    private val shorts = ProtectedApp.YOUTUBE
    private var elapsed = 0L
    private var now = ZonedDateTime.of(2026, 12, 5, 12, 0, 0, 0, ZoneId.of("Asia/Riyadh"))

    private fun timer() = DailyShortVideoTimer(prefs, { elapsed }, { now })

    private fun advance(seconds: Long) {
        elapsed += seconds * 1_000L
        now = now.plusSeconds(seconds)
    }

    @Test
    fun expiresAcrossVisitsAndSurvivesServiceRestart() {
        DailyShortVideoTimer.setMinutes(prefs, reels, 1)
        val initial = timer()
        initial.observe(reels, viewerVisible = true)
        advance(20)
        initial.observe(reels, viewerVisible = false)
        advance(300)

        val restarted = timer()
        assertEquals(40_000L, restarted.remainingMillis(reels))
        restarted.observe(reels, viewerVisible = true)
        advance(40)
        assertEquals(0L, restarted.remainingMillis(reels))
        restarted.observe(reels, viewerVisible = true)
        assertNull(restarted.watching)
        assertEquals(0L, timer().remainingMillis(reels))
    }

    @Test
    fun appSwitchAndRepeatedObservationsDoNotResetEitherBudget() {
        DailyShortVideoTimer.setMinutes(prefs, reels, 1)
        DailyShortVideoTimer.setMinutes(prefs, shorts, 2)
        val timer = timer()
        timer.observe(reels, viewerVisible = true)
        advance(10)
        timer.observe(reels, viewerVisible = true)
        advance(15)
        timer.observe(shorts, viewerVisible = true)
        // A late event from Instagram must not stop an active YouTube timer.
        timer.observe(reels, viewerVisible = false)
        advance(20)
        assertEquals(35_000L, timer.remainingMillis(reels))
        assertEquals(100_000L, timer.remainingMillis(shorts))
    }

    @Test
    fun midnightResetsBudgetAndOnlyChargesTheNewDayPortion() {
        now = now.withHour(23).withMinute(59).withSecond(58)
        DailyShortVideoTimer.setMinutes(prefs, shorts, 1)
        val timer = timer()
        timer.observe(shorts, viewerVisible = true)
        advance(3)
        timer.checkpoint()
        assertEquals(59_000L, timer.remainingMillis(shorts))
        timer.pause()
        now = now.plusDays(1)
        assertEquals(60_000L, timer.remainingMillis(shorts))
    }

    @Test
    fun disabledTimerDoesNotCountAndEditingPreservesUsage() {
        val timer = timer()
        timer.observe(reels, viewerVisible = true)
        assertNull(timer.watching)
        assertNull(timer.remainingMillis(reels))
        DailyShortVideoTimer.setMinutes(prefs, reels, 1)
        timer.observe(reels, viewerVisible = true)
        advance(30)
        timer.pause()
        DailyShortVideoTimer.setMinutes(prefs, reels, 0)
        assertNull(timer.remainingMillis(reels))
        DailyShortVideoTimer.setMinutes(prefs, reels, 2)
        assertEquals(90_000L, timer.remainingMillis(reels))
    }

    @Test
    fun tiktokChargesOnlyItsOwnViewerAndStopsAtTheDailyLimit() {
        val tiktok = ProtectedApp.TIKTOK
        DailyShortVideoTimer.setMinutes(prefs, tiktok, 1)
        DailyShortVideoTimer.setMinutes(prefs, reels, 1)
        val timer = timer()
        timer.observe(tiktok, viewerVisible = true)
        advance(25)
        timer.observe(tiktok, viewerVisible = false)
        advance(120)
        assertEquals(35_000L, timer.remainingMillis(tiktok))
        assertEquals(60_000L, timer.remainingMillis(reels))
        timer.observe(tiktok, viewerVisible = true)
        advance(35)
        timer.observe(tiktok, viewerVisible = true)
        assertEquals(0L, timer.remainingMillis(tiktok))
        assertNull(timer.watching)
    }

    @Test
    fun aPreviouslySaved24HourLimitKeepsItsBudgetUntilItIsEdited() {
        prefs.edit().putInt("short_video_limit_is_instagram_enabled", 1440).apply()
        assertEquals(86_400_000L, timer().remainingMillis(reels))
        DailyShortVideoTimer.setMinutes(prefs, reels, DailyShortVideoTimer.MAX_MINUTES)
        assertEquals(86_340_000L, timer().remainingMillis(reels))
    }
}
