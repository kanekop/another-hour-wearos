package com.kaneko.anotherhourowearos

/**
 * どやモード(デモ表示)の純ロジック。
 *
 * アプリを開いている間は画面を点けっぱなしにし、設定した時間で
 * 自動終了して watch face(省電力の世界)に戻る。
 * 終了間際だけ、画面の縁に残り時間アークをそっと表示する。
 */
object DemoMode {
    /** 点けっぱなし時間の選択肢(分) */
    val DURATION_OPTIONS_MIN = listOf(1, 3, 5, 10)
    const val DEFAULT_DURATION_MIN = 3

    const val PREFS_NAME = "demo_mode"
    const val KEY_DURATION_MIN = "duration_min"

    /** 残り時間アークを表示し始める残り時間。30秒は体感で長すぎた(Kaneko 実機確認) */
    const val ARC_WINDOW_MS = 15_000L

    /** アークのフェードイン時間 */
    const val ARC_FADE_MS = 1_000L

    /** 保存値が選択肢外(旧バージョンや破損)ならデフォルトに落とす */
    fun sanitizeDurationMin(value: Int): Int =
        if (value in DURATION_OPTIONS_MIN) value else DEFAULT_DURATION_MIN

    fun endAtMillis(nowMillis: Long, durationMin: Int): Long =
        nowMillis + durationMin * 60_000L

    fun remainingMillis(endAtMillis: Long, nowMillis: Long): Long =
        (endAtMillis - nowMillis).coerceAtLeast(0L)

    /** 残り時間に比例して 360°→0° に減っていくアーク角。ウィンドウ外は 0。 */
    fun arcSweepDegrees(remainingMillis: Long): Float =
        if (remainingMillis in 1..ARC_WINDOW_MS) {
            360f * remainingMillis / ARC_WINDOW_MS
        } else {
            0f
        }

    /** アークの不透明度。ウィンドウに入った直後 [ARC_FADE_MS] でフェードイン。 */
    fun arcAlpha(remainingMillis: Long): Float {
        if (remainingMillis <= 0L || remainingMillis > ARC_WINDOW_MS) return 0f
        val elapsedInWindow = ARC_WINDOW_MS - remainingMillis
        return (elapsedInWindow.toFloat() / ARC_FADE_MS).coerceIn(0f, 1f)
    }
}
