package com.kaneko.anotherhourowearos

import java.util.Calendar
import java.util.Date

/**
 * デモ・シミュレーションモードの純ロジック。
 *
 * 23時前でも Another Hour への突入と針の逆行を早送りで見せる。
 * philosophy 上の約束: シミュレーション中は必ず「DEMO」を明示し、
 * 本物の時刻と混同させない。
 *
 * タイムライン(実時間):
 *   0秒        22:54 から早送り開始(ライトテーマ)
 *   3秒        23:00 到達 → Another Hour 突入(ダークテーマ、針が逆行)
 *   33秒       24:00 到達(逆行一周完了)→ 00:00 のライトテーマに戻る
 *   33〜35秒   00:00 で静止する余韻
 *   35秒       終了 → 本物の時刻に復帰
 */
object TimeSimulation {
    /** 早送り倍率: 実1秒 = シミュレーション2分 */
    const val SPEED = 120.0

    /** シミュレーション開始時刻 22:54(AH 突入の6分前) */
    const val START_MINUTES = 22 * 60 + 54.0

    /** 24:00 到達後、00:00 に戻った姿を見せる余韻(実ミリ秒) */
    const val END_HOLD_MS = 2_000L

    /** 24:00(逆行完了)に到達する実経過ミリ秒 */
    val rewindDoneElapsedMs: Long =
        ((DAY_MINUTES - START_MINUTES) * 60_000.0 / SPEED).toLong()

    /**
     * 実経過ミリ秒 → シミュレーション上の 0:00 からの分数。
     * 24:00 で 00:00 に折り返し、以降は余韻として 00:00 に静止する。
     */
    fun simMinutes(elapsedRealMillis: Long): Double =
        (START_MINUTES + elapsedRealMillis * SPEED / 60_000.0)
            .coerceAtMost(DAY_MINUTES) % DAY_MINUTES

    /** 余韻まで含めてシミュレーションが終わったか */
    fun isFinished(elapsedRealMillis: Long): Boolean =
        elapsedRealMillis >= rewindDoneElapsedMs + END_HOLD_MS

    /** シミュレーション分数を今日の Date に変換(TimeCalculator に渡す用) */
    fun toDate(minutes: Double): Date {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        cal.add(Calendar.MILLISECOND, (minutes * 60_000.0).toInt())
        return cal.time
    }
}
