package com.kaneko.anotherhourowearos

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TimeSimulationTest {

    @Test
    fun `pre-roll is about 14_4 real seconds`() {
        // スケール15秒 ÷ 圧縮率(1440/1380) = 14375ms
        assertEquals(14_375L, TimeSimulation.preRollRealMs)
    }

    @Test
    fun `starts at displayed 11_59_45`() {
        // 開始時点の表示時刻(scaledMinutes)は 23:59:45 = 1439.75分
        val calculator = TimeCalculator()
        val start = calculator.calculateTime(
            TimeSimulation.toDate(TimeSimulation.simMinutes(0L)), ClockMode.CLASSIC
        )
        assertEquals(1439.75, start.scaledMinutes, 0.001)
        assertEquals(TimePhase.COMPRESSED, start.phase)
        assertFalse(start.isAH)
    }

    @Test
    fun `reaches AH boundary exactly at pre-roll end`() {
        assertEquals(
            AH_START_MINUTES,
            TimeSimulation.simMinutes(TimeSimulation.preRollRealMs),
            0.0001
        )
    }

    @Test
    fun `simulation runs at real speed`() {
        // 等速: 実60秒でシミュレーションもちょうど1分進む
        val diff = TimeSimulation.simMinutes(60_000L) - TimeSimulation.simMinutes(0L)
        assertEquals(1.0, diff, 0.0001)
    }

    @Test
    fun `total is about 1 minute 45 seconds`() {
        assertEquals(104_375L, TimeSimulation.totalMs)
    }

    @Test
    fun `finishes only after AH show window`() {
        assertFalse(TimeSimulation.isFinished(0L))
        assertFalse(TimeSimulation.isFinished(TimeSimulation.totalMs - 1))
        assertTrue(TimeSimulation.isFinished(TimeSimulation.totalMs))
    }

    @Test
    fun `stays inside Another Hour until the end`() {
        val calculator = TimeCalculator()

        // 突入直後: AH、残りほぼ60分
        val justAfter = calculator.calculateTime(
            TimeSimulation.toDate(
                TimeSimulation.simMinutes(TimeSimulation.preRollRealMs + 1_000L)
            ),
            ClockMode.CLASSIC
        )
        assertEquals(TimePhase.ANOTHER_HOUR, justAfter.phase)
        assertTrue(justAfter.isAH)
        assertEquals(60.0 - 1.0 / 60.0, justAfter.ahRemainingMinutes!!, 0.001)

        // 終了直前: まだ AH の中(残り約58.5分)
        val end = calculator.calculateTime(
            TimeSimulation.toDate(TimeSimulation.simMinutes(TimeSimulation.totalMs)),
            ClockMode.CLASSIC
        )
        assertEquals(TimePhase.ANOTHER_HOUR, end.phase)
        assertTrue(end.isAH)
    }
}
