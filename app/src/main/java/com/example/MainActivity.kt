package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CurrencyExchange
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.CashDatabase
import com.example.data.local.UserPreferencesStore
import com.example.data.network.ConnectivityObserver
import com.example.data.repository.CurrencyRepository
import com.example.ui.CashViewModel
import com.example.ui.PickerTarget
import com.example.ui.components.CurrencyPickerSheet
import com.example.ui.components.WorldTravelerHeader
import com.example.ui.screens.ConverterScreen
import com.example.ui.screens.CurrenciesScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.theme.CashInternationalTheme

enum class AppDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    CONVERTER(
        route = "converter",
        labelRes = R.string.nav_converter,
        selectedIcon = Icons.Rounded.CurrencyExchange,
        unselectedIcon = Icons.Outlined.CurrencyExchange
    ),
    FAVORITES(
        route = "favorites",
        labelRes = R.string.nav_favorites,
        selectedIcon = Icons.Rounded.Star,
        unselectedIcon = Icons.Outlined.StarOutline
    ),
    CURRENCIES(
        route = "currencies",
        labelRes = R.string.nav_currencies,
        selectedIcon = Icons.Rounded.Public,
        unselectedIcon = Icons.Outlined.Public
    )
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = CashDatabase.getInstance(applicationContext)
        val prefsStore = UserPreferencesStore(applicationContext)
        val connectivityObserver = ConnectivityObserver(applicationContext)
        val repository = CurrencyRepository(
            dao = database.currencyRateDao(),
            historicalDao = database.historicalRateDao(),
            prefs = prefsStore,
            connectivityObserver = connectivityObserver
        )

        setContent {
            CashInternationalTheme {
                val viewModel: CashViewModel = viewModel(
                    factory = CashViewModel.factory(repository)
                )
                CashInternationalApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun CashInternationalApp(viewModel: CashViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var currentDestination by rememberSaveable { mutableStateOf(AppDestination.CONVERTER) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.snackbarMessage) {
        val message = uiState.snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.clearSnackbarMessage()
    }

    if (currentDestination != AppDestination.CONVERTER) {
        BackHandler {
            currentDestination = AppDestination.CONVERTER
        }
    }

    val topGlowPrimary = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
    val topGlowSecondary = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.16f)
    val baseBg = MaterialTheme.colorScheme.background

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(color = baseBg)
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(topGlowPrimary, topGlowSecondary, baseBg),
                        startY = 0f,
                        endY = size.height * 0.42f
                    )
                )
            }
    ) {
        val useNavRail = maxWidth >= 680.dp

        Scaffold(
            containerColor = androidx.compose.ui.graphics.Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 4.dp
                    ) {
                        AppDestination.entries.forEach { dest ->
                            val selected = currentDestination == dest
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentDestination = dest },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag("nav_${dest.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                        modifier = Modifier
                            .fillMaxHeight()
                            .statusBarsPadding()
                    ) {
                        AppDestination.entries.forEach { dest ->
                            val selected = currentDestination == dest
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentDestination = dest },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag("nav_${dest.route}")
                            )
                        }
                    }
                }

                Column(modifier = Modifier.fillMaxSize()) {
                    WorldTravelerHeader(
                        isOfflineEffective = uiState.isOfflineEffective,
                        isSyncing = uiState.isSyncing,
                        lastSyncMillis = uiState.lastSyncMillis,
                        onRefreshClick = viewModel::onManualRefresh,
                        onStatusClick = { currentDestination = AppDestination.CURRENCIES }
                    )

                    Box(modifier = Modifier.weight(1f)) {
                        Crossfade(
                            targetState = currentDestination,
                            label = "destination_crossfade"
                        ) { destination ->
                            when (destination) {
                                AppDestination.CONVERTER -> ConverterScreen(
                                    uiState = uiState,
                                    onDigitPressed = viewModel::onDigitPressed,
                                    onBackspace = viewModel::onBackspace,
                                    onClear = viewModel::onClear,
                                    onSwapCurrencies = viewModel::onSwapCurrencies,
                                    onOpenPicker = viewModel::openCurrencyPicker,
                                    onQuickSelectFavorite = viewModel::onQuickSelectFavorite,
                                    onSelectHistoryRange = viewModel::onSelectHistoryRange,
                                    onCopiedResult = { copiedText ->
                                        viewModel.showMessage("Betrag kopiert: $copiedText")
                                    }
                                )

                                AppDestination.FAVORITES -> FavoritesScreen(
                                    uiState = uiState,
                                    convertFromBase = viewModel::convertFromBase,
                                    rateRelativeToBase = viewModel::rateRelativeToBase,
                                    onSelectQuickAmount = viewModel::onQuickPresetAmount,
                                    onFavoriteCardClick = { code ->
                                        viewModel.onQuickSelectFavorite(code)
                                        currentDestination = AppDestination.CONVERTER
                                    },
                                    onToggleFavorite = viewModel::onToggleFavorite,
                                    onMoveFavorite = viewModel::onMoveFavorite,
                                    onNavigateToDirectory = {
                                        currentDestination = AppDestination.CURRENCIES
                                    }
                                )

                                AppDestination.CURRENCIES -> CurrenciesScreen(
                                    uiState = uiState,
                                    rateRelativeToBase = viewModel::rateRelativeToBase,
                                    onSearchQueryChange = viewModel::onSearchQueryChange,
                                    onSelectFilter = viewModel::onSelectFilter,
                                    onToggleFavorite = viewModel::onToggleFavorite,
                                    onCurrencyClick = { code ->
                                        viewModel.onQuickSelectFavorite(code)
                                        currentDestination = AppDestination.CONVERTER
                                    },
                                    onToggleManualOffline = viewModel::onToggleManualOffline,
                                    onToggleAutoUpdate = viewModel::onToggleAutoUpdate,
                                    onRefreshNow = viewModel::onManualRefresh
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val activePicker = uiState.activePickerTarget
    if (activePicker != null) {
        val sheetTitle = if (activePicker == PickerTarget.FROM) {
            stringResource(R.string.label_from_currency)
        } else {
            stringResource(R.string.label_to_currency)
        }
        val selectedCode = if (activePicker == PickerTarget.FROM) {
            uiState.fromCurrency?.info?.code
        } else {
            uiState.toCurrency?.info?.code
        }
        CurrencyPickerSheet(
            title = sheetTitle,
            currencies = uiState.allCurrencies,
            selectedCode = selectedCode,
            onSelectCurrency = viewModel::onSelectCurrency,
            onToggleFavorite = viewModel::onToggleFavorite,
            onDismiss = viewModel::closeCurrencyPicker
        )
    }
}
