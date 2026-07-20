package com.kaneko.anotherhourowearos

import org.junit.Assert.assertEquals
import org.junit.Test

class DemoModeTest {

    @Test
    fun `sanitize keeps valid options`() {
        assertEquals(1, DemoMode.sanitizeDurationMin(1))
        assertEquals(3, DemoMode.sanitizeDurationMin(3))
        assertEquals(5, DemoMode.sanitizeDurationMin(5))
        assertEquals(10, DemoMode.sanitizeDurationMin(10))
    }

    @Test
    fun `sanitize falls back to default for invalid values`() {
        assertEquals(DemoMode.DEFAULT_DURATION_MIN, DemoMode.sanitizeDurationMin(0))
        assertEquals(DemoMode.DEFAULT_DURATION_MIN, DemoMode.sanitizeDurationMin(-5))
        assertEquals(DemoMode.DEFAULT_DURATION_MIN, DemoMode.sanitizeDurationMin(2))
        assertEquals(DemoMode.DEFAULT_DURATION_MIN, DemoMode.sanitizeDurationMin(999))
    }

    @Test
    fun `endAt and remaining are consistent`() {
        val now = 1_000_000L
        val endAt = DemoMode.endAtMillis(now, 3)
        assertEquals(now + 180_000L, endAt)
        assertEquals(180_000L, DemoMode.remainingMillis(endAt, now))
        assertEquals(0L, DemoMode.remainingMillis(endAt, endAt))
    }

    @Test
    fun `remaining never goes negative`() {
        assertEquals(0L, DemoMode.remainingMillis(1000L, 2000L))
    }

    @Test
    fun `arc hidden outside the window`() {
        assertEquals(0f, DemoMode.arcSweepDegrees(DemoMode.ARC_WINDOW_MS + 1))
        assertEquals(0f, DemoMode.arcSweepDegrees(0L))
        assertEquals(0f, DemoMode.arcAlpha(DemoMode.ARC_WINDOW_MS + 1))
        assertEquals(0f, DemoMode.arcAlpha(0L))
    }

    @Test
    fun `arc sweep shrinks proportionally with remaining time`() {
        assertEquals(360f, DemoMode.arcSweepDegrees(DemoMode.ARC_WINDOW_MS), 0.01f)
        assertEquals(180f, DemoMode.arcSweepDegrees(DemoMode.ARC_WINDOW_MS / 2), 0.01f)
        assertEquals(72f, DemoMode.arcSweepDegrees(3_000L), 0.01f)
    }

    @Test
    fun `arc fades in during the first second of the window`() {
        // ウィンドウに入った瞬間は透明
        assertEquals(0f, DemoMode.arcAlpha(DemoMode.ARC_WINDOW_MS), 0.01f)
        // 0.5秒経過(残り29.5秒)で半分
        assertEquals(0.5f, DemoMode.arcAlpha(DemoMode.ARC_WINDOW_MS - 500L), 0.01f)
        // 1秒経過以降は完全に不透明
        assertEquals(1f, DemoMode.arcAlpha(DemoMode.ARC_WINDOW_MS - DemoMode.ARC_FADE_MS), 0.01f)
        assertEquals(1f, DemoMode.arcAlpha(10_000L), 0.01f)
    }
}
