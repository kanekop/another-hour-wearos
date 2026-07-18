package com.kaneko.anotherhourowearos

import org.junit.Before
import org.junit.Test
import kotlin.math.abs
import java.util.Calendar
import java.util.Date

class TimeCalculatorTest {

    private lateinit var calculator: TimeCalculator

    @Before
    fun setup() {
        calculator = TimeCalculator()
    }

    /**
     * Helper: 指定時刻の Date オブジェクトを作成
     */
    private fun createDate(hours: Int, minutes: Int, seconds: Int = 0): Date {
        return Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hours)
            set(Calendar.MINUTE, minutes)
            set(Calendar.SECOND, seconds)
            set(Calendar.MILLISECOND, 0)
        }.time
    }

    // ========== Classic Mode Tests ==========

    @Test
    fun testClassicMidnight() {
        val date = createDate(0, 0, 0)
        val result = calculator.calculateTime(date, ClockMode.CLASSIC)

        assert(result.phase == TimePhase.COMPRESSED)
        assert(result.isAH == false)
        assert(abs(result.scaledMinutes) < 0.01)
    }

    @Test
    fun testClassicNoon() {
        val date = createDate(12, 0, 0)
        val result = calculator.calculateTime(date, ClockMode.CLASSIC)

        // 12:00 = 720分
        // scaledMinutes = 720 * (1440 / 1380) ≈ 751.3分
        val expected = 720.0 * (1440.0 / 1380.0)
        assert(abs(result.scaledMinutes - expected) < 0.1)
        assert(result.phase == TimePhase.COMPRESSED)
    }

    @Test
    fun testClassicAHStart() {
        // TC-C-RD-01: AH突入の瞬間（23:00:00）
        val date = createDate(23, 0, 0)
        val result = calculator.calculateTime(date, ClockMode.CLASSIC)

        assert(result.phase == TimePhase.ANOTHER_HOUR)
        assert(result.isAH == true)
        assert(abs(result.scaledMinutes - 60.0) < 0.01)
        assert(result.ahRemainingMinutes != null)
        assert(abs(result.ahRemainingMinutes!! - 60.0) < 0.01)
    }

    @Test
    fun testClassicAHMidpoint() {
        // TC-C-RD-02: AHのちょうど半分（23:30:00）
        val date = createDate(23, 30, 0)
        val result = calculator.calculateTime(date, ClockMode.CLASSIC)

        assert(result.phase == TimePhase.ANOTHER_HOUR)
        assert(result.isAH == true)
        assert(abs(result.scaledMinutes - 30.0) < 0.1)
    }

    @Test
    fun testClassicAHEnd() {
        // TC-C-RD-03: 日付が変わる直前（23:59:59）
        val date = createDate(23, 59, 59)
        val result = calculator.calculateTime(date, ClockMode.CLASSIC)

        assert(result.phase == TimePhase.ANOTHER_HOUR)
        assert(result.isAH == true)
        assert(abs(result.scaledMinutes - 0.0) < 0.02)  // 残り1秒 = 1/60分 ≈ 0.0167
    }

    @Test
    fun testAHRewindLogic() {
        // TC-C-AH-REWIND: 23:05 の逆回転検証
        // 実時間 23:05 (1385分) → elapsedInAH = 5分 → scaledMinutes = 55分
        val date = createDate(23, 5, 0)
        val result = calculator.calculateTime(date, ClockMode.CLASSIC)

        assert(result.isAH == true)
        assert(result.phase == TimePhase.ANOTHER_HOUR)
        assert(abs(result.scaledMinutes - 55.0) < 0.1)
    }

    // ========== Wake-Based Mode Tests ==========

    @Test
    fun testWakeBasedNightPhase() {
        val date = createDate(5, 30, 0)
        val result = calculator.calculateTime(date, ClockMode.WAKE_BASED, "07:00")

        // 5:30 は起床時刻 7:00 より前 → Night フェーズ
        assert(result.phase == TimePhase.NIGHT)
        assert(result.isAH == false)
        val expectedMinutes = 5 * 60.0 + 30.0  // 330分
        assert(abs(result.scaledMinutes - expectedMinutes) < 0.01)
    }

    @Test
    fun testWakeBasedWakeTime() {
        val date = createDate(7, 0, 0)
        val result = calculator.calculateTime(date, ClockMode.WAKE_BASED, "07:00")

        // 7:00 = wakeTime → Compressed フェーズ開始
        // scaledMinutes = 7*60 + (0 - 0) * scaleFactor = 420
        assert(result.phase == TimePhase.COMPRESSED)
        assert(result.isAH == false)
        assert(abs(result.scaledMinutes - 420.0) < 0.1)
    }

    @Test
    fun testWakeBasedCompressed() {
        val date = createDate(15, 0, 0)  // 15:00
        val result = calculator.calculateTime(date, ClockMode.WAKE_BASED, "07:00")

        // 起床 7:00 から 8時間経過
        // wakeMinutes = 420, AH_START = 1380
        // N = 1440 - 420 = 1020
        // M = 1380 - 420 = 960
        // scaleFactor = 1020 / 960 ≈ 1.0625
        // elapsedSinceWake = 15*60 - 7*60 = 480
        // scaledMinutes = 420 + 480 * 1.0625
        val scaleFactor = (1440.0 - 420.0) / (1380.0 - 420.0)
        val expected = 420.0 + (480.0 * scaleFactor)

        assert(result.phase == TimePhase.COMPRESSED)
        assert(abs(result.scaledMinutes - expected) < 0.1)
    }

    @Test
    fun testWakeBasedAH() {
        val date = createDate(23, 15, 0)
        val result = calculator.calculateTime(date, ClockMode.WAKE_BASED, "07:00")

        // 23:15 は Another Hour 期間
        // elapsedInAH = 15分
        // scaledMinutes = 60 - 15 = 45
        assert(result.phase == TimePhase.ANOTHER_HOUR)
        assert(result.isAH == true)
        assert(abs(result.scaledMinutes - 45.0) < 0.1)
    }

    // ========== Angle Calculation Tests ==========

    @Test
    fun testAngleCalculationClassicStart() {
        val date = createDate(0, 0, 0)
        val timeResult = calculator.calculateTime(date, ClockMode.CLASSIC)
        val angles = calculator.calculateAngles(timeResult, date)

        // 00:00 → 0分 → 時針 0°, 分針 0°, 秒針 0°
        assert(abs(angles.hourAngle) < 0.1)
        assert(abs(angles.minuteAngle) < 0.1)
        assert(abs(angles.secondAngle) < 0.1)
    }

    @Test
    fun testAngleCalculationAHStart() {
        val date = createDate(23, 0, 0)
        val timeResult = calculator.calculateTime(date, ClockMode.CLASSIC)
        val angles = calculator.calculateAngles(timeResult, date)

        // 23:00 → 60分 → 時針 30°(1時), 分針 0°(12時), 秒針 0°
        assert(abs(angles.hourAngle - 30.0) < 0.1)
        assert(abs(angles.minuteAngle) < 0.1)
        assert(abs(angles.secondAngle) < 0.1)
    }

    @Test
    fun testAngleCalculationAHMidpoint() {
        val date = createDate(23, 30, 0)
        val timeResult = calculator.calculateTime(date, ClockMode.CLASSIC)
        val angles = calculator.calculateAngles(timeResult, date)

        // 23:30 → 30分 → 時針 15°, 分針 180°(6時), 秒針 0°
        assert(abs(angles.hourAngle - 15.0) < 0.1)
        assert(abs(angles.minuteAngle - 180.0) < 0.1)
        assert(abs(angles.secondAngle) < 0.1)
    }

    @Test
    fun testAngleCalculationAHEnd() {
        val date = createDate(23, 59, 59)
        val timeResult = calculator.calculateTime(date, ClockMode.CLASSIC)
        val angles = calculator.calculateAngles(timeResult, date)

        // 23:59:59 → sm = 60 - 59.9833 ≈ 0.0167分
        // 時針 ≈ 0.0083°, 分針 ≈ 0.1°（12時直前に着地）
        assert(abs(angles.hourAngle) < 0.1)
        assert(abs(angles.minuteAngle) < 0.2)
        // 秒 fraction = 59.0 → secondAngle = 360 - 59*6 = 6°（逆回転で12時の1秒手前）
        assert(abs(angles.secondAngle - 6.0) < 0.1)
    }

    // ========== Format Tests ==========

    @Test
    fun testFormatTimeDisplay() {
        assert(calculator.formatTimeDisplay(0.0) == "00:00")
        assert(calculator.formatTimeDisplay(60.0) == "01:00")
        assert(calculator.formatTimeDisplay(720.0) == "12:00")
        assert(calculator.formatTimeDisplay(1320.0) == "22:00")
    }

    @Test
    fun testFormatAHCountdown() {
        // 42分15秒 = 42.25分
        val countdown = calculator.formatAHCountdown(42.25)
        assert(countdown == "42:15")

        // 0分5秒 = 0.083...分
        val countdown2 = calculator.formatAHCountdown(5.0 / 60.0)
        assert(countdown2 == "00:05")

        // null の場合
        assert(calculator.formatAHCountdown(null) == null)
    }
}
