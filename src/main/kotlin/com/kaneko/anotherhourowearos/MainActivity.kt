package com.kaneko.anotherhourowearos

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Text
import java.util.Calendar
import java.util.Date
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        Log.d("AnotherHour", "MainActivity started")
        super.onCreate(savedInstanceState)
        setContent {
            AnotherHourApp()
        }
    }
}

@Composable
fun AnotherHourApp() {
    val timeCalculator = remember { TimeCalculator() }
    var timeResult by remember { mutableStateOf<TimeResult?>(null) }
    var clockAngles by remember { mutableStateOf<ClockAngles?>(null) }
    var currentDate by remember { mutableStateOf(Date()) }

    // Animation loop: update every frame (~16ms for 60 FPS)
    LaunchedEffect(Unit) {
        Log.d("AnotherHour", "LaunchedEffect started")
        while (true) {
            currentDate = Date()
            Log.d("AnotherHour", "Before calculateTime: ${System.currentTimeMillis()}")
            val newTimeResult = timeCalculator.calculateTime(currentDate, ClockMode.CLASSIC)
            Log.d("AnotherHour", "calculateTime returned: scaledMinutes=${newTimeResult.scaledMinutes}, isAH=${newTimeResult.isAH}, ahRemainingMinutes=${newTimeResult.ahRemainingMinutes}")
            timeResult = newTimeResult

            // Log scaleFactor verification
            val cal = Calendar.getInstance().apply { time = currentDate }
            val hours = cal.get(Calendar.HOUR_OF_DAY)
            val minutes = cal.get(Calendar.MINUTE)
            val seconds = cal.get(Calendar.SECOND)
            val milliseconds = cal.get(Calendar.MILLISECOND)
            val realMinutes = hours * 60.0 + minutes + seconds / 60.0 + milliseconds / 60000.0
            Log.d("AnotherHour", "realMinutes=$realMinutes, scaledMinutes=${newTimeResult.scaledMinutes}, scaleFactor=${newTimeResult.scaledMinutes / realMinutes}")

            clockAngles = timeCalculator.calculateAngles(newTimeResult, currentDate)
            Log.d("AnotherHour", "calculateAngles called: hourAngle=${clockAngles?.hourAngle}, minuteAngle=${clockAngles?.minuteAngle}, secondAngle=${clockAngles?.secondAngle}")
            delay(16)  // ~60 FPS
        }
    }

    // Determine if we're in Another Hour phase for theme switching
    val isAnotherHour = timeResult?.isAH ?: false

    AnotherHourThemeProvider(isAnotherHour = isAnotherHour) {
        val theme = LocalAnotherHourTheme.current

        MaterialTheme {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(theme.bgColor),
                contentAlignment = Alignment.Center
            ) {
                if (timeResult != null && clockAngles != null) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        // ============================================================
                        // Analog Clock Canvas
                        // ============================================================
                        AnotherHourClockCanvas(
                            timeResult = timeResult!!,
                            clockAngles = clockAngles!!,
                            modifier = Modifier
                                .fillMaxSize(0.9f)
                                .background(theme.bgColor)
                        )

                        // ============================================================
                        // Digital Time Display + Phase Label (below clock)
                        // ============================================================
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                // Phase indicator
                                if (isAnotherHour) {
                                    Text(
                                        text = "ANOTHER HOUR",
                                        style = TextStyle(
                                            fontSize = 8.sp,
                                            color = theme.accentColor,
                                            letterSpacing = 0.2.sp,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    )
                                }

                                // Digital scaled time (HH:MM)
                                val scaledTimeStr = timeCalculator.formatTimeDisplay(timeResult!!.scaledMinutes)
                                Text(
                                    text = scaledTimeStr,
                                    style = TextStyle(
                                        fontSize = 24.sp,
                                        color = theme.inkColor,
                                        fontFamily = FontFamily.Monospace
                                    )
                                )

                                // Subtext: Real time or AH countdown
                                val subtextStr = if (isAnotherHour) {
                                    // Countdown format: MM:SS remaining
                                    val countdown = timeCalculator.formatAHCountdown(
                                        timeResult!!.ahRemainingMinutes,
                                        currentDate
                                    )
                                    countdown ?: "00:00"
                                } else {
                                    // Real time
                                    val cal = Calendar.getInstance().apply { time = currentDate }
                                    val h = cal.get(Calendar.HOUR_OF_DAY)
                                    val m = cal.get(Calendar.MINUTE)
                                    val s = cal.get(Calendar.SECOND)
                                    String.format("%02d:%02d:%02d", h, m, s)
                                }

                                Text(
                                    text = subtextStr,
                                    style = TextStyle(
                                        fontSize = 10.sp,
                                        color = if (isAnotherHour) theme.inkSoftColor else theme.inkFaintColor,
                                        fontFamily = FontFamily.Monospace
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
