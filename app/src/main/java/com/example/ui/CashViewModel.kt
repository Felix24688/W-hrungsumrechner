package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.CurrencyItem
import com.example.data.model.CurrencyRegion
import com.example.data.model.HistoricalSeriesState
import com.example.data.model.HistoryRange
import com.example.data.repository.CurrencyRepository
import com.example.data.repository.SyncResult
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class CurrencyFilter {
    ALL,
    FAVORITES,
    HIGH_MAGNITUDE,
    EUROPE,
    ASIA,
    AMERICAS,
    OTHER
}

enum class PickerTarget {
    FROM,
    TO
}

data class CashUiState(
    val allCurrencies: List<CurrencyItem> = emptyList(),
    val favoriteCurrencies: List<CurrencyItem> = emptyList(),
    val filteredCurrencies: List<CurrencyItem> = emptyList(),
    val fromCurrency: CurrencyItem? = null,
    val toCurrency: CurrencyItem? = null,
    val rawInput: String = "100",
    val parsedInputAmount: Double = 100.0,
    val convertedAmount: Double = 0.0,
    val unitRate: Double = 1.0,
    val inverseUnitRate: Double = 1.0,
    val chartTargetCurrency: CurrencyItem? = null,
    val selectedHistoryRange: HistoryRange = HistoryRange.ONE_MONTH,
    val historyState: HistoricalSeriesState = HistoricalSeriesState.Loading,
    val isNetworkAvailable: Boolean = false,
    val manualOfflineMode: Boolean = false,
    val autoUpdateEnabled: Boolean = true,
    val isSyncing: Boolean = false,
    val lastSyncMillis: Long = 0L,
    val lastSyncSource: String = "",
    val searchQuery: String = "",
    val selectedFilter: CurrencyFilter = CurrencyFilter.ALL,
    val activePickerTarget: PickerTarget? = null,
    val snackbarMessage: String? = null
) {
    val isOfflineEffective: Boolean
        get() = manualOfflineMode || !isNetworkAvailable

    val hasHighMagnitudeSelected: Boolean
        get() = fromCurrency?.info?.isHighMagnitude == true || toCurrency?.info?.isHighMagnitude == true
}

private data class LocalUiInputState(
    val rawInput: String = "100",
    val isSyncing: Boolean = false,
    val searchQuery: String = "",
    val selectedFilter: CurrencyFilter = CurrencyFilter.ALL,
    val activePickerTarget: PickerTarget? = null,
    val selectedHistoryRange: HistoryRange = HistoryRange.ONE_MONTH,
    val snackbarMessage: String? = null
)

private data class HistoryRequestKey(
    val targetCode: String,
    val range: HistoryRange,
    val currentEurToTargetRate: Double?,
    val isOnline: Boolean,
    val manualOfflineMode: Boolean
)

class CashViewModel(
    private val repository: CurrencyRepository
) : ViewModel() {

    private val localState = MutableStateFlow(LocalUiInputState())
    private val historyStateFlow = MutableStateFlow<HistoricalSeriesState>(HistoricalSeriesState.Loading)
    private var previousOnlineState: Boolean? = null

    val uiState: StateFlow<CashUiState> = combine(
        repository.currenciesFlow,
        repository.settingsFlow,
        repository.isNetworkAvailableFlow,
        localState,
        historyStateFlow
    ) { currencies, settings, isOnline, local, historyState ->
        val byCode = currencies.associateBy { it.info.code }
        val fromItem = byCode[settings.fromCurrency]
            ?: currencies.firstOrNull { it.info.code == "EUR" }
            ?: currencies.firstOrNull()
        val toItem = byCode[settings.toCurrency]
            ?: currencies.firstOrNull { it.info.code == "USD" }
            ?: currencies.lastOrNull()

        val parsedAmount = local.rawInput.toDoubleOrNull() ?: 0.0
        val unitRate = if (fromItem != null && toItem != null && fromItem.ratePerUsd > 0.0) {
            toItem.ratePerUsd / fromItem.ratePerUsd
        } else {
            1.0
        }
        val inverseUnitRate = if (unitRate > 0.0) 1.0 / unitRate else 1.0
        val converted = parsedAmount * unitRate

        val chartTarget = when {
            fromItem?.info?.code == "EUR" -> toItem
            toItem?.info?.code == "EUR" -> fromItem
            else -> toItem ?: byCode["USD"]
        }

        val favorites = currencies
            .filter { it.isFavorite }
            .sortedWith(compareBy<CurrencyItem> { it.favoriteOrder }.thenBy { it.info.code })

        val filtered = filterCurrencies(
            currencies = currencies,
            query = local.searchQuery,
            filter = local.selectedFilter
        )

        CashUiState(
            allCurrencies = currencies,
            favoriteCurrencies = favorites,
            filteredCurrencies = filtered,
            fromCurrency = fromItem,
            toCurrency = toItem,
            rawInput = local.rawInput,
            parsedInputAmount = parsedAmount,
            convertedAmount = converted,
            unitRate = unitRate,
            inverseUnitRate = inverseUnitRate,
            chartTargetCurrency = chartTarget,
            selectedHistoryRange = local.selectedHistoryRange,
            historyState = historyState,
            isNetworkAvailable = isOnline,
            manualOfflineMode = settings.manualOfflineMode,
            autoUpdateEnabled = settings.autoUpdateEnabled,
            isSyncing = local.isSyncing,
            lastSyncMillis = settings.lastSyncMillis,
            lastSyncSource = settings.lastSyncSource,
            searchQuery = local.searchQuery,
            selectedFilter = local.selectedFilter,
            activePickerTarget = local.activePickerTarget,
            snackbarMessage = local.snackbarMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = CashUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
        observeAutoSync()
        observeHistoricalChart()
    }

    private fun observeAutoSync() {
        viewModelScope.launch {
            combine(
                repository.isNetworkAvailableFlow,
                repository.settingsFlow
            ) { isOnline, settings ->
                AutoSyncTrigger(
                    isOnline = isOnline,
                    autoUpdateEnabled = settings.autoUpdateEnabled,
                    manualOfflineMode = settings.manualOfflineMode,
                    lastSyncMillis = settings.lastSyncMillis
                )
            }
                .distinctUntilChanged { old, new ->
                    old.isOnline == new.isOnline &&
                        old.autoUpdateEnabled == new.autoUpdateEnabled &&
                        old.manualOfflineMode == new.manualOfflineMode
                }
                .collect { trigger ->
                    val becameOnline = previousOnlineState == false && trigger.isOnline
                    val initialOnline = previousOnlineState == null && trigger.isOnline
                    previousOnlineState = trigger.isOnline

                    if (trigger.isOnline && trigger.autoUpdateEnabled && !trigger.manualOfflineMode) {
                        val isStale = System.currentTimeMillis() - trigger.lastSyncMillis > AUTO_SYNC_INTERVAL_MS
                        if (becameOnline || (initialOnline && isStale)) {
                            performSync(showSuccessToast = becameOnline)
                        }
                    }
                }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeHistoricalChart() {
        viewModelScope.launch {
            combine(
                repository.currenciesFlow,
                repository.settingsFlow,
                repository.isNetworkAvailableFlow,
                localState.map { it.selectedHistoryRange }.distinctUntilChanged()
            ) { currencies, settings, isOnline, range ->
                val byCode = currencies.associateBy { it.info.code }
                val fromCode = settings.fromCurrency
                val toCode = settings.toCurrency
                val targetCode = when {
                    fromCode == "EUR" -> toCode
                    toCode == "EUR" -> fromCode
                    else -> toCode
                }.ifBlank { "USD" }

                val eurItem = byCode["EUR"]
                val targetItem = byCode[targetCode]
                val eurToTarget = if (eurItem != null && targetItem != null && eurItem.ratePerUsd > 0.0) {
                    targetItem.ratePerUsd / eurItem.ratePerUsd
                } else {
                    null
                }

                HistoryRequestKey(
                    targetCode = targetCode,
                    range = range,
                    currentEurToTargetRate = eurToTarget,
                    isOnline = isOnline,
                    manualOfflineMode = settings.manualOfflineMode
                )
            }
                .distinctUntilChanged { old, new ->
                    old.targetCode == new.targetCode &&
                        old.range == new.range &&
                        old.isOnline == new.isOnline &&
                        old.manualOfflineMode == new.manualOfflineMode
                }
                .collectLatest { req ->
                    if (req.targetCode == "EUR") return@collectLatest
                    historyStateFlow.value = HistoricalSeriesState.Loading
                    historyStateFlow.value = repository.fetchEurHistoricalSeries(
                        targetCode = req.targetCode,
                        range = req.range,
                        currentEurToTargetRate = req.currentEurToTargetRate,
                        manualOfflineMode = req.manualOfflineMode
                    )
                }
        }
    }

    fun onSelectHistoryRange(range: HistoryRange) {
        localState.update { it.copy(selectedHistoryRange = range) }
    }

    fun onDigitPressed(token: String) {
        localState.update { state ->
            val current = state.rawInput
            val updated = when (token) {
                "000" -> {
                    when {
                        current == "0" -> "1000"
                        current.contains(".") -> current
                        current.length + 3 <= MAX_INTEGER_DIGITS -> current + "000"
                        else -> current
                    }
                }
                "." -> {
                    if (current.contains(".")) current else "$current."
                }
                else -> {
                    val parts = current.split(".")
                    if (parts.size == 2) {
                        if (parts[1].length < MAX_DECIMAL_DIGITS) current + token else current
                    } else {
                        when {
                            current == "0" -> token
                            current.length < MAX_INTEGER_DIGITS -> current + token
                            else -> current
                        }
                    }
                }
            }
            state.copy(rawInput = updated)
        }
    }

    fun onBackspace() {
        localState.update { state ->
            val current = state.rawInput
            val updated = if (current.length <= 1) "0" else current.dropLast(1)
            state.copy(rawInput = updated)
        }
    }

    fun onClear() {
        localState.update { it.copy(rawInput = "0") }
    }

    fun onQuickPresetAmount(amount: String) {
        localState.update { it.copy(rawInput = amount) }
    }

    fun onSwapCurrencies() {
        val current = uiState.value
        val from = current.fromCurrency?.info?.code ?: return
        val to = current.toCurrency?.info?.code ?: return
        viewModelScope.launch {
            repository.setSelectedCurrencies(from = to, to = from)
        }
    }

    fun openCurrencyPicker(target: PickerTarget) {
        localState.update { it.copy(activePickerTarget = target) }
    }

    fun closeCurrencyPicker() {
        localState.update { it.copy(activePickerTarget = null) }
    }

    fun onSelectCurrency(code: String) {
        val target = localState.value.activePickerTarget ?: return
        val current = uiState.value
        val currentFrom = current.fromCurrency?.info?.code ?: "EUR"
        val currentTo = current.toCurrency?.info?.code ?: "USD"

        val (newFrom, newTo) = when (target) {
            PickerTarget.FROM -> if (code == currentTo) code to currentFrom else code to currentTo
            PickerTarget.TO -> if (code == currentFrom) currentTo to code else currentFrom to code
        }

        localState.update { it.copy(activePickerTarget = null) }
        viewModelScope.launch {
            repository.setSelectedCurrencies(newFrom, newTo)
        }
    }

    fun onQuickSelectFavorite(code: String) {
        val current = uiState.value
        val currentFrom = current.fromCurrency?.info?.code ?: "EUR"
        val currentTo = current.toCurrency?.info?.code ?: "USD"

        if (code == currentTo) return
        val (newFrom, newTo) = if (code == currentFrom) {
            currentTo to currentFrom
        } else {
            currentFrom to code
        }
        viewModelScope.launch {
            repository.setSelectedCurrencies(newFrom, newTo)
        }
    }

    fun onToggleFavorite(code: String) {
        val item = uiState.value.allCurrencies.find { it.info.code == code } ?: return
        viewModelScope.launch {
            repository.toggleFavorite(code = code, currentlyFavorite = item.isFavorite)
        }
    }

    fun onMoveFavorite(fromIndex: Int, toIndex: Int) {
        val favorites = uiState.value.favoriteCurrencies
        if (fromIndex !in favorites.indices || toIndex !in favorites.indices || fromIndex == toIndex) {
            return
        }
        val reordered = favorites.map { it.info.code }.toMutableList()
        val moved = reordered.removeAt(fromIndex)
        reordered.add(toIndex, moved)
        viewModelScope.launch {
            repository.reorderFavorites(reordered)
        }
    }

    fun onManualRefresh() {
        val state = uiState.value
        if (state.manualOfflineMode) {
            localState.update {
                it.copy(snackbarMessage = "Offline-Modus ist aktiv. Deaktiviere ihn für Live-Kurse.")
            }
            return
        }
        viewModelScope.launch {
            performSync(showSuccessToast = true)
            // Also refresh currently visible historical series
            val targetCode = uiState.value.chartTargetCurrency?.info?.code
            if (targetCode != null && targetCode != "EUR") {
                val eurItem = uiState.value.allCurrencies.find { it.info.code == "EUR" }
                val targetItem = uiState.value.allCurrencies.find { it.info.code == targetCode }
                val rate = if (eurItem != null && targetItem != null && eurItem.ratePerUsd > 0.0) {
                    targetItem.ratePerUsd / eurItem.ratePerUsd
                } else {
                    null
                }
                historyStateFlow.value = repository.fetchEurHistoricalSeries(
                    targetCode = targetCode,
                    range = uiState.value.selectedHistoryRange,
                    currentEurToTargetRate = rate,
                    manualOfflineMode = false
                )
            }
        }
    }

    fun onToggleManualOffline(enabled: Boolean) {
        viewModelScope.launch {
            repository.setManualOfflineMode(enabled)
            if (!enabled && uiState.value.isNetworkAvailable && uiState.value.autoUpdateEnabled) {
                performSync(showSuccessToast = true)
            }
        }
    }

    fun onToggleAutoUpdate(enabled: Boolean) {
        viewModelScope.launch {
            repository.setAutoUpdateEnabled(enabled)
        }
    }

    fun onSearchQueryChange(query: String) {
        localState.update { it.copy(searchQuery = query) }
    }

    fun onSelectFilter(filter: CurrencyFilter) {
        localState.update { it.copy(selectedFilter = filter) }
    }

    fun showMessage(message: String) {
        localState.update { it.copy(snackbarMessage = message) }
    }

    fun clearSnackbarMessage() {
        localState.update { it.copy(snackbarMessage = null) }
    }

    fun convertFromBase(target: CurrencyItem): Double {
        val from = uiState.value.fromCurrency ?: return 0.0
        if (from.ratePerUsd <= 0.0) return 0.0
        return uiState.value.parsedInputAmount * (target.ratePerUsd / from.ratePerUsd)
    }

    fun rateRelativeToBase(target: CurrencyItem): Double {
        val from = uiState.value.fromCurrency ?: return 1.0
        if (from.ratePerUsd <= 0.0) return 1.0
        return target.ratePerUsd / from.ratePerUsd
    }

    private suspend fun performSync(showSuccessToast: Boolean) {
        if (localState.value.isSyncing) return
        localState.update { it.copy(isSyncing = true) }
        val result = repository.refreshExchangeRates()
        localState.update { state ->
            val msg = when (result) {
                is SyncResult.Success -> if (showSuccessToast) "Wechselkurse aktuell geladen" else state.snackbarMessage
                is SyncResult.Offline -> if (showSuccessToast) "Offline-Modus: Gespeicherte Kurse aktiv" else state.snackbarMessage
                is SyncResult.Error -> if (showSuccessToast) "Offline-Kurse aktiv (${result.message})" else state.snackbarMessage
            }
            state.copy(isSyncing = false, snackbarMessage = msg)
        }
    }

    private fun filterCurrencies(
        currencies: List<CurrencyItem>,
        query: String,
        filter: CurrencyFilter
    ): List<CurrencyItem> {
        val trimmed = query.trim().lowercase()
        return currencies.filter { item ->
            val matchesFilter = when (filter) {
                CurrencyFilter.ALL -> true
                CurrencyFilter.FAVORITES -> item.isFavorite
                CurrencyFilter.HIGH_MAGNITUDE -> item.info.isHighMagnitude
                CurrencyFilter.EUROPE -> item.info.region == CurrencyRegion.EUROPE
                CurrencyFilter.ASIA -> item.info.region == CurrencyRegion.ASIA
                CurrencyFilter.AMERICAS -> item.info.region == CurrencyRegion.AMERICAS
                CurrencyFilter.OTHER -> item.info.region == CurrencyRegion.OTHER
            }
            val matchesQuery = trimmed.isEmpty() ||
                item.info.code.lowercase().contains(trimmed) ||
                item.info.nameDe.lowercase().contains(trimmed) ||
                item.info.countryDe.lowercase().contains(trimmed) ||
                item.info.symbol.lowercase().contains(trimmed)

            matchesFilter && matchesQuery
        }
    }

    private data class AutoSyncTrigger(
        val isOnline: Boolean,
        val autoUpdateEnabled: Boolean,
        val manualOfflineMode: Boolean,
        val lastSyncMillis: Long
    )

    companion object {
        private const val MAX_INTEGER_DIGITS = 12
        private const val MAX_DECIMAL_DIGITS = 4
        private const val AUTO_SYNC_INTERVAL_MS = 15 * 60 * 1000L

        fun factory(repository: CurrencyRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return CashViewModel(repository) as T
                }
            }
    }
}
