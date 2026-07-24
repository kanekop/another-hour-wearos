package com.kaneko.anotherhourowearos

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TimeSimulationTest {

    @Test
    fun `simulation starts at 22_54`() {
        assertEquals(22 * 60 + 54.0, TimeSimulation.simMinutes(0L), 0.001)
    }

    @Test
    fun `reaches AH boundary at 3 real seconds`() {
        // 120倍速: 実3秒 = シミュレーション6分 → 22:54 + 6分 = 23:00
        assertEquals(AH_START_MINUTES, TimeSimulation.simMinutes(3_000L), 0.001)
    }

    @Test
    fun `rewind completes at 33 real seconds`() {
        // (1440 - 1374)分 × 60000 / 120 = 33000ms
        assertEquals(33_000L, TimeSimulation.rewindDoneElapsedMs)
    }

    @Test
    fun `wraps to midnight after rewind and holds there`() {
        assertEquals(0.0, TimeSimulation.simMinutes(TimeSimulation.rewindDoneElapsedMs), 0.001)
        // 余韻中も 00:00 に静止
        assertEquals(0.0, TimeSimulation.simMinutes(TimeSimulation.rewindDoneElapsedMs + 1_000L), 0.001)
    }

    @Test
    fun `finishes only after end hold`() {
        assertFalse(TimeSimulation.isFinished(TimeSimulation.rewindDoneElapsedMs))
        assertFalse(
            TimeSimulation.isFinished(
                TimeSimulation.rewindDoneElapsedMs + TimeSimulation.END_HOLD_MS - 1
            )
        )
        assertTrue(
            TimeSimulation.isFinished(
                TimeSimulation.rewindDoneElapsedMs + TimeSimulation.END_HOLD_MS
            )
        )
    }

    @Test
    fun `simulated dates drive TimeCalculator through the full arc`() {
        val calculator = TimeCalculator()

        // 開始直後: 圧縮期間(ライトテーマ)
        val start = calculator.calculateTime(
            TimeSimulation.toDate(TimeSimulation.simMinutes(0L)), ClockMode.CLASSIC
        )
        assertEquals(TimePhase.COMPRESSED, start.phase)
        assertFalse(start.isAH)

        // 中盤(実18秒 = シミュレーション23:30): Another Hour(逆行)
        val mid = calculator.calculateTime(
            TimeSimulation.toDate(TimeSimulation.simMinutes(18_000L)), ClockMode.CLASSIC
        )
        assertEquals(TimePhase.ANOTHER_HOUR, mid.phase)
        assertTrue(mid.isAH)

        // 逆行完了後: 00:00 で圧縮期間に戻る(ライトテーマ)
        val end = calculator.calculateTime(
            TimeSimulation.toDate(TimeSimulation.simMinutes(TimeSimulation.rewindDoneElapsedMs)),
            ClockMode.CLASSIC
        )
        assertEquals(TimePhase.COMPRESSED, end.phase)
        assertFalse(end.isAH)
    }
}
