package com.resolvecommunity.awaydoomscrollin

import android.content.SharedPreferences
import android.os.SystemClock
import java.time.Duration
import java.time.ZonedDateTime

/** One local daily budget per app. All writes come from the main thread. */
internal class DailyShortVideoTimer(
    private val prefs: SharedPreferences,
    private val elapsedTime: () -> Long = SystemClock::elapsedRealtime,
    private val localTime: () -> ZonedDateTime = ZonedDateTime::now
) {
    var watching: ProtectedApp? = null
        private set
    private var checkpointAt = 0L
    private var checkpointDay = 0L

    fun remainingMillis(app: ProtectedApp): Long? {
        val limit = minutes(prefs, app) * MILLIS_PER_MINUTE
        if (limit == 0L) return null
        val now = localTime()
        val day = now.toLocalDate().toEpochDay()
        val pending = if (watching == app) unrecorded(now, day, elapsedTime()) else 0L
        return (limit - usedToday(app, day) - pending).coerceAtLeast(0L)
    }

    fun observe(app: ProtectedApp, viewerVisible: Boolean) {
        val allowed = viewerVisible && (remainingMillis(app) ?: 0L) > 0L
        if (!allowed) {
            if (watching == app) pause()
        } else if (watching != app) {
            pause()
            watching = app
            checkpointAt = elapsedTime()
            checkpointDay = localTime().toLocalDate().toEpochDay()
        }
    }

    fun checkpoint() {
        val app = watching ?: return
        val now = localTime()
        val day = now.toLocalDate().toEpochDay()
        val elapsed = elapsedTime()
        val pending = unrecorded(now, day, elapsed)
        if (pending > 0L) {
            prefs.edit()
                .putLong(dayKey(app), day)
                .putLong(usageKey(app), usedToday(app, day) + pending)
                .apply()
        }
        checkpointAt = elapsed
        checkpointDay = day
    }

    fun pause() {
        checkpoint()
        watching = null
    }

    private fun usedToday(app: ProtectedApp, day: Long): Long =
        if (prefs.getLong(dayKey(app), Long.MIN_VALUE) == day) prefs.getLong(usageKey(app), 0L)
        else 0L

    private fun unrecorded(now: ZonedDateTime, day: Long, elapsed: Long): Long {
        val delta = (elapsed - checkpointAt).coerceAtLeast(0L)
        if (day == checkpointDay) return delta
        val midnight = now.toLocalDate().atStartOfDay(now.zone)
        return minOf(delta, Duration.between(midnight, now).toMillis())
    }

    companion object {
        const val MILLIS_PER_MINUTE = 60_000L
        const val HOURS_PER_DAY = 24
        const val MINUTES_PER_HOUR = 60
        const val MAX_MINUTES = HOURS_PER_DAY * MINUTES_PER_HOUR - 1
        private const val LEGACY_MAX_MINUTES = HOURS_PER_DAY * MINUTES_PER_HOUR

        private fun limitKey(app: ProtectedApp) = "short_video_limit_${app.preferenceKey}"
        private fun dayKey(app: ProtectedApp) = "short_video_day_${app.preferenceKey}"
        private fun usageKey(app: ProtectedApp) = "short_video_used_${app.preferenceKey}"

        fun minutes(prefs: SharedPreferences, app: ProtectedApp): Int =
            prefs.getInt(limitKey(app), 0).coerceIn(0, LEGACY_MAX_MINUTES)

        fun setMinutes(prefs: SharedPreferences, app: ProtectedApp, minutes: Int) {
            require(minutes in 0..MAX_MINUTES)
            prefs.edit().putInt(limitKey(app), minutes).apply()
        }

        fun isLimitKey(key: String?) = ProtectedApp.entries.any { key == limitKey(it) }

        fun isTimerKey(app: ProtectedApp, key: String?) =
            key == limitKey(app) || key == dayKey(app) || key == usageKey(app)
    }
}
