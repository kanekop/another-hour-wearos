package com.kaneko.anotherhourowearos

import java.util.Calendar
import java.util.Date
import kotlin.math.floor

/**
 * Another Hour の時間計算エンジン
 * TypeScript 仕様（v2.5 Rewind版）を Kotlin に移植
 */

// グローバル定数
const val AH_START_MINUTES = 1380.0  // 23:00
const val AH_DURATION = 60.0         // 60分
const val DAY_MINUTES = 1440.0       // 24時間 = 1440分
const val SECONDS_IN_DAY = 86400     // 24時間 = 86400秒

enum class TimePhase {
    NIGHT,        // Wake-Based Mode の起床前
    COMPRESSED,   // Designed Period（正回転、加速）
    ANOTHER_HOUR  // Another Hour（逆回転、等速）
}

enum class ClockMode {
    CLASSIC,
    WAKE_BASED
}

/**
 * 時間計算の結果
 */
data class TimeResult(
    val scaledMinutes: Double,      // デジタル表示・アナログ計算用分数
    val phase: TimePhase,
    val isAH: Boolean,
    val ahRemainingMinutes: Double? // Another Hour中の残り時間（null なら非AH）
)

/**
 * アナログ時計の針角度
 */
data class ClockAngles(
    val hourAngle: Double,    // 時針の角度（度数法、0-360）
    val minuteAngle: Double,  // 分針の角度
    val secondAngle: Double   // 秒針の角度
)

class TimeCalculator {
    /**
     * 現在時刻から Another Hour のコアデータを計算する
     */
    fun calculateTime(
        date: Date = Date(),
        mode: ClockMode = ClockMode.CLASSIC,
        wakeTimeStr: String = "07:00"
    ): TimeResult {
        val realMinutes = getRealMinutes(date)

        // 1. Another Hour 期間（両モード共通）
        if (realMinutes >= AH_START_MINUTES) {
            val elapsedInAH = realMinutes - AH_START_MINUTES
            return TimeResult(
                scaledMinutes = AH_DURATION - elapsedInAH,  // 60 → 0 へ減少
                phase = TimePhase.ANOTHER_HOUR,
                isAH = true,
                ahRemainingMinutes = AH_DURATION - elapsedInAH
            )
        }

        // 2. Classic Mode
        if (mode == ClockMode.CLASSIC) {
            val scaleFactor = DAY_MINUTES / AH_START_MINUTES
            return TimeResult(
                scaledMinutes = realMinutes * scaleFactor,
                phase = TimePhase.COMPRESSED,
                isAH = false,
                ahRemainingMinutes = null
            )
        }

        // 3. Wake-Based Mode
        val wakeMinutes = parseTimeString(wakeTimeStr)
        return if (realMinutes < wakeMinutes) {
            TimeResult(
                scaledMinutes = realMinutes,  // 起床前は実時間と完全一致
                phase = TimePhase.NIGHT,
                isAH = false,
                ahRemainingMinutes = null
            )
        } else {
            val N = DAY_MINUTES - wakeMinutes
            val M = AH_START_MINUTES - wakeMinutes
            val scaleFactor = N / M
            val elapsedSinceWake = realMinutes - wakeMinutes

            TimeResult(
                scaledMinutes = wakeMinutes + (elapsedSinceWake * scaleFactor),
                phase = TimePhase.COMPRESSED,
                isAH = false,
                ahRemainingMinutes = null
            )
        }
    }

    /**
     * 計算された分数から針の角度を算出（Rewind対応）
     */
    fun calculateAngles(timeResult: TimeResult, date: Date = Date()): ClockAngles {
        val sm = timeResult.scaledMinutes
        val realSecondsFraction = getRealSecondsFraction(date)

        return if (timeResult.isAH) {
            // 【Rewind 仕様】反時計回りの制御
            // sm は 60 → 0 へ向かって減っていく
            val hourAngle = (sm / 60.0) * 30.0  // 30度(1時) → 0度(12時)へ減少
            val minuteAngle = (sm % 60.0) * 6.0 // 0分 → 反時計回り
            // 秒針はステップ運針。AH は「本物の1秒」で逆向きに刻む
            val secondAngle = (360.0 - floor(realSecondsFraction) * 6.0) % 360.0

            ClockAngles(hourAngle, minuteAngle, secondAngle)
        } else {
            // 【通常・加速仕様】正回転の制御
            val m12 = ((sm % 720.0) + 720.0) % 720.0
            val h12 = (m12 / 60.0).toInt()
            val m60 = m12 % 60.0

            ClockAngles(
                hourAngle = (h12 + m60 / 60.0) * 30.0,
                minuteAngle = m60 * 6.0,
                // 秒針はステップ運針。圧縮期間はスケール秒(実0.958秒ごと)で
                // 刻む — 本物よりわずかに速いテンポが「あれ?」を生む
                secondAngle = floor((sm * 60.0) % 60.0) * 6.0
            )
        }
    }

    /**
     * 実時間から 00:00 からの経過分数を計算
     */
    private fun getRealMinutes(date: Date): Double {
        val cal = Calendar.getInstance().apply { time = date }
        val hours = cal.get(Calendar.HOUR_OF_DAY)
        val minutes = cal.get(Calendar.MINUTE)
        val seconds = cal.get(Calendar.SECOND)
        val milliseconds = cal.get(Calendar.MILLISECOND)

        return hours * 60.0 + minutes + seconds / 60.0 + milliseconds / 60000.0
    }

    /**
     * 実秒数 + ミリ秒の小数部分を計算
     */
    private fun getRealSecondsFraction(date: Date): Double {
        val cal = Calendar.getInstance().apply { time = date }
        val seconds = cal.get(Calendar.SECOND)
        val milliseconds = cal.get(Calendar.MILLISECOND)
        return seconds + milliseconds / 1000.0
    }

    /**
     * "HH:MM" 形式の文字列を分数に変換
     */
    private fun parseTimeString(timeStr: String): Double {
        val parts = timeStr.split(":")
        return if (parts.size == 2) {
            parts[0].toDoubleOrNull()!! * 60.0 + parts[1].toDoubleOrNull()!!
        } else {
            0.0
        }
    }

    /**
     * デジタル表示用に scaledMinutes を HH:MM 形式にフォーマット
     */
    fun formatTimeDisplay(scaledMinutes: Double): String {
        val hours = (scaledMinutes / 60.0).toInt()
        val minutes = (scaledMinutes % 60.0).toInt()
        return String.format("%02d:%02d", hours, minutes)
    }

    /**
     * Another Hour 期間の残り時間をカウントダウン表示（MM:SS 形式）
     */
    fun formatAHCountdown(ahRemainingMinutes: Double?, date: Date = Date()): String? {
        if (ahRemainingMinutes == null) return null

        val totalSeconds = (ahRemainingMinutes * 60.0).toInt()
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        return String.format("%02d:%02d", minutes, seconds)
    }
}
