package com.resolvecommunity.awaydoomscrollin

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@Composable
internal fun ShortVideoTimerSettings(
    app: ProtectedApp,
    accent: Color,
    isProtectionRunning: Boolean,
    onRequestAccessibility: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember(context) {
        context.getSharedPreferences(ProtectionPreferences.PREFS_NAME, Context.MODE_PRIVATE)
    }
    val timer = remember(prefs) { DailyShortVideoTimer(prefs) }
    var remaining by remember(app, timer) { mutableStateOf(timer.remainingMillis(app)) }
    var minutes by remember(app, prefs) { mutableStateOf(DailyShortVideoTimer.minutes(prefs, app)) }
    var editing by rememberSaveable(app.name) { mutableStateOf(false) }
    var input by rememberSaveable(app.name) { mutableStateOf("") }
    val title = AppText.get(if (app == ProtectedApp.INSTAGRAM) R.string.short_video_timer_reels
        else R.string.short_video_timer_shorts)

    DisposableEffect(prefs, app) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (DailyShortVideoTimer.isTimerKey(app, key)) {
                minutes = DailyShortVideoTimer.minutes(prefs, app)
                remaining = timer.remainingMillis(app)
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    LaunchedEffect(app, minutes) {
        while (minutes > 0) {
            remaining = timer.remainingMillis(app)
            delay(DailyShortVideoTimer.MILLIS_PER_MINUTE)
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth()
            .padding(start = 48.dp, bottom = 14.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = 0.025f))
            .clickable {
                input = (minutes.takeIf { it > 0 } ?: 15).toString()
                editing = true
            }
            .heightIn(min = 48.dp)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(title, color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold)
        val status = when (val time = remaining) {
            null -> AppText.get(R.string.main_off)
            0L -> AppText.get(R.string.short_video_timer_reached)
            else -> {
                val seconds = (time + 999L) / 1_000L
                val left = String.format(AppText.locale(AppText.language()), "%d:%02d", seconds / 60L, seconds % 60L)
                AppText.get(R.string.short_video_timer_remaining, left, minutes)
            }
        }
        Text(status, color = accent, fontSize = 11.sp, lineHeight = 15.sp)
        if (minutes > 0 && !isProtectionRunning) {
            Text(AppText.get(R.string.short_video_timer_needs_accessibility),
                color = Color(0xFFFFB703), fontSize = 11.sp, lineHeight = 15.sp)
            TextButton(onClick = onRequestAccessibility) { Text(AppText.get(R.string.main_open_settings)) }
        }
    }

    if (editing) {
        val selected = input.toIntOrNull()?.takeIf { it in 1..DailyShortVideoTimer.MAX_MINUTES }
        AlertDialog(
            onDismissRequest = { editing = false },
            title = { Text(title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(AppText.get(R.string.short_video_timer_description))
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it.filter(Char::isDigit).take(4) },
                        label = { Text(AppText.get(R.string.short_video_timer_minutes)) },
                        singleLine = true,
                        isError = input.isNotEmpty() && selected == null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }
            },
            confirmButton = {
                TextButton(enabled = selected != null, onClick = {
                    selected?.let { DailyShortVideoTimer.setMinutes(prefs, app, it) }
                    editing = false
                }) { Text(AppText.get(R.string.short_video_timer_save)) }
            },
            dismissButton = {
                Row {
                    if (minutes > 0) {
                        TextButton(onClick = {
                            DailyShortVideoTimer.setMinutes(prefs, app, 0)
                            editing = false
                        }) { Text(AppText.get(R.string.main_turn_off)) }
                    }
                    TextButton(onClick = { editing = false }) { Text(AppText.get(R.string.main_cancel)) }
                }
            }
        )
    }
}
