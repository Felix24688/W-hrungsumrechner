package com.example.data.model

enum class HistoryRange(
    val shortLabel: String,
    val fullLabel: String,
    val daysBack: Int,
    val isForecast: Boolean = false
) {
    ONE_DAY("1T", "1 Tag", 1),
    ONE_WEEK("1W", "1 Woche", 7),
    ONE_MONTH("1M", "1 Monat", 30),
    SIX_MONTHS("6M", "6 Monate", 182),
    LONG_TERM("5J", "5 Jahre", 365 * 5),
    FORECAST("🔮", "Trend-Prognose (6M)", 365, isForecast = true)
}

data class HistoricalPoint(
    val dateIso: String, // YYYY-MM-DD or "Aktuell"
    val rate: Double,
    val isForecast: Boolean = false,
    val lowerBound: Double? = null,
    val upperBound: Double? = null
)

data class ForecastSummary(
    val horizonMonths: Int,
    val currentRate: Double,
    val projectedRate: Double,
    val lowerBoundRate: Double,
    val upperBoundRate: Double,
    val annualizedVolatilityPct: Double,
    val trendStrengthLabel: String
)

sealed interface HistoricalSeriesState {
    data object Loading : HistoricalSeriesState
    data class Success(
        val targetCode: String,
        val range: HistoryRange,
        val points: List<HistoricalPoint>,
        val source: String,
        val isFromCache: Boolean,
        val fetchedAtMillis: Long,
        val forecastSummary: ForecastSummary? = null
    ) : HistoricalSeriesState {
        val firstRate: Double
            get() = forecastSummary?.currentRate ?: points.firstOrNull()?.rate ?: 0.0
        val lastRate: Double
            get() = forecastSummary?.projectedRate ?: points.lastOrNull()?.rate ?: 0.0
        val minRate: Double
            get() = forecastSummary?.lowerBoundRate ?: points.minOfOrNull { it.rate } ?: 0.0
        val maxRate: Double
            get() = forecastSummary?.upperBoundRate ?: points.maxOfOrNull { it.rate } ?: 0.0
        val changePercent: Double
            get() = if (firstRate > 0.0) ((lastRate - firstRate) / firstRate) * 100.0 else 0.0
    }
    data object OfflineUnavailable : HistoricalSeriesState
    data class Error(val message: String) : HistoricalSeriesState
}
