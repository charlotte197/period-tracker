package com.periodrecord.app.domain

import com.periodrecord.app.data.Period
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

enum class CycleSource { DEFAULT, MEAN, MEDIAN }

data class PredictedCycle(
    val index: Int,          // 1..3，表示接下来第 k 个周期
    val start: LocalDate,    // 预测经期开始日
    val end: LocalDate,      // 预测经期结束日
    val ovDay: LocalDate,    // 预测排卵日
    val ovStart: LocalDate,  // 排卵期预测带开始日
    val ovEnd: LocalDate,    // 排卵期预测带结束日
    val overlap: Boolean,    // 排卵期开始日 <= 本次(预测)经期结束日
)

data class Prediction(
    val cycles: List<Int>,               // 有效周期长度（已剔除异常值）
    val minCycle: Int?,
    val maxCycle: Int?,
    val avgCycle: Int,                   // 用于预测的周期长度（默认 28 / 均值 / 中位数）
    val source: CycleSource,
    val avgPeriodDays: Int,              // 预测经期天数（默认 5）
    val predicted: List<PredictedCycle>, // 接下来 3 个周期
    val overlapWarning: Boolean,
    val fluctuationWarning: Boolean,
)

object CycleCalculator {
    const val DEFAULT_CYCLE = 28
    const val DEFAULT_PERIOD_DAYS = 5
    const val PREDICT_COUNT = 3
    const val MIN_CYCLE = 15
    const val MAX_CYCLE = 60
    const val FLUCTUATION_RANGE = 7       // 极差 >= 7 天用中位数；> 7 天提示波动大
    const val MIN_RECORD_DAYS = 20

    fun predict(periods: List<Period>): Prediction {
        val sorted = periods.sortedBy { it.start }

        // 1) 周期长度 = 下一次开始日 - 本次开始日，剔除 15..60 之外的异常值
        val rawCycles = ArrayList<Int>()
        for (i in 0 until sorted.size - 1) {
            val d = ChronoUnit.DAYS.between(sorted[i].start, sorted[i + 1].start).toInt()
            if (d in MIN_CYCLE..MAX_CYCLE) rawCycles.add(d)
        }
        val minC = rawCycles.minOrNull()
        val maxC = rawCycles.maxOrNull()

        val range = if (minC != null && maxC != null) maxC - minC else 0
        val avgCycle: Int
        val source: CycleSource
        if (rawCycles.isEmpty()) {
            avgCycle = DEFAULT_CYCLE
            source = CycleSource.DEFAULT
        } else if (rawCycles.size >= 2 && range >= FLUCTUATION_RANGE) {
            avgCycle = median(rawCycles).roundToInt()
            source = CycleSource.MEDIAN
        } else {
            avgCycle = rawCycles.average().roundToInt()
            source = CycleSource.MEAN
        }

        // 2) 平均经期天数：由已结束的经期（开始 -> 结束）算出；没有则默认 5 天
        val lengths = sorted.mapNotNull { p ->
            p.end?.let { e -> ChronoUnit.DAYS.between(p.start, e).toInt() + 1 }
        }.filter { it in 1..MIN_RECORD_DAYS }
        val avgPeriodDays = if (lengths.isEmpty()) DEFAULT_PERIOD_DAYS
        else lengths.average().roundToInt().coerceIn(1, MIN_RECORD_DAYS)

        // 3) 从最近一次开始日往后滚动预测 3 个周期
        val lastStart = sorted.lastOrNull()?.start
        val predicted = ArrayList<PredictedCycle>()
        if (lastStart != null) {
            val lo = minC ?: avgCycle
            val hi = maxC ?: avgCycle
            for (k in 1..PREDICT_COUNT) {
                val ps = lastStart.plusDays(avgCycle.toLong() * k)
                val pe = ps.plusDays((avgPeriodDays - 1).toLong())
                val ovDay = ps.plusDays((avgCycle - 14).toLong())
                // 日历法：排卵期 = 预测排卵日前 5 天 ~ 后 1 天
                // 最短/最长周期合并范围： [Lmin-14-5, Lmax-14+1]
                val ws = ps.plusDays((lo - 14 - 5).toLong())
                val we = ps.plusDays((hi - 14 + 1).toLong())
                val overlap = ws <= pe
                predicted.add(PredictedCycle(k, ps, pe, ovDay, ws, we, overlap))
            }
        }

        return Prediction(
            cycles = rawCycles,
            minCycle = minC,
            maxCycle = maxC,
            avgCycle = avgCycle,
            source = source,
            avgPeriodDays = avgPeriodDays,
            predicted = predicted,
            overlapWarning = predicted.any { it.overlap },
            fluctuationWarning = rawCycles.size >= 2 && range > FLUCTUATION_RANGE,
        )
    }

    private fun median(values: List<Int>): Double {
        val s = values.sorted()
        val n = s.size
        return if (n % 2 == 1) s[n / 2].toDouble() else (s[n / 2 - 1] + s[n / 2]) / 2.0
    }
}
