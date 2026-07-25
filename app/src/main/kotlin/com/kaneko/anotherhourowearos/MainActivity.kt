package com.kaneko.anotherhourowearos

import android.content.Context
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Text
import java.util.Date
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // どやモード: アプリを開いている間は画面を落とさない。
        // タイマー満了で finish() され、watch face(省電力)に自動で戻る。
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent {
            AnotherHourApp(onDemoExpired = { finish() })
        }
    }
}

@Composable
fun AnotherHourApp(onDemoExpired: () -> Unit = {}) {
    val timeCalculator = remember { TimeCalculator() }
    var timeResult by remember { mutableStateOf<TimeResult?>(null) }
    var clockAngles by remember { mutableStateOf<ClockAngles?>(null) }
    var currentDate by remember { mutableStateOf(Date()) }

    // ============================================================
    // Demo (どや) mode state
    // ============================================================
    val context = LocalContext.current
    val prefs = remember {
        context.getSharedPreferences(DemoMode.PREFS_NAME, Context.MODE_PRIVATE)
    }
    var durationMin by remember {
        mutableStateOf(
            DemoMode.sanitizeDurationMin(
                prefs.getInt(DemoMode.KEY_DURATION_MIN, DemoMode.DEFAULT_DURATION_MIN)
            )
        )
    }
    var demoEndAt by remember {
        mutableStateOf(DemoMode.endAtMillis(System.currentTimeMillis(), durationMin))
    }
    var showDurationPicker by remember { mutableStateOf(false) }

    // シミュレーション開始時刻(実時刻)。null なら本物の時刻を表示中
    var simStartMillis by remember { mutableStateOf<Long?>(null) }

    // Animation loop: update every frame (~16ms for 60 FPS)
    LaunchedEffect(Unit) {
        while (true) {
            val now = System.currentTimeMillis()
            currentDate = Date(now)

            // シミュレーション終了 → 本物の時刻に復帰、点灯タイマーは仕切り直し
            simStartMillis?.let { simStart ->
                if (TimeSimulation.isFinished(now - simStart)) {
                    simStartMillis = null
                    demoEndAt = DemoMode.endAtMillis(now, durationMin)
                }
            }

            val clockDate = simStartMillis?.let { simStart ->
                TimeSimulation.toDate(TimeSimulation.simMinutes(now - simStart))
            } ?: currentDate
            val newTimeResult = timeCalculator.calculateTime(clockDate, ClockMode.CLASSIC)
            timeResult = newTimeResult
            clockAngles = timeCalculator.calculateAngles(newTimeResult, clockDate)
            // ピッカー操作中・シミュレーション中はタイムアウトさせない
            if (!showDurationPicker && simStartMillis == null &&
                DemoMode.remainingMillis(demoEndAt, now) == 0L
            ) {
                onDemoExpired()
                break
            }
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
                    .background(theme.bgColor)
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onTap = {
                                if (!showDurationPicker) {
                                    // シミュレーション中のタップは中断して本物の時刻へ
                                    simStartMillis = null
                                    // タップで点灯タイマーをリセット(延長)
                                    demoEndAt = DemoMode.endAtMillis(
                                        System.currentTimeMillis(), durationMin
                                    )
                                }
                            },
                            onLongPress = {
                                if (!showDurationPicker) {
                                    simStartMillis = null
                                    showDurationPicker = true
                                }
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                // WFF 文字盤と同一デザインのフルスクリーン文字盤
                if (clockAngles != null) {
                    AnotherHourClockCanvas(
                        clockAngles = clockAngles!!,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // ============================================================
                // Demo timer arc: 残り15秒だけ縁にそっと現れる
                // ============================================================
                val remainingMs = DemoMode.remainingMillis(demoEndAt, currentDate.time)
                val arcAlpha = DemoMode.arcAlpha(remainingMs)
                if (arcAlpha > 0f && !showDurationPicker && simStartMillis == null) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeWidth = 3.dp.toPx()
                        drawArc(
                            color = theme.accentColor,
                            startAngle = -90f,
                            sweepAngle = DemoMode.arcSweepDegrees(remainingMs),
                            useCenter = false,
                            topLeft = Offset(strokeWidth / 2, strokeWidth / 2),
                            size = Size(size.width - strokeWidth, size.height - strokeWidth),
                            alpha = arcAlpha,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                    }
                }

                // ============================================================
                // DEMO ラベル: シミュレーション中は常時明示(philosophy 上の約束)
                // 中心の下、「Another Hour」テキストと対称の位置(数字と被らない)
                // ============================================================
                if (simStartMillis != null) {
                    Text(
                        text = "DEMO",
                        style = TextStyle(
                            fontSize = 12.sp,
                            color = theme.accentColor,
                            letterSpacing = 2.sp,
                            fontFamily = FontFamily.Monospace
                        ),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .offset(y = 60.dp)
                    )
                }

                // ============================================================
                // Duration picker (long press で表示)
                // ============================================================
                if (showDurationPicker) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(theme.bgColor.copy(alpha = 0.94f))
                            .pointerInput(Unit) {
                                detectTapGestures(onTap = {
                                    // 枠外タップで閉じる(タイマーは仕切り直し)
                                    demoEndAt = DemoMode.endAtMillis(
                                        System.currentTimeMillis(), durationMin
                                    )
                                    showDurationPicker = false
                                })
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "STAY ON FOR",
                                style = TextStyle(
                                    fontSize = 10.sp,
                                    color = theme.inkFaintColor,
                                    letterSpacing = 1.sp,
                                    fontFamily = FontFamily.Monospace
                                ),
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            DemoMode.DURATION_OPTIONS_MIN.forEach { min ->
                                val selected = min == durationMin
                                // 行全体(画面幅)をタップ領域にする。文字だけだと
                                // 時計の画面では正確に突くのが難しい。
                                Text(
                                    text = if (selected) "· $min min ·" else "$min min",
                                    textAlign = TextAlign.Center,
                                    style = TextStyle(
                                        fontSize = 18.sp,
                                        color = if (selected) theme.accentColor else theme.inkSoftColor,
                                        fontFamily = FontFamily.Monospace
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            durationMin = min
                                            prefs.edit()
                                                .putInt(DemoMode.KEY_DURATION_MIN, min)
                                                .apply()
                                            demoEndAt = DemoMode.endAtMillis(
                                                System.currentTimeMillis(), min
                                            )
                                            showDurationPicker = false
                                        }
                                        .padding(vertical = 8.dp)
                                )
                            }
                            // AH 突入→逆行を早送りで見せるシミュレーション
                            Text(
                                text = "DEMO",
                                textAlign = TextAlign.Center,
                                style = TextStyle(
                                    fontSize = 18.sp,
                                    color = theme.accentColor,
                                    letterSpacing = 2.sp,
                                    fontFamily = FontFamily.Monospace
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        simStartMillis = System.currentTimeMillis()
                                        showDurationPicker = false
                                    }
                                    .padding(vertical = 8.dp)
                                    .padding(top = 8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
