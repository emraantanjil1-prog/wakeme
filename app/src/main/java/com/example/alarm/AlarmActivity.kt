package com.example.alarm

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.example.WhereAlarmApplication
import com.example.data.local.AlarmHistoryEntity
import com.example.data.local.LocationAlarmEntity
import com.example.ui.theme.AlarmOrange
import com.example.ui.theme.AlarmOrangeBright
import com.example.ui.theme.MintEmerald
import com.example.ui.theme.NavyCanvas
import com.example.ui.theme.NavyElevated
import com.example.ui.theme.NavySurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.WhereAlarmTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Full-screen lock-screen-capable alarm ringing screen displaying arrival destination,
 * STOP ALARM, and SNOOZE actions.
 */
class AlarmActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureLockScreenBehavior()

        val app = application as WhereAlarmApplication
        val container = app.container

        val initialAlarm = extractAlarmFromIntent()
        if (initialAlarm != null) {
            container.alarmPlaybackController.ensurePlayingIfActive(initialAlarm)
        }

        setContent {
            val activeAlarm by container.alarmPlaybackController.activeRingingAlarm
                .collectAsStateWithLifecycle()
            val displayAlarm = activeAlarm ?: initialAlarm

            WhereAlarmTheme {
                // Prevent accidental back dismissal without explicitly stopping or snoozing
                BackHandler { }

                if (displayAlarm != null) {
                    AlarmRingingScreen(
                        alarm = displayAlarm,
                        onStopAlarm = {
                            stopAndFinish(displayAlarm)
                        },
                        onSnoozeAlarm = {
                            snoozeAndFinish(displayAlarm)
                        }
                    )
                } else {
                    finish()
                }
            }
        }
    }

    private fun configureLockScreenBehavior() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    private fun extractAlarmFromIntent(): ActiveRingingAlarm? {
        val alarmName = intent?.getStringExtra(AlarmNotifier.EXTRA_ALARM_NAME) ?: return null
        return ActiveRingingAlarm(
            alarmId = intent.getStringExtra(AlarmNotifier.EXTRA_ALARM_ID) ?: "",
            historyId = intent.getLongExtra(AlarmNotifier.EXTRA_HISTORY_ID, -1L),
            alarmName = alarmName,
            address = intent.getStringExtra(AlarmNotifier.EXTRA_ALARM_ADDRESS) ?: "",
            soundKey = intent.getStringExtra(AlarmNotifier.EXTRA_SOUND_KEY)
                ?: LocationAlarmEntity.SOUND_KEY_BUNDLED_PULSE,
            vibrateEnabled = intent.getBooleanExtra(AlarmNotifier.EXTRA_VIBRATE, true),
            isSimulated = intent.getBooleanExtra(AlarmNotifier.EXTRA_IS_SIMULATED, false),
            snoozeMinutes = intent.getIntExtra(AlarmNotifier.EXTRA_SNOOZE_MINUTES, 2)
        )
    }

    private fun stopAndFinish(alarm: ActiveRingingAlarm) {
        val container = (application as WhereAlarmApplication).container
        container.alarmPlaybackController.stopAlarm()
        container.alarmNotifier.dismissNotification()
        container.alarmNotifier.cancelSnooze()
        lifecycleScope.launch(Dispatchers.IO) {
            container.repository.markHistoryDismissed(
                alarm.historyId,
                if (alarm.isSimulated) AlarmHistoryEntity.EVENT_SIMULATED else AlarmHistoryEntity.EVENT_DISMISSED
            )
        }
        finish()
    }

    private fun snoozeAndFinish(alarm: ActiveRingingAlarm) {
        val container = (application as WhereAlarmApplication).container
        container.alarmPlaybackController.stopAlarm()
        container.alarmNotifier.dismissNotification()
        container.alarmNotifier.scheduleSnooze(alarm)
        lifecycleScope.launch(Dispatchers.IO) {
            container.repository.markHistoryDismissed(
                alarm.historyId,
                AlarmHistoryEntity.EVENT_SNOOZED
            )
        }
        finish()
    }
}

@Composable
fun AlarmRingingScreen(
    alarm: ActiveRingingAlarm,
    onStopAlarm: () -> Unit,
    onSnoozeAlarm: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "alarm_radar")
    val pulse1 by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse1"
    )
    val pulse2 by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, delayMillis = 550, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse2"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(NavyCanvas, Color(0xFF141B35), NavyCanvas)
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 24.dp, vertical = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            if (alarm.isSimulated) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = AlarmOrange.copy(alpha = 0.2f)
                ) {
                    Text(
                        text = "DEVELOPER TEST — SIMULATED ARRIVAL",
                        style = MaterialTheme.typography.labelMedium,
                        color = AlarmOrangeBright,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MintEmerald.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = "GPS GEOFENCE TRIGGERED",
                        style = MaterialTheme.typography.labelMedium,
                        color = MintEmerald,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Animated concentric arrival beacon
            Box(
                modifier = Modifier.size(200.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val maxRadius = size.minDimension / 2f
                    drawCircle(
                        color = AlarmOrange.copy(alpha = (1f - pulse1) * 0.65f),
                        radius = maxRadius * pulse1,
                        style = Stroke(width = 6f)
                    )
                    drawCircle(
                        color = AlarmOrangeBright.copy(alpha = (1f - pulse2) * 0.55f),
                        radius = maxRadius * pulse2,
                        style = Stroke(width = 4f)
                    )
                }
                Surface(
                    modifier = Modifier.size(96.dp),
                    shape = CircleShape,
                    color = AlarmOrange
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = "Destination arrived",
                            tint = Color.White,
                            modifier = Modifier.size(48.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "YOU HAVE ARRIVED!",
                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(16.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = NavySurface
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "DESTINATION",
                        style = MaterialTheme.typography.labelSmall,
                        color = AlarmOrangeBright
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = alarm.alarmName,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    if (alarm.address.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = alarm.address,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            Button(
                onClick = onStopAlarm,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .testTag("stop_alarm_button"),
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AlarmOrange,
                    contentColor = Color.White
                )
            ) {
                Icon(
                    imageVector = Icons.Filled.NotificationsOff,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.size(10.dp))
                Text(
                    text = "STOP ALARM",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedButton(
                onClick = onSnoozeAlarm,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("snooze_alarm_button"),
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = NavyElevated,
                    contentColor = Color.White
                )
            ) {
                Icon(
                    imageVector = Icons.Filled.Snooze,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                    text = "SNOOZE ${alarm.snoozeMinutes} MINUTES",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                )
            }
        }
    }
}
