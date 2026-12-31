package com.example.data.repository

import com.example.data.local.CurrencyRateDao
import com.example.data.local.CurrencyRateEntity
import com.example.data.local.HistoricalRateDao
import com.example.data.local.HistoricalRateEntity
import com.example.data.local.UserPreferencesStore
import com.example.data.local.UserSettings
import com.example.data.model.CurrencyCatalog
import com.example.data.model.CurrencyItem
import com.example.data.model.HistoricalPoint
import com.example.data.model.HistoricalSeriesState
import com.example.data.model.HistoryRange
import com.example.data.network.ConnectivityObserver
import com.example.data.remote.ExchangeRateNetworkClient
import com.example.util.CurrencyForecastEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

sealed interface SyncResult {
    data class Success(val updatedAtMillis: Long, val source: String) : SyncResult
    data object Offline : SyncResult
    data class Error(val message: String) : SyncResult
}

class CurrencyRepository(
    private val dao: CurrencyRateDao,
    private val historicalDao: HistoricalRateDao,
    private val prefs: UserPreferencesStore,
    private val connectivityObserver: ConnectivityObserver
) {
    val settingsFlow: Flow<UserSettings> = prefs.settingsFlow
    val isNetworkAvailableFlow: Flow<Boolean> = connectivityObserver.isOnlineFlow

    val currenciesFlow: Flow<List<CurrencyItem>> = dao.observeAllRates().map { entities ->
        entities.mapNotNull { entity ->
            val info = CurrencyCatalog.byCode[entity.code] ?: return@mapNotNull null
            CurrencyItem(
                info = info,
                ratePerUsd = entity.ratePerUsd,
                isFavorite = entity.isFavorite,
                favoriteOrder = entity.favoriteOrder,
                updatedAtMillis = entity.updatedAtMillis,
                isLiveSynced = entity.isLiveSynced
            )
        }
    }

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        if (dao.count() == 0) {
            var orderCounter = 1
            val seedEntities = CurrencyCatalog.all.map { info ->
                CurrencyRateEntity(
                    code = info.code,
                    ratePerUsd = info.seedRatePerUsd,
                    isFavorite = info.defaultFavorite,
                    favoriteOrder = if (info.defaultFavorite) orderCounter++ else 999,
                    updatedAtMillis = 0L,
                    isLiveSynced = false
                )
            }
            dao.upsertAll(seedEntities)
        }
    }

    suspend fun refreshExchangeRates(): SyncResult =
        withContext(Dispatchers.IO) {
            ensureSeeded()

            if (!connectivityObserver.isCurrentlyOnline()) {
                return@withContext SyncResult.Offline
            }

            // Primary: Open Exchange Rates API (keyless, 160+ currencies including VND, IDR, COP, etc.)
            val primaryResult = runCatching {
                val response = ExchangeRateNetworkClient.openErApi.getLatestUsdRates()
                val rates = response.rates
                if (response.result == "success" && !rates.isNullOrEmpty()) {
                    val now = System.currentTimeMillis()
                    dao.updateLiveRatesPreservingFavorites(rates, now)
                    prefs.recordSync(now, "ExchangeRate-API")
                    SyncResult.Success(now, "ExchangeRate-API")
                } else {
                    null
                }
            }.getOrNull()

            if (primaryResult != null) {
                return@withContext primaryResult
            }

            // Fallback: Frankfurter ECB API
            val fallbackResult = runCatching {
                val response = ExchangeRateNetworkClient.frankfurterApi.getLatestRates("USD")
                val rates = response.rates?.toMutableMap()
                if (!rates.isNullOrEmpty()) {
                    rates["USD"] = 1.0
                    val now = System.currentTimeMillis()
                    dao.updateLiveRatesPreservingFavorites(rates, now)
                    prefs.recordSync(now, "EZB / Frankfurter")
                    SyncResult.Success(now, "EZB / Frankfurter")
                } else {
                    null
                }
            }.getOrNull()

            fallbackResult ?: SyncResult.Error("Wechselkurse konnten nicht geladen werden")
        }

    suspend fun toggleFavorite(code: String, currentlyFavorite: Boolean) =
        withContext(Dispatchers.IO) {
            val nextOrder = if (!currentlyFavorite) {
                dao.getMaxFavoriteOrder() + 1
            } else {
                999
            }
            dao.updateFavorite(
                code = code,
                isFavorite = !currentlyFavorite,
                order = nextOrder
            )
        }

    suspend fun reorderFavorites(orderedCodes: List<String>) = withContext(Dispatchers.IO) {
        dao.updateFavoriteOrders(orderedCodes)
    }

    suspend fun setSelectedCurrencies(from: String, to: String) {
        prefs.setSelectedCurrencies(from, to)
    }

    suspend fun setManualOfflineMode(enabled: Boolean) {
        prefs.setManualOfflineMode(enabled)
    }

    suspend fun setAutoUpdateEnabled(enabled: Boolean) {
        prefs.setAutoUpdateEnabled(enabled)
    }

    /**
     * Fetches real historical EUR -> [targetCode] rates with Room offline caching.
     */
    suspend fun fetchEurHistoricalSeries(
        targetCode: String,
        range: HistoryRange,
        currentEurToTargetRate: Double?,
        manualOfflineMode: Boolean
    ): HistoricalSeriesState = withContext(Dispatchers.IO) {
        val normalizedTarget = targetCode.uppercase(Locale.US)
        val cacheKey = "${normalizedTarget}_${range.name}"
        val cached = historicalDao.getByKey(cacheKey)
        val now = System.currentTimeMillis()
        val cacheTtlMs = when (range) {
            HistoryRange.ONE_DAY -> 15 * 60 * 1000L
            HistoryRange.ONE_WEEK, HistoryRange.ONE_MONTH -> 6 * 60 * 60 * 1000L
            HistoryRange.SIX_MONTHS, HistoryRange.LONG_TERM, HistoryRange.FORECAST -> 24 * 60 * 60 * 1000L
        }

        val cachedPoints = cached?.let { deserializePoints(it.serializedPoints) }.orEmpty()
        val isOnline = !manualOfflineMode && connectivityObserver.isCurrentlyOnline()

        if (range == HistoryRange.FORECAST) {
            // Re-use fresh cached 1Y base series, or fall back to cached 6M/5J offline
            val fallbackCached = cached
                ?: historicalDao.getByKey("${normalizedTarget}_${HistoryRange.SIX_MONTHS.name}")
                ?: historicalDao.getByKey("${normalizedTarget}_${HistoryRange.LONG_TERM.name}")
            val fallbackPoints = fallbackCached?.let { deserializePoints(it.serializedPoints) }.orEmpty()

            if (cached != null && cachedPoints.size >= 4 && (now - cached.fetchedAtMillis < cacheTtlMs || !isOnline)) {
                return@withContext buildForecastState(
                    targetCode = normalizedTarget,
                    basePoints = cachedPoints,
                    currentRate = currentEurToTargetRate,
                    baseSource = cached.source,
                    isFromCache = true,
                    fetchedAtMillis = cached.fetchedAtMillis
                )
            }

            if (!isOnline) {
                return@withContext if (fallbackCached != null && fallbackPoints.size >= 4) {
                    buildForecastState(
                        targetCode = normalizedTarget,
                        basePoints = fallbackPoints,
                        currentRate = currentEurToTargetRate,
                        baseSource = fallbackCached.source,
                        isFromCache = true,
                        fetchedAtMillis = fallbackCached.fetchedAtMillis
                    )
                } else {
                    HistoricalSeriesState.OfflineUnavailable
                }
            }
        } else if (cached != null && cachedPoints.size >= 2 && (now - cached.fetchedAtMillis < cacheTtlMs || !isOnline)) {
            return@withContext HistoricalSeriesState.Success(
                targetCode = normalizedTarget,
                range = range,
                points = cachedPoints,
                source = cached.source,
                isFromCache = !isOnline || (now - cached.fetchedAtMillis < cacheTtlMs),
                fetchedAtMillis = cached.fetchedAtMillis
            )
        }

        if (!isOnline) {
            return@withContext HistoricalSeriesState.OfflineUnavailable
        }

        // 1. Primary source: Frankfurter ECB API (1999-present, single fast request)
        val frankfurterPoints = runCatching {
            fetchFromFrankfurter(normalizedTarget, range, currentEurToTargetRate)
        }.getOrNull()

        if (frankfurterPoints != null && frankfurterPoints.size >= 2) {
            val downsampled = downsamplePoints(frankfurterPoints, maxPoints = 64)
            historicalDao.upsert(
                HistoricalRateEntity(
                    cacheKey = cacheKey,
                    targetCode = normalizedTarget,
                    rangeName = range.name,
                    serializedPoints = serializePoints(downsampled),
                    source = "EZB / Frankfurter",
                    fetchedAtMillis = now
                )
            )
            if (range == HistoryRange.FORECAST) {
                return@withContext buildForecastState(
                    targetCode = normalizedTarget,
                    basePoints = downsampled,
                    currentRate = currentEurToTargetRate,
                    baseSource = "EZB / Frankfurter",
                    isFromCache = false,
                    fetchedAtMillis = now
                )
            }
            return@withContext HistoricalSeriesState.Success(
                targetCode = normalizedTarget,
                range = range,
                points = downsampled,
                source = "EZB / Frankfurter",
                isFromCache = false,
                fetchedAtMillis = now
            )
        }

        // 2. Fallback source for non-ECB currencies (VND, COP, AED, MAD, EGP, etc.): jsDelivr currency-api
        val fawazPoints = runCatching {
            fetchFromFawazCdn(normalizedTarget, range, currentEurToTargetRate)
        }.getOrNull()

        if (fawazPoints != null && fawazPoints.size >= 2) {
            historicalDao.upsert(
                HistoricalRateEntity(
                    cacheKey = cacheKey,
                    targetCode = normalizedTarget,
                    rangeName = range.name,
                    serializedPoints = serializePoints(fawazPoints),
                    source = "Currency-API (Historisch)",
                    fetchedAtMillis = now
                )
            )
            if (range == HistoryRange.FORECAST) {
                return@withContext buildForecastState(
                    targetCode = normalizedTarget,
                    basePoints = fawazPoints,
                    currentRate = currentEurToTargetRate,
                    baseSource = "Currency-API",
                    isFromCache = false,
                    fetchedAtMillis = now
                )
            }
            return@withContext HistoricalSeriesState.Success(
                targetCode = normalizedTarget,
                range = range,
                points = fawazPoints,
                source = "Currency-API (Historisch)",
                isFromCache = false,
                fetchedAtMillis = now
            )
        }

        // 3. Stale cache fallback if network call failed
        if (cached != null && cachedPoints.size >= 2) {
            if (range == HistoryRange.FORECAST) {
                return@withContext buildForecastState(
                    targetCode = normalizedTarget,
                    basePoints = cachedPoints,
                    currentRate = currentEurToTargetRate,
                    baseSource = cached.source,
                    isFromCache = true,
                    fetchedAtMillis = cached.fetchedAtMillis
                )
            }
            return@withContext HistoricalSeriesState.Success(
                targetCode = normalizedTarget,
                range = range,
                points = cachedPoints,
                source = cached.source,
                isFromCache = true,
                fetchedAtMillis = cached.fetchedAtMillis
            )
        }

        HistoricalSeriesState.Error("Historische Kursdaten für $normalizedTarget momentan nicht verfügbar")
    }

    private fun buildForecastState(
        targetCode: String,
        basePoints: List<HistoricalPoint>,
        currentRate: Double?,
        baseSource: String,
        isFromCache: Boolean,
        fetchedAtMillis: Long
    ): HistoricalSeriesState {
        val output = CurrencyForecastEngine.buildForecastSeries(
            historicalPoints = basePoints,
            currentRateOverride = currentRate
        ) ?: return HistoricalSeriesState.Error("Zu wenige Verlaufsdaten für eine Trend-Prognose")

        return HistoricalSeriesState.Success(
            targetCode = targetCode,
            range = HistoryRange.FORECAST,
            points = output.combinedPoints,
            source = "Trendmodell · $baseSource",
            isFromCache = isFromCache,
            fetchedAtMillis = fetchedAtMillis,
            forecastSummary = output.summary
        )
    }

    private suspend fun fetchFromFrankfurter(
        targetCode: String,
        range: HistoryRange,
        currentEurToTargetRate: Double?
    ): List<HistoricalPoint> {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val endCal = Calendar.getInstance()
        val startCal = Calendar.getInstance()

        // For 1T, request 7 days back so weekends/holidays always return recent business days
        val queryDaysBack = when (range) {
            HistoryRange.ONE_DAY -> 7
            else -> range.daysBack
        }
        startCal.add(Calendar.DAY_OF_YEAR, -queryDaysBack)

        val startStr = sdf.format(startCal.time)
        val endStr = sdf.format(endCal.time)
        val response = ExchangeRateNetworkClient.frankfurterApi.getTimeSeries(
            range = "$startStr..$endStr",
            base = "EUR",
            target = targetCode
        )

        val rawRates = response.rates ?: return emptyList()
        val sortedPoints = rawRates.entries
            .sortedBy { it.key }
            .mapNotNull { (date, map) ->
                val value = map[targetCode]
                if (value != null && value > 0.0) HistoricalPoint(date, value) else null
            }
            .toMutableList()

        if (range == HistoryRange.ONE_DAY && sortedPoints.size > 4) {
            val recent = sortedPoints.takeLast(4).toMutableList()
            sortedPoints.clear()
            sortedPoints.addAll(recent)
        }

        if (currentEurToTargetRate != null && currentEurToTargetRate > 0.0) {
            val todayIso = sdf.format(Date())
            val lastPoint = sortedPoints.lastOrNull()
            if (lastPoint == null || lastPoint.dateIso < todayIso) {
                sortedPoints.add(HistoricalPoint("Aktuell", currentEurToTargetRate))
            }
        }

        return sortedPoints
    }

    private suspend fun fetchFromFawazCdn(
        targetCode: String,
        range: HistoryRange,
        currentEurToTargetRate: Double?
    ): List<HistoricalPoint> = coroutineScope {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val lowerCode = targetCode.lowercase(Locale.US)

        // jsDelivr archive begins at 2024-03-02
        val earliestArchiveCal = Calendar.getInstance().apply {
            set(2024, Calendar.MARCH, 2, 0, 0, 0)
        }
        val endCal = Calendar.getInstance()
        val startCal = Calendar.getInstance().apply {
            val days = if (range == HistoryRange.ONE_DAY) 3 else range.daysBack
            add(Calendar.DAY_OF_YEAR, -days)
        }
        if (startCal.before(earliestArchiveCal)) {
            startCal.timeInMillis = earliestArchiveCal.timeInMillis
        }

        val sampleCount = when (range) {
            HistoryRange.ONE_DAY -> 3
            HistoryRange.ONE_WEEK -> 7
            HistoryRange.ONE_MONTH -> 9
            HistoryRange.SIX_MONTHS -> 10
            HistoryRange.LONG_TERM, HistoryRange.FORECAST -> 12
        }

        val startMs = startCal.timeInMillis
        val endMs = endCal.timeInMillis
        val spanMs = (endMs - startMs).coerceAtLeast(24 * 60 * 60 * 1000L)

        val dateStrings = (0 until sampleCount).map { idx ->
            val fraction = idx.toDouble() / (sampleCount - 1).coerceAtLeast(1)
            val sampleTime = startMs + (spanMs * fraction).toLong()
            sdf.format(Date(sampleTime))
        }.distinct()

        val fetched = dateStrings.map { dateStr ->
            async {
                runCatching {
                    val res = ExchangeRateNetworkClient.fawazHistoricalApi.getEurRatesForDate(dateStr)
                    val rate = res.eur?.get(lowerCode)
                    if (rate != null && rate > 0.0) {
                        HistoricalPoint(res.date ?: dateStr, rate)
                    } else {
                        null
                    }
                }.getOrNull()
            }
        }.awaitAll().filterNotNull().sortedBy { it.dateIso }.toMutableList()

        if (currentEurToTargetRate != null && currentEurToTargetRate > 0.0) {
            val todayIso = sdf.format(Date())
            val last = fetched.lastOrNull()
            if (last == null || last.dateIso < todayIso) {
                fetched.add(HistoricalPoint("Aktuell", currentEurToTargetRate))
            }
        }

        fetched
    }

    private fun downsamplePoints(points: List<HistoricalPoint>, maxPoints: Int): List<HistoricalPoint> {
        if (points.size <= maxPoints) return points
        val result = mutableListOf<HistoricalPoint>()
        val step = (points.size - 1).toDouble() / (maxPoints - 1)
        for (i in 0 until maxPoints) {
            val index = (i * step).toInt().coerceIn(0, points.lastIndex)
            val candidate = points[index]
            if (result.lastOrNull()?.dateIso != candidate.dateIso) {
                result.add(candidate)
            }
        }
        if (result.lastOrNull()?.dateIso != points.last().dateIso) {
            result.add(points.last())
        }
        return result
    }

    private fun serializePoints(points: List<HistoricalPoint>): String =
        points.joinToString(";") { "${it.dateIso}|${it.rate}" }

    private fun deserializePoints(raw: String): List<HistoricalPoint> {
        if (raw.isBlank()) return emptyList()
        return raw.split(";").mapNotNull { entry ->
            val parts = entry.split("|")
            if (parts.size == 2) {
                val rate = parts[1].toDoubleOrNull()
                if (rate != null && rate > 0.0) HistoricalPoint(parts[0], rate) else null
            } else {
                null
            }
        }
    }
}
