package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.CurrencyItem
import com.example.data.model.ForecastSummary
import com.example.data.model.HistoricalPoint
import com.example.data.model.HistoricalSeriesState
import com.example.data.model.HistoryRange
import com.example.util.CurrencyFormatter
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun EurHistoryChartCard(
    targetCurrency: CurrencyItem?,
    selectedRange: HistoryRange,
    historyState: HistoricalSeriesState,
    onSelectRange: (HistoryRange) -> Unit,
    modifier: Modifier = Modifier
) {
    val targetCode = targetCurrency?.info?.code ?: "USD"
    val targetName = targetCurrency?.info?.nameDe ?: targetCode
    val targetFlag = targetCurrency?.info?.flagEmoji ?: "🌍"

    var selectedPointIndex by remember(targetCode, selectedRange) { mutableStateOf<Int?>(null) }
    var showTrendExplanation by remember(targetCode) { mutableStateOf(false) }

    LaunchedEffect(historyState) {
        selectedPointIndex = null
    }

    val isForecastMode = selectedRange.isForecast

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (isForecastMode) {
                MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("eur_history_chart_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            // Header row: EUR -> Target + clickable % Trend Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(text = "🇪🇺", fontSize = 15.sp)
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(text = targetFlag, fontSize = 15.sp)
                    Spacer(modifier = Modifier.width(6.dp))
                    Column {
                        Text(
                            text = if (isForecastMode) "🔮 EUR → $targetCode" else "EUR → $targetCode",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = MaterialTheme.typography.titleLarge.fontFamily,
                                fontSize = 13.sp,
                                lineHeight = 16.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val subtitleText = when {
                            historyState is HistoricalSeriesState.Success && historyState.forecastSummary != null -> {
                                "${historyState.forecastSummary.trendStrengthLabel} · 6M Modell"
                            }
                            historyState is HistoricalSeriesState.Success -> {
                                val src = if (historyState.isFromCache) {
                                    stringResource(R.string.history_source_cached, historyState.source)
                                } else {
                                    historyState.source
                                }
                                "${selectedRange.fullLabel} · $src"
                            }
                            else -> selectedRange.fullLabel
                        }
                        Text(
                            text = subtitleText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                lineHeight = 13.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (historyState is HistoricalSeriesState.Success) {
                    val isPositive = historyState.changePercent >= 0.0
                    val badgeBg = if (isPositive) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.errorContainer
                    }
                    val badgeFg = if (isPositive) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.error
                    }
                    val pctDisplay = CurrencyFormatter.formatPercentChange(historyState.changePercent)
                    val badgeLabel = if (historyState.forecastSummary != null) "~$pctDisplay" else pctDisplay

                    Surface(
                        onClick = { showTrendExplanation = !showTrendExplanation },
                        shape = RoundedCornerShape(50),
                        color = badgeBg,
                        border = BorderStroke(
                            width = if (showTrendExplanation) 1.5.dp else 1.dp,
                            color = badgeFg.copy(alpha = if (showTrendExplanation) 0.55f else 0.22f)
                        ),
                        modifier = Modifier
                            .testTag("history_trend_badge")
                            .semantics {
                                contentDescription = "Trend-Erklärung anzeigen oder schließen"
                            }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            Icon(
                                imageVector = if (isPositive) Icons.Rounded.TrendingUp else Icons.Rounded.TrendingDown,
                                contentDescription = null,
                                tint = badgeFg,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = badgeLabel,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = badgeFg
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = null,
                                tint = badgeFg.copy(alpha = 0.85f),
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }

            // Plain-language explanation card when user taps the green/red trend pill
            AnimatedVisibility(
                visible = showTrendExplanation && historyState is HistoricalSeriesState.Success,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                if (historyState is HistoricalSeriesState.Success) {
                    val isPositive = historyState.changePercent >= 0.0
                    val cardBg = if (isPositive) {
                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                    } else {
                        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f)
                    }
                    val accentColor = if (isPositive) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.error
                    }
                    val explanationText = remember(
                        targetCode,
                        targetName,
                        selectedRange,
                        historyState.changePercent,
                        historyState.firstRate,
                        historyState.lastRate,
                        historyState.forecastSummary
                    ) {
                        val forecast = historyState.forecastSummary
                        if (forecast != null) {
                            buildPlainLanguageForecastExplanation(
                                targetCode = targetCode,
                                targetName = targetName,
                                forecast = forecast,
                                changePercent = historyState.changePercent
                            )
                        } else {
                            buildPlainLanguageTrendExplanation(
                                targetCode = targetCode,
                                targetName = targetName,
                                range = selectedRange,
                                changePercent = historyState.changePercent,
                                firstRate = historyState.firstRate,
                                lastRate = historyState.lastRate
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = cardBg,
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("history_trend_explanation")
                    ) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (historyState.forecastSummary != null) {
                                        "🔮 Prognose einfach erklärt"
                                    } else {
                                        "Einfach erklärt"
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = accentColor
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = explanationText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            IconButton(
                                onClick = { showTrendExplanation = false },
                                modifier = Modifier.testTag("close_trend_explanation_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.cd_close_sheet),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Chart body FIRST (above timeframe buttons)
            when (historyState) {
                is HistoricalSeriesState.Loading -> {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(68.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.history_loading),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                is HistoricalSeriesState.OfflineUnavailable -> {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(68.dp)
                            .padding(horizontal = 8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.history_offline_unavailable),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                is HistoricalSeriesState.Error -> {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(68.dp)
                            .padding(horizontal = 8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ShowChart,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = historyState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                is HistoricalSeriesState.Success -> {
                    val points = historyState.points
                    val scrubbedPoint = selectedPointIndex?.let { idx -> points.getOrNull(idx) }

                    val isPositive = historyState.changePercent >= 0.0
                    val lineColor = if (isPositive) {
                        MaterialTheme.colorScheme.secondary
                    } else {
                        MaterialTheme.colorScheme.error
                    }
                    val forecastColor = MaterialTheme.colorScheme.tertiary

                    InteractiveHistoryLineCanvas(
                        points = points,
                        lineColor = lineColor,
                        forecastLineColor = if (historyState.forecastSummary != null) forecastColor else lineColor,
                        gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
                        dotBgColor = MaterialTheme.colorScheme.surface,
                        selectedIndex = selectedPointIndex,
                        onSelectIndex = { selectedPointIndex = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(62.dp)
                    )

                    // Single compact info row: scrubbed point OR StartDate · Tief/Korridor · EndDate
                    if (scrubbedPoint != null) {
                        val readout = if (scrubbedPoint.isForecast) {
                            val dateTxt = CurrencyFormatter.formatHistoryDateFull(scrubbedPoint.dateIso)
                            val rateTxt = CurrencyFormatter.formatUnitRate(scrubbedPoint.rate)
                            val lowTxt = scrubbedPoint.lowerBound?.let { CurrencyFormatter.formatUnitRate(it) }
                            val highTxt = scrubbedPoint.upperBound?.let { CurrencyFormatter.formatUnitRate(it) }
                            if (lowTxt != null && highTxt != null) {
                                "Prognose $dateTxt: ~$rateTxt $targetCode ($lowTxt–$highTxt)"
                            } else {
                                "Prognose $dateTxt: ~$rateTxt $targetCode"
                            }
                        } else {
                            "${CurrencyFormatter.formatHistoryDateFull(scrubbedPoint.dateIso)}: 1 EUR = ${CurrencyFormatter.formatUnitRate(scrubbedPoint.rate)} $targetCode"
                        }
                        Text(
                            text = readout,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val firstLabel = if (historyState.forecastSummary != null) {
                                "-3M · Heute"
                            } else {
                                points.firstOrNull()?.let {
                                    CurrencyFormatter.formatHistoryDateLabel(it.dateIso, selectedRange)
                                }.orEmpty()
                            }
                            val lastLabel = if (historyState.forecastSummary != null) {
                                "+6M"
                            } else {
                                points.lastOrNull()?.let {
                                    CurrencyFormatter.formatHistoryDateLabel(it.dateIso, selectedRange)
                                }.orEmpty()
                            }
                            val centerSummary = if (historyState.forecastSummary != null) {
                                "Korridor ${CurrencyFormatter.formatUnitRate(historyState.minRate)} – ${CurrencyFormatter.formatUnitRate(historyState.maxRate)}"
                            } else {
                                "Tief ${CurrencyFormatter.formatUnitRate(historyState.minRate)} · Hoch ${CurrencyFormatter.formatUnitRate(historyState.maxRate)}"
                            }

                            Text(
                                text = firstLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = centerSummary,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 6.dp)
                            )
                            Text(
                                text = lastLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = if (historyState.forecastSummary != null) {
                                    MaterialTheme.colorScheme.tertiary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                fontWeight = if (historyState.forecastSummary != null) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            }

            // Timeframe selector buttons BELOW the chart graphic (1T, 1W, 1M, 6M, 5J + 🔮 Forecast)
            val forecastCd = stringResource(R.string.cd_history_forecast)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("history_range_selector"),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HistoryRange.entries.forEach { range ->
                    val isSelected = range == selectedRange
                    val isCrystalBall = range == HistoryRange.FORECAST
                    val containerColor = when {
                        isSelected && isCrystalBall -> MaterialTheme.colorScheme.tertiary
                        isSelected -> MaterialTheme.colorScheme.primary
                        isCrystalBall -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f)
                        else -> MaterialTheme.colorScheme.surfaceContainer
                    }
                    val contentColor = when {
                        isSelected && isCrystalBall -> MaterialTheme.colorScheme.onTertiary
                        isSelected -> MaterialTheme.colorScheme.onPrimary
                        isCrystalBall -> MaterialTheme.colorScheme.onTertiaryContainer
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }

                    Surface(
                        onClick = { onSelectRange(range) },
                        shape = RoundedCornerShape(10.dp),
                        color = containerColor,
                        border = if (isCrystalBall && !isSelected) {
                            BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f))
                        } else {
                            null
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag(if (isCrystalBall) "history_range_forecast" else "history_range_${range.shortLabel}")
                            .then(
                                if (isCrystalBall) {
                                    Modifier.semantics { contentDescription = forecastCd }
                                } else {
                                    Modifier
                                }
                            )
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp)
                        ) {
                            Text(
                                text = range.shortLabel,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = if (isCrystalBall) 14.sp else 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                                ),
                                color = contentColor
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun buildPlainLanguageTrendExplanation(
    targetCode: String,
    targetName: String,
    range: HistoryRange,
    changePercent: Double,
    firstRate: Double,
    lastRate: Double
): String {
    val (inPeriod, agoPhrase) = when (range) {
        HistoryRange.ONE_DAY -> "Im letzten Tag" to "gestern"
        HistoryRange.ONE_WEEK -> "In der letzten Woche" to "vor einer Woche"
        HistoryRange.ONE_MONTH -> "Im letzten Monat" to "vor einem Monat"
        HistoryRange.SIX_MONTHS -> "In den letzten 6 Monaten" to "vor 6 Monaten"
        HistoryRange.LONG_TERM -> "In den letzten 5 Jahren" to "vor 5 Jahren"
        HistoryRange.FORECAST -> "In den nächsten 6 Monaten" to "heute"
    }

    val absPctText = CurrencyFormatter.formatPercentChange(abs(changePercent)).removePrefix("+")
    val firstFormatted = CurrencyFormatter.formatUnitRate(firstRate)
    val lastFormatted = CurrencyFormatter.formatUnitRate(lastRate)

    return when {
        changePercent > 0.05 -> {
            "$inPeriod hat der Euro gegenüber dem $targetName ($targetCode) um $absPctText gewonnen. " +
                "Das bedeutet: Heute bekommst du für 1 € rund $absPctText mehr $targetName als $agoPhrase " +
                "($lastFormatted statt damals $firstFormatted $targetCode)."
        }

        changePercent < -0.05 -> {
            "$inPeriod hat der Euro gegenüber dem $targetName ($targetCode) um $absPctText verloren. " +
                "Das bedeutet: ${agoPhrase.replaceFirstChar { it.uppercase() }} bekamst du für 1 € noch mehr $targetName als heute " +
                "($firstFormatted statt heute $lastFormatted $targetCode)."
        }

        else -> {
            "$inPeriod ist der Euro gegenüber dem $targetName ($targetCode) fast unverändert geblieben. " +
                "Du bekommst für 1 € ungefähr genauso viel $targetName wie $agoPhrase (rund $lastFormatted $targetCode)."
        }
    }
}

private fun buildPlainLanguageForecastExplanation(
    targetCode: String,
    targetName: String,
    forecast: ForecastSummary,
    changePercent: Double
): String {
    val absPctText = CurrencyFormatter.formatPercentChange(abs(changePercent)).removePrefix("+")
    val currentTxt = CurrencyFormatter.formatUnitRate(forecast.currentRate)
    val projectedTxt = CurrencyFormatter.formatUnitRate(forecast.projectedRate)
    val lowTxt = CurrencyFormatter.formatUnitRate(forecast.lowerBoundRate)
    val highTxt = CurrencyFormatter.formatUnitRate(forecast.upperBoundRate)

    val directionSentence = when {
        changePercent >= 0.6 ->
            "Auf Basis der echten Kursdaten der letzten 12 Monate zeigt das gedämpfte Trendmodell für die nächsten 6 Monate eine Tendenz von +$absPctText für den Euro gegenüber dem $targetName ($targetCode) – also rund $projectedTxt statt heute $currentTxt $targetCode je 1 €."
        changePercent <= -0.6 ->
            "Auf Basis der echten Kursdaten der letzten 12 Monate zeigt das gedämpfte Trendmodell für die nächsten 6 Monate eine Tendenz von -$absPctText für den Euro gegenüber dem $targetName ($targetCode) – also rund $projectedTxt statt heute $currentTxt $targetCode je 1 €."
        else ->
            "Auf Basis der echten Kursdaten der letzten 12 Monate deutet das Trendmodell für die nächsten 6 Monate auf einen ruhigen Seitwärtstrend um etwa $projectedTxt $targetCode je 1 € hin (heute $currentTxt)."
    }

    return "$directionSentence Typischer statistischer Schwankungsbereich: $lowTxt bis $highTxt $targetCode. " +
        "Hinweis: Wechselkurse hängen stark von Zinsen, Inflation und Weltlage ab – dies ist eine statistische Trend-Schätzung und keine Garantie oder Anlageberatung."
}

@Composable
private fun InteractiveHistoryLineCanvas(
    points: List<HistoricalPoint>,
    lineColor: Color,
    forecastLineColor: Color,
    gridColor: Color,
    dotBgColor: Color,
    selectedIndex: Int?,
    onSelectIndex: (Int?) -> Unit,
    modifier: Modifier = Modifier
) {
    if (points.size < 2) return

    Box(
        modifier = modifier
            .pointerInput(points) {
                detectTapGestures { offset ->
                    val width = size.width.toFloat().coerceAtLeast(1f)
                    val fraction = (offset.x / width).coerceIn(0f, 1f)
                    val idx = (fraction * (points.size - 1)).roundToInt().coerceIn(0, points.lastIndex)
                    onSelectIndex(idx)
                }
            }
            .pointerInput(points) {
                detectHorizontalDragGestures(
                    onDragEnd = { onSelectIndex(null) },
                    onDragCancel = { onSelectIndex(null) }
                ) { change, _ ->
                    val width = size.width.toFloat().coerceAtLeast(1f)
                    val fraction = (change.position.x / width).coerceIn(0f, 1f)
                    val idx = (fraction * (points.size - 1)).roundToInt().coerceIn(0, points.lastIndex)
                    onSelectIndex(idx)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val padTop = 6.dp.toPx()
            val padBottom = 6.dp.toPx()
            val padHorizontal = 6.dp.toPx()
            val usableW = (w - padHorizontal * 2f).coerceAtLeast(1f)
            val usableH = (h - padTop - padBottom).coerceAtLeast(1f)

            val minVal = points.minOf { pt -> minOf(pt.rate, pt.lowerBound ?: pt.rate) }
            val maxVal = points.maxOf { pt -> maxOf(pt.rate, pt.upperBound ?: pt.rate) }
            val rangeVal = (maxVal - minVal).takeIf { it > 1e-12 } ?: (maxVal * 0.02).coerceAtLeast(1e-6)

            fun valueToY(v: Double): Float {
                val normalized = ((v - minVal) / rangeVal).toFloat().coerceIn(0f, 1f)
                return padTop + (1f - normalized) * usableH
            }

            val gridDash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
            listOf(0f, 0.5f, 1f).forEach { frac ->
                val y = padTop + usableH * frac
                drawLine(
                    color = gridColor,
                    start = Offset(padHorizontal, y),
                    end = Offset(w - padHorizontal, y),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = gridDash
                )
            }

            val coords = points.mapIndexed { index, pt ->
                val x = padHorizontal + (index.toFloat() / (points.size - 1)) * usableW
                Offset(x, valueToY(pt.rate))
            }

            val firstForecastIdx = points.indexOfFirst { it.isForecast }
            val hasForecast = firstForecastIdx in 1 until points.size

            if (!hasForecast) {
                val linePath = buildSmoothPath(coords)
                val fillPath = Path().apply {
                    addPath(linePath)
                    lineTo(coords.last().x, h - padBottom + 4.dp.toPx())
                    lineTo(coords.first().x, h - padBottom + 4.dp.toPx())
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            lineColor.copy(alpha = 0.24f),
                            lineColor.copy(alpha = 0.01f)
                        ),
                        startY = padTop,
                        endY = h
                    )
                )
                drawPath(
                    path = linePath,
                    color = lineColor,
                    style = Stroke(
                        width = 2.3.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            } else {
                val splitIdx = firstForecastIdx - 1 // "Aktuell" anchor index
                val pastCoords = coords.subList(0, splitIdx + 1)
                val futureCoords = coords.subList(splitIdx, coords.size)

                // 1. Shaded statistical confidence corridor (±1σ fan) on the forecast side
                val upperPts = (splitIdx until points.size).map { idx ->
                    val pt = points[idx]
                    Offset(coords[idx].x, valueToY(pt.upperBound ?: pt.rate))
                }
                val lowerPts = (splitIdx until points.size).map { idx ->
                    val pt = points[idx]
                    Offset(coords[idx].x, valueToY(pt.lowerBound ?: pt.rate))
                }
                val bandPath = Path().apply {
                    moveTo(upperPts.first().x, upperPts.first().y)
                    for (i in 1 until upperPts.size) {
                        lineTo(upperPts[i].x, upperPts[i].y)
                    }
                    for (i in lowerPts.lastIndex downTo 0) {
                        lineTo(lowerPts[i].x, lowerPts[i].y)
                    }
                    close()
                }
                drawPath(
                    path = bandPath,
                    color = forecastLineColor.copy(alpha = 0.18f)
                )
                drawPath(
                    path = buildSmoothPath(upperPts),
                    color = forecastLineColor.copy(alpha = 0.35f),
                    style = Stroke(width = 1.dp.toPx())
                )
                drawPath(
                    path = buildSmoothPath(lowerPts),
                    color = forecastLineColor.copy(alpha = 0.35f),
                    style = Stroke(width = 1.dp.toPx())
                )

                // 2. Vertical "Heute" divider
                val splitX = coords[splitIdx].x
                drawLine(
                    color = forecastLineColor.copy(alpha = 0.55f),
                    start = Offset(splitX, padTop),
                    end = Offset(splitX, h - padBottom),
                    strokeWidth = 1.2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f)
                )

                // 3. Solid historical curve (left)
                if (pastCoords.size >= 2) {
                    val pastPath = buildSmoothPath(pastCoords)
                    drawPath(
                        path = pastPath,
                        color = lineColor.copy(alpha = 0.85f),
                        style = Stroke(
                            width = 2.1.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }

                // 4. Dashed forecast trend curve (right)
                if (futureCoords.size >= 2) {
                    val futurePath = buildSmoothPath(futureCoords)
                    drawPath(
                        path = futurePath,
                        color = forecastLineColor,
                        style = Stroke(
                            width = 2.4.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 7f), 0f)
                        )
                    )
                }
            }

            val highlightIdx = selectedIndex?.coerceIn(0, coords.lastIndex) ?: coords.lastIndex
            val highlightPt = coords[highlightIdx]
            val activeDotColor = if (points[highlightIdx].isForecast) forecastLineColor else lineColor

            if (selectedIndex != null) {
                drawLine(
                    color = activeDotColor.copy(alpha = 0.55f),
                    start = Offset(highlightPt.x, padTop),
                    end = Offset(highlightPt.x, h - padBottom),
                    strokeWidth = 1.2.dp.toPx(),
                    pathEffect = gridDash
                )
            }

            drawCircle(
                color = activeDotColor.copy(alpha = 0.22f),
                radius = 8.5.dp.toPx(),
                center = highlightPt
            )
            drawCircle(
                color = dotBgColor,
                radius = 5.dp.toPx(),
                center = highlightPt
            )
            drawCircle(
                color = activeDotColor,
                radius = 3.5.dp.toPx(),
                center = highlightPt
            )
        }
    }
}

private fun buildSmoothPath(coords: List<Offset>): Path {
    return Path().apply {
        if (coords.isEmpty()) return@apply
        moveTo(coords.first().x, coords.first().y)
        for (i in 1 until coords.size) {
            val prev = coords[i - 1]
            val curr = coords[i]
            val midX = (prev.x + curr.x) / 2f
            cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
        }
    }
}
