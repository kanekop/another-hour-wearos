package com.kaneko.anotherhourowearos

import java.util.Calendar
import java.util.Date

/**
 * デモ・シミュレーションモードの純ロジック。
 *
 * AH 突入の瞬間を「等速」で体験させる。早送りはしない —
 * 転換の一点(針が 12:00 に揃う → 世界が反転 → 秒針が逆向きに
 * 刻み始める)こそが見せ場で、それは実速度でしか伝わらない。
 * philosophy 上の約束: シミュレーション中は必ず「DEMO」を明示し、
 * 本物の時刻と混同させない。
 *
 * タイムライン(実時間、合計約1分45秒):
 *   0秒        表示時刻 11:59:45 から等速で開始(ライトテーマ)
 *   約14秒     表示 12:00 = AH 突入(ダークテーマ、秒針が逆行を始める)
 *   〜約1分44秒 Another Hour の中を等速で1分半見せる
 *   終了       本物の時刻に復帰
 */
object TimeSimulation {
    /** タメ: AH 突入の何秒前(表示時刻)から始めるか = 11:59:45 相当 */
    const val PRE_ROLL_SCALED_SECONDS = 15.0

    /** AH 突入後に見せる長さ(実秒) */
    const val AH_SHOW_SECONDS = 90.0

    /** タメ部分の実時間(圧縮率 1440/1380 の逆算で約14.4秒) */
    val preRollRealMs: Long =
        (PRE_ROLL_SCALED_SECONDS * AH_START_MINUTES / DAY_MINUTES * 1000.0).toLong()

    /** シミュレーション開始時刻(実時間の分数、22:59:45.6 相当) */
    val startMinutes: Double = AH_START_MINUTES - preRollRealMs / 60_000.0

    /** シミュレーション全体の実時間 */
    val totalMs: Long = preRollRealMs + (AH_SHOW_SECONDS * 1000.0).toLong()

    /** 実経過ミリ秒 → シミュレーション上の 0:00 からの分数(等速) */
    fun simMinutes(elapsedRealMillis: Long): Double =
        startMinutes + elapsedRealMillis / 60_000.0

    fun isFinished(elapsedRealMillis: Long): Boolean =
        elapsedRealMillis >= totalMs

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
