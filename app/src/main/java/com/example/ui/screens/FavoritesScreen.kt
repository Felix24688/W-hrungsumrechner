package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CurrencyItem
import com.example.ui.CashUiState
import com.example.ui.components.FlagBadge
import com.example.util.CurrencyFormatter

private val QUICK_PRESET_AMOUNTS = listOf(
    "10" to "10",
    "50" to "50",
    "100" to "100",
    "500" to "500",
    "1000" to "1.000",
    "10000" to "10.000",
    "100000" to "100.000"
)

@Composable
fun FavoritesScreen(
    uiState: CashUiState,
    convertFromBase: (CurrencyItem) -> Double,
    rateRelativeToBase: (CurrencyItem) -> Double,
    onSelectQuickAmount: (String) -> Unit,
    onFavoriteCardClick: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onMoveFavorite: (fromIndex: Int, toIndex: Int) -> Unit,
    onNavigateToDirectory: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isReorderMode by rememberSaveable { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current

    if (uiState.favoriteCurrencies.size < 2 && isReorderMode) {
        isReorderMode = false
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "favorites_hero") {
                BaseAmountHeroCard(
                    uiState = uiState,
                    onSelectQuickAmount = onSelectQuickAmount
                )
            }

            if (uiState.favoriteCurrencies.isEmpty()) {
                item(key = "favorites_empty") {
                    FavoritesEmptyState(onAddClick = onNavigateToDirectory)
                }
            } else {
                item(key = "favorites_section_title") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp, bottom = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.favorites_header_title),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = stringResource(R.string.favorites_header_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (uiState.favoriteCurrencies.size >= 2) {
                                    Surface(
                                        onClick = { isReorderMode = !isReorderMode },
                                        shape = RoundedCornerShape(50),
                                        color = if (isReorderMode) {
                                            MaterialTheme.colorScheme.secondary
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerHigh
                                        },
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("favorites_sort_toggle_button")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 12.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isReorderMode) Icons.Rounded.Check else Icons.Rounded.SwapVert,
                                                contentDescription = null,
                                                tint = if (isReorderMode) {
                                                    MaterialTheme.colorScheme.onSecondary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                },
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = if (isReorderMode) {
                                                    stringResource(R.string.action_done_sorting)
                                                } else {
                                                    stringResource(R.string.action_sort_favorites)
                                                },
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (isReorderMode) {
                                                    MaterialTheme.colorScheme.onSecondary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                }
                                            )
                                        }
                                    }
                                }

                                Surface(
                                    onClick = onNavigateToDirectory,
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("favorites_add_currency_button")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 12.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Neu",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                            }
                        }

                        AnimatedVisibility(visible = isReorderMode) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = stringResource(R.string.favorites_sort_hint),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }

                itemsIndexed(
                    items = uiState.favoriteCurrencies,
                    key = { _, item -> item.info.code }
                ) { index, item ->
                    val isBase = item.info.code == uiState.fromCurrency?.info?.code
                    val converted = convertFromBase(item)
                    val unitRate = rateRelativeToBase(item)
                    FavoriteCurrencyCard(
                        item = item,
                        positionNumber = index + 1,
                        canMoveUp = index > 0,
                        canMoveDown = index < uiState.favoriteCurrencies.lastIndex,
                        isReorderMode = isReorderMode,
                        baseCode = uiState.fromCurrency?.info?.code ?: "EUR",
                        isBaseCurrency = isBase,
                        convertedAmount = converted,
                        unitRate = unitRate,
                        onClick = {
                            if (!isReorderMode) {
                                onFavoriteCardClick(item.info.code)
                            }
                        },
                        onMoveUp = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onMoveFavorite(index, index - 1)
                        },
                        onMoveDown = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onMoveFavorite(index, index + 1)
                        },
                        onRemoveFavorite = { onToggleFavorite(item.info.code) },
                        modifier = Modifier.animateItem()
                    )
                }

                item(key = "bottom_spacer") {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun BaseAmountHeroCard(
    uiState: CashUiState,
    onSelectQuickAmount: (String) -> Unit
) {
    val from = uiState.fromCurrency
    val formattedBase = CurrencyFormatter.formatEditableInput(uiState.rawInput)

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FlagBadge(
                        flagEmoji = from?.info?.flagEmoji ?: "🇪🇺",
                        currencyCode = from?.info?.code ?: "EUR",
                        size = 42.dp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.favorites_base_amount_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f)
                        )
                        Text(
                            text = "${from?.info?.code ?: "EUR"} · ${from?.info?.nameDe ?: "Euro"}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "$formattedBase ${from?.info?.symbol.orEmpty()}".trim(),
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.onPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(14.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(QUICK_PRESET_AMOUNTS, key = { it.first }) { (rawVal, label) ->
                    val selected = uiState.rawInput == rawVal
                    Surface(
                        onClick = { onSelectQuickAmount(rawVal) },
                        shape = RoundedCornerShape(50),
                        color = if (selected) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f)
                        },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("preset_amount_$rawVal")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FavoriteCurrencyCard(
    item: CurrencyItem,
    positionNumber: Int,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    isReorderMode: Boolean,
    baseCode: String,
    isBaseCurrency: Boolean,
    convertedAmount: Double,
    unitRate: Double,
    onClick: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemoveFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val formattedValue = CurrencyFormatter.formatConvertedAmount(
        value = convertedAmount,
        isHighMagnitude = item.info.isHighMagnitude
    )

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (isBaseCurrency) {
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            width = if (isBaseCurrency || isReorderMode) 1.5.dp else 1.dp,
            color = when {
                isReorderMode -> MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                isBaseCurrency -> MaterialTheme.colorScheme.secondary
                else -> MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("favorite_card_${item.info.code}")
            .clip(RoundedCornerShape(20.dp))
            .clickable(enabled = !isReorderMode, onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 6.dp)
        ) {
            if (isReorderMode) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(28.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = positionNumber.toString(),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
            }

            FlagBadge(
                flagEmoji = item.info.flagEmoji,
                currencyCode = item.info.code,
                size = 42.dp,
                highlighted = isBaseCurrency
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = item.info.code,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (isBaseCurrency) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.secondary
                        ) {
                            Text(
                                text = "BASIS",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                Text(
                    text = item.info.nameDe,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!isReorderMode) {
                    Text(
                        text = CurrencyFormatter.formatSmartPairEquality(
                            fromCode = baseCode,
                            toCode = item.info.code,
                            unitRate = unitRate
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            if (isReorderMode) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onMoveUp,
                        enabled = canMoveUp,
                        modifier = Modifier.testTag("favorite_move_up_${item.info.code}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowUp,
                            contentDescription = stringResource(R.string.cd_move_favorite_up),
                            tint = if (canMoveUp) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            },
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    IconButton(
                        onClick = onMoveDown,
                        enabled = canMoveDown,
                        modifier = Modifier.testTag("favorite_move_down_${item.info.code}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = stringResource(R.string.cd_move_favorite_down),
                            tint = if (canMoveDown) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            },
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            } else {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "$formattedValue ${item.info.symbol}".trim(),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = MaterialTheme.typography.titleLarge.fontFamily
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                }

                IconButton(
                    onClick = onRemoveFavorite,
                    modifier = Modifier.testTag("favorite_star_${item.info.code}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = stringResource(R.string.cd_remove_favorite),
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun FavoritesEmptyState(onAddClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.StarOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.size(48.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.favorites_empty_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.favorites_empty_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onAddClick,
                modifier = Modifier.testTag("empty_favorites_add_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.favorites_add_action))
            }
        }
    }
}
