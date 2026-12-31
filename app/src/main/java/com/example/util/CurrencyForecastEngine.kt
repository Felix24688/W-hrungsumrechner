package com.example.util

import com.example.data.model.ForecastSummary
import com.example.data.model.HistoricalPoint
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.sqrt

/**
 * Statistical FX trend projection engine using Damped Holt Exponential Smoothing in log-rate space
 * combined with mild mean-reversion and an empirical ±1σ square-root-of-time volatility corridor.
 *
 * This provides a transparent, conservative quantitative trend estimate derived solely from real
 * historical exchange rates (no invented numbers, works offline with cached history).
 */
object CurrencyForecastEngine {

    data class ForecastOutput(
        val combinedPoints: List<HistoricalPoint>,
        val summary: ForecastSummary
    )

    fun buildForecastSeries(
        historicalPoints: List<HistoricalPoint>,
        currentRateOverride: Double?
    ): ForecastOutput? {
        val clean = historicalPoints
            .filter { it.rate > 0.0 && !it.rate.isNaN() && !it.rate.isInfinite() }
            .toMutableList()

        if (clean.size < 4) return null

        val lastHistorical = clean.last()
        val currentRate = currentRateOverride?.takeIf { it > 0.0 } ?: lastHistorical.rate

        // Resample to ~26 roughly bi-weekly observations over the available history window
        val modelSeries = resampleEvenly(clean, targetCount = 26.coerceAtMost(clean.size))
        val logRates = modelSeries.map { ln(it.rate) }

        // Estimate empirical step volatility from log returns
        val logReturns = (1 until logRates.size).map { i -> logRates[i] - logRates[i - 1] }
        val meanReturn = logReturns.average()
        val variance = if (logReturns.size > 1) {
            logReturns.sumOf { r -> (r - meanReturn) * (r - meanReturn) } / (logReturns.size - 1)
        } else {
            0.0002
        }
        val stepSigma = sqrt(variance).coerceIn(0.004, 0.055)

        // Approximate steps per year based on observed date span
        val spanDays = estimateSpanDays(modelSeries.first().dateIso, modelSeries.last().dateIso)
            .coerceIn(30.0, 365.0 * 5.0)
        val daysPerStep = (spanDays / (modelSeries.size - 1).coerceAtLeast(1)).coerceIn(3.0, 45.0)
        val stepsPerYear = 365.0 / daysPerStep
        val annualizedVolPct = stepSigma * sqrt(stepsPerYear) * 100.0

        // Damped Holt linear trend in log space
        val alpha = 0.28
        val beta = 0.14
        val phi = 0.85 // Damping factor prevents unrealistic linear runaway

        var level = logRates.first()
        var trend = (logRates.last() - logRates.first()) / (logRates.size - 1).coerceAtLeast(1)

        for (i in 1 until logRates.size) {
            val prevLevel = level
            val prevTrend = trend
            val obs = logRates[i]
            level = alpha * obs + (1.0 - alpha) * (prevLevel + phi * prevTrend)
            trend = beta * (level - prevLevel) + (1.0 - beta) * phi * prevTrend
        }

        val currentLog = ln(currentRate)
        val longTermMeanLog = logRates.average()

        // Forecast horizon: 6 months = 12 bi-weekly steps (15 days each = 180 days)
        val forecastSteps = 12
        val forecastStepDays = 15.0
        val stepRatio = sqrt(forecastStepDays / daysPerStep)
        val sigmaPerForecastStep = (stepSigma * stepRatio).coerceIn(0.004, 0.045)

        // Cap damped trend so 6-month central drift stays realistic within ±1.1σ(6M) and ±12%
        val sixMonthSigma = sigmaPerForecastStep * sqrt(forecastSteps.toDouble())
        val maxAbsDrift = (sixMonthSigma * 1.1).coerceAtMost(0.115)

        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val todayCal = Calendar.getInstance()

        // Keep recent ~3 months of real history (up to 12 points) as visual context on the left
        val recentHistoryCount = (clean.size / 3).coerceIn(6, 12)
        val recentHistory = resampleEvenly(clean.takeLast(recentHistoryCount.coerceAtLeast(6)), targetCount = 10)
            .dropLast(1)
            .map { pt ->
                HistoricalPoint(
                    dateIso = pt.dateIso,
                    rate = pt.rate,
                    isForecast = false
                )
            }

        val anchorToday = HistoricalPoint(
            dateIso = "Aktuell",
            rate = currentRate,
            isForecast = false,
            lowerBound = currentRate,
            upperBound = currentRate
        )

        val forecastPoints = mutableListOf<HistoricalPoint>()
        var cumulativePhi = 0.0
        val maxCumulativePhi = (1..forecastSteps).sumOf { h ->
            var p = 1.0
            repeat(h) { p *= phi }
            p
        }

        // Blend damped trend with mild mean-reversion toward the 12-month average (22% pull)
        val rawSixMonthDrift = trend * (forecastStepDays / daysPerStep) * maxCumulativePhi +
            0.22 * (longTermMeanLog - currentLog)
        val boundedSixMonthDrift = rawSixMonthDrift.coerceIn(-maxAbsDrift, maxAbsDrift)

        for (h in 1..forecastSteps) {
            var phiPow = 1.0
            repeat(h) { phiPow *= phi }
            cumulativePhi += phiPow

            val progress = cumulativePhi / maxCumulativePhi
            val projectedLog = currentLog + boundedSixMonthDrift * progress
            val bandHalfWidth = sigmaPerForecastStep * sqrt(h.toDouble())

            val futureCal = (todayCal.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, (h * forecastStepDays).toInt())
            }

            forecastPoints.add(
                HistoricalPoint(
                    dateIso = sdf.format(futureCal.time),
                    rate = exp(projectedLog),
                    isForecast = true,
                    lowerBound = exp(projectedLog - bandHalfWidth),
                    upperBound = exp(projectedLog + bandHalfWidth)
                )
            )
        }

        val finalPoint = forecastPoints.last()
        val pctChange = ((finalPoint.rate - currentRate) / currentRate) * 100.0
        val trendLabel = when {
            pctChange >= 2.5 -> "Aufwärtstrend"
            pctChange >= 0.6 -> "Leichter Aufwärtstrend"
            pctChange <= -2.5 -> "Abwärtstrend"
            pctChange <= -0.6 -> "Leichter Abwärtstrend"
            else -> "Seitwärtstrend"
        }

        val combined = buildList {
            addAll(recentHistory)
            add(anchorToday)
            addAll(forecastPoints)
        }

        return ForecastOutput(
            combinedPoints = combined,
            summary = ForecastSummary(
                horizonMonths = 6,
                currentRate = currentRate,
                projectedRate = finalPoint.rate,
                lowerBoundRate = finalPoint.lowerBound ?: finalPoint.rate,
                upperBoundRate = finalPoint.upperBound ?: finalPoint.rate,
                annualizedVolatilityPct = annualizedVolPct.coerceIn(1.0, 45.0),
                trendStrengthLabel = trendLabel
            )
        )
    }

    private fun resampleEvenly(points: List<HistoricalPoint>, targetCount: Int): List<HistoricalPoint> {
        if (points.size <= targetCount || targetCount < 2) return points
        val out = mutableListOf<HistoricalPoint>()
        val step = (points.size - 1).toDouble() / (targetCount - 1)
        for (i in 0 until targetCount) {
            val idx = (i * step).toInt().coerceIn(0, points.lastIndex)
            out.add(points[idx])
        }
        return out
    }

    private fun estimateSpanDays(firstIso: String, lastIso: String): Double {
        return runCatching {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val d1 = sdf.parse(firstIso)?.time ?: return 180.0
            val d2 = if (lastIso == "Aktuell") System.currentTimeMillis() else (sdf.parse(lastIso)?.time ?: return 180.0)
            abs(d2 - d1) / (24.0 * 60.0 * 60.0 * 1000.0)
        }.getOrDefault(180.0)
    }
}
