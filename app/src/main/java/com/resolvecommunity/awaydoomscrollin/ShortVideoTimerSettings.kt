package com.resolvecommunity.awaydoomscrollin

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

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
    var selection by rememberSaveable(app.name) { mutableIntStateOf(15) }
    val title = AppText.get(when (app) {
        ProtectedApp.INSTAGRAM -> R.string.short_video_timer_reels
        ProtectedApp.YOUTUBE -> R.string.short_video_timer_shorts
        ProtectedApp.TIKTOK -> R.string.short_video_timer_tiktok
    })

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
                selection = (minutes.takeIf { it > 0 } ?: 15).coerceAtMost(DailyShortVideoTimer.MAX_MINUTES)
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
        TimerDurationDialog(
            title = title,
            selection = selection,
            accent = accent,
            onSelectionChange = { selection = it },
            onDismissRequest = { editing = false },
            onSave = {
                DailyShortVideoTimer.setMinutes(prefs, app, selection)
                editing = false
            }
        )
    }
}

@Composable
private fun TimerDurationDialog(
    title: String,
    selection: Int,
    accent: Color,
    onSelectionChange: (Int) -> Unit,
    onDismissRequest: () -> Unit,
    onSave: () -> Unit
) {
    val hours = selection / DailyShortVideoTimer.MINUTES_PER_HOUR
    val minutes = selection % DailyShortVideoTimer.MINUTES_PER_HOUR
    Dialog(onDismissRequest = onDismissRequest) {
        Surface(
            modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        TimerDurationWheel(
                            label = AppText.get(R.string.short_video_timer_hours),
                            value = hours,
                            maxValue = DailyShortVideoTimer.HOURS_PER_DAY - 1,
                            accent = accent,
                            onValueChange = { onSelectionChange(it * DailyShortVideoTimer.MINUTES_PER_HOUR + minutes) },
                            modifier = Modifier.weight(1f)
                        )
                        Box(Modifier.heightIn(min = 60.dp), contentAlignment = Alignment.Center) {
                            Text(":", fontSize = 26.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        TimerDurationWheel(
                            label = AppText.get(R.string.short_video_timer_minutes),
                            value = minutes,
                            maxValue = DailyShortVideoTimer.MINUTES_PER_HOUR - 1,
                            accent = accent,
                            onValueChange = { onSelectionChange(hours * DailyShortVideoTimer.MINUTES_PER_HOUR + it) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Button(
                    onClick = onSave,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(AppText.get(if (selection == 0) R.string.main_turn_off else R.string.short_video_timer_save))
                }
            }
        }
    }
}

@Composable
private fun TimerDurationWheel(
    label: String,
    value: Int,
    maxValue: Int,
    accent: Color,
    onValueChange: (Int) -> Unit,
    modifier: Modifier
) {
    val pixelsPerStep = with(LocalDensity.current) { 27.dp.toPx() }
    val updateValue by rememberUpdatedState(onValueChange)
    var dragDistance by remember { mutableFloatStateOf(0f) }
    var dragValue by remember { mutableIntStateOf(value) }
    val dragState = rememberDraggableState { delta ->
        dragDistance -= delta
        val steps = (dragDistance / pixelsPerStep).roundToInt()
        if (steps != 0) {
            dragDistance -= steps * pixelsPerStep
            dragValue = (dragValue + steps).coerceIn(0, maxValue)
            updateValue(dragValue)
        }
    }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium)
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
                .draggable(
                    state = dragState,
                    orientation = Orientation.Horizontal,
                    onDragStarted = {
                        dragDistance = 0f
                        dragValue = value
                    }
                )
                .padding(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (offset in listOf(-1, 0, 1)) {
                val number = value + offset
                val cell = Modifier.weight(if (offset == 0) 1.25f else 1f).heightIn(min = 54.dp)
                if (offset == 0) {
                    Box(
                        modifier = cell.clip(RoundedCornerShape(13.dp)).background(accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        AnimatedContent(
                            targetState = value,
                            transitionSpec = {
                                val direction = if (targetState > initialState) 1 else -1
                                (slideInHorizontally { it * direction / 3 } + fadeIn()) togetherWith
                                    (slideOutHorizontally { -it * direction / 3 } + fadeOut())
                            },
                            label = "Timer digits"
                        ) { selected ->
                            Text(
                                selected.toString().padStart(2, '0'),
                                modifier = Modifier.semantics { contentDescription = "$label, $selected" },
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 28.sp,
                                color = accent,
                                maxLines = 1
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = if (number in 0..maxValue) cell
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onValueChange(number) }
                            .semantics { contentDescription = "$label, $number" }
                        else cell,
                        contentAlignment = Alignment.Center
                    ) {
                        if (number in 0..maxValue) Text(
                            number.toString().padStart(2, '0'),
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 14.sp,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
