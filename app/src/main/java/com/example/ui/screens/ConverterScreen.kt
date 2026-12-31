package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription as semanticsContentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.CurrencyItem
import com.example.data.model.HistoryRange
import com.example.ui.CashUiState
import com.example.ui.PickerTarget
import com.example.ui.components.EurHistoryChartCard
import com.example.ui.components.FlagBadge
import com.example.util.CurrencyFormatter

@Composable
fun ConverterScreen(
    uiState: CashUiState,
    onDigitPressed: (String) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onSwapCurrencies: () -> Unit,
    onOpenPicker: (PickerTarget) -> Unit,
    onQuickSelectFavorite: (String) -> Unit,
    onSelectHistoryRange: (HistoryRange) -> Unit,
    onCopiedResult: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboardManager = LocalClipboardManager.current
    val haptic = LocalHapticFeedback.current

    val formattedInput = remember(uiState.rawInput) {
        CurrencyFormatter.formatEditableInput(uiState.rawInput)
    }
    val formattedOutput = remember(uiState.convertedAmount, uiState.toCurrency) {
        CurrencyFormatter.formatConvertedAmount(
            value = uiState.convertedAmount,
            isHighMagnitude = uiState.toCurrency?.info?.isHighMagnitude == true
        )
    }

    val copyResultAction = {
        val toCode = uiState.toCurrency?.info?.code.orEmpty()
        val copyText = "$formattedOutput $toCode".trim()
        clipboardManager.setText(AnnotatedString(copyText))
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        onCopiedResult(copyText)
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWideLayout = maxWidth >= 680.dp

        if (isWideLayout) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier
                        .weight(1.15f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickFavoritesStrip(
                        favorites = uiState.favoriteCurrencies,
                        activeToCode = uiState.toCurrency?.info?.code,
                        onSelectFavorite = onQuickSelectFavorite
                    )
                    ConverterCardStack(
                        uiState = uiState,
                        formattedInput = formattedInput,
                        formattedOutput = formattedOutput,
                        onSwapCurrencies = onSwapCurrencies,
                        onOpenPicker = onOpenPicker,
                        onCopyResult = copyResultAction
                    )
                    ExchangeRateDualRow(uiState = uiState)
                    EurHistoryChartCard(
                        targetCurrency = uiState.chartTargetCurrency,
                        selectedRange = uiState.selectedHistoryRange,
                        historyState = uiState.historyState,
                        onSelectRange = onSelectHistoryRange
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }

                Column(
                    modifier = Modifier
                        .weight(0.85f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.Center
                ) {
                    CurrencyNumpad(
                        highlightTripleZero = uiState.hasHighMagnitudeSelected,
                        onDigitPressed = onDigitPressed,
                        onBackspace = onBackspace,
                        onClear = onClear,
                        onSwap = onSwapCurrencies,
                        onCopy = copyResultAction
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickFavoritesStrip(
                        favorites = uiState.favoriteCurrencies,
                        activeToCode = uiState.toCurrency?.info?.code,
                        onSelectFavorite = onQuickSelectFavorite
                    )
                    ConverterCardStack(
                        uiState = uiState,
                        formattedInput = formattedInput,
                        formattedOutput = formattedOutput,
                        onSwapCurrencies = onSwapCurrencies,
                        onOpenPicker = onOpenPicker,
                        onCopyResult = copyResultAction
                    )
                    ExchangeRateDualRow(uiState = uiState)
                    EurHistoryChartCard(
                        targetCurrency = uiState.chartTargetCurrency,
                        selectedRange = uiState.selectedHistoryRange,
                        historyState = uiState.historyState,
                        onSelectRange = onSelectHistoryRange
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                CurrencyNumpad(
                    highlightTripleZero = uiState.hasHighMagnitudeSelected,
                    onDigitPressed = onDigitPressed,
                    onBackspace = onBackspace,
                    onClear = onClear,
                    onSwap = onSwapCurrencies,
                    onCopy = copyResultAction,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun QuickFavoritesStrip(
    favorites: List<CurrencyItem>,
    activeToCode: String?,
    onSelectFavorite: (String) -> Unit
) {
    if (favorites.isEmpty()) return

    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        contentPadding = PaddingValues(vertical = 0.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("quick_favorites_strip")
    ) {
        items(favorites, key = { it.info.code }) { item ->
            val isSelected = item.info.code == activeToCode
            Surface(
                onClick = { onSelectFavorite(item.info.code) },
                shape = RoundedCornerShape(50),
                color = if (isSelected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surface
                },
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    }
                ),
                shadowElevation = if (isSelected) 2.dp else 0.dp,
                modifier = Modifier.testTag("quick_fav_${item.info.code}")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = item.info.flagEmoji,
                        fontSize = 15.sp
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = item.info.code,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                    if (isSelected) {
                        Spacer(modifier = Modifier.width(3.dp))
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiaryContainer,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ConverterCardStack(
    uiState: CashUiState,
    formattedInput: String,
    formattedOutput: String,
    onSwapCurrencies: () -> Unit,
    onOpenPicker: (PickerTarget) -> Unit,
    onCopyResult: () -> Unit
) {
    var swapAngleTarget by remember { mutableFloatStateOf(0f) }
    val swapRotation by animateFloatAsState(
        targetValue = swapAngleTarget,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 450f),
        label = "swap_rotation"
    )
    val haptic = LocalHapticFeedback.current

    Box(modifier = Modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            CurrencySideCard(
                label = stringResource(R.string.label_from_currency),
                currency = uiState.fromCurrency,
                formattedAmount = formattedInput,
                isPrimaryInput = true,
                pickerTestTag = "select_from_currency_button",
                amountTestTag = "from_amount_text",
                pickerContentDescription = stringResource(R.string.cd_select_from_currency),
                onCurrencyClick = { onOpenPicker(PickerTarget.FROM) },
                onAmountClick = null,
                modifier = Modifier.weight(1f)
            )

            CurrencySideCard(
                label = stringResource(R.string.label_to_currency),
                currency = uiState.toCurrency,
                formattedAmount = formattedOutput,
                isPrimaryInput = false,
                pickerTestTag = "select_to_currency_button",
                amountTestTag = "to_amount_text",
                pickerContentDescription = stringResource(R.string.cd_select_to_currency),
                onCurrencyClick = { onOpenPicker(PickerTarget.TO) },
                onAmountClick = onCopyResult,
                modifier = Modifier.weight(1f)
            )
        }

        // Floating horizontal Swap Button centered cleanly between the top selector rows
        Surface(
            onClick = {
                swapAngleTarget += 180f
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSwapCurrencies()
            },
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shadowElevation = 6.dp,
            border = BorderStroke(3.dp, MaterialTheme.colorScheme.background),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 20.dp)
                .size(48.dp)
                .testTag("swap_currencies_button")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.SwapHoriz,
                    contentDescription = stringResource(R.string.action_swap),
                    modifier = Modifier
                        .size(22.dp)
                        .rotate(swapRotation)
                )
            }
        }
    }
}

@Composable
private fun CurrencySideCard(
    label: String,
    currency: CurrencyItem?,
    formattedAmount: String,
    isPrimaryInput: Boolean,
    pickerTestTag: String,
    amountTestTag: String,
    pickerContentDescription: String,
    onCurrencyClick: () -> Unit,
    onAmountClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val containerColor = if (isPrimaryInput) {
        MaterialTheme.colorScheme.surface
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val borderColor = if (isPrimaryInput) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }

    val symbolText = currency?.info?.symbol.orEmpty()
    val totalChars = formattedAmount.length + if (symbolText.isNotEmpty()) symbolText.length + 1 else 0
    val targetDigitSize = when {
        totalChars <= 5 -> 36.sp
        totalChars <= 7 -> 32.sp
        totalChars <= 9 -> 27.sp
        totalChars <= 11 -> 23.sp
        totalChars <= 14 -> 19.sp
        else -> 16.sp
    }
    var fittedDigitSize by remember(formattedAmount, symbolText, targetDigitSize) {
        androidx.compose.runtime.mutableStateOf(targetDigitSize)
    }

    val amountColor = if (isPrimaryInput) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.secondary
    }

    val annotatedAmount = remember(formattedAmount, symbolText, fittedDigitSize, amountColor) {
        buildAnnotatedString {
            withStyle(
                SpanStyle(
                    fontSize = fittedDigitSize,
                    fontWeight = FontWeight.ExtraBold,
                    color = amountColor,
                    letterSpacing = (-0.6).sp
                )
            ) {
                append(formattedAmount)
            }
            if (symbolText.isNotEmpty()) {
                withStyle(
                    SpanStyle(
                        fontSize = (fittedDigitSize.value * 0.58f).coerceAtLeast(12f).sp,
                        fontWeight = FontWeight.Bold,
                        color = amountColor.copy(alpha = 0.78f),
                        letterSpacing = 0.sp
                    )
                ) {
                    append(" $symbolText")
                }
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        border = BorderStroke(width = if (isPrimaryInput) 1.5.dp else 1.dp, color = borderColor),
        tonalElevation = if (isPrimaryInput) 2.dp else 0.dp,
        shadowElevation = if (isPrimaryInput) 2.dp else 0.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 7.dp, bottom = 10.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = if (isPrimaryInput) 10.dp else 16.dp,
                        end = if (isPrimaryInput) 16.dp else 10.dp
                    )
            ) {
                val headerCaption = buildString {
                    append(label.uppercase())
                    val name = currency?.info?.nameDe.orEmpty()
                    if (name.isNotBlank()) {
                        append(" · ")
                        append(name)
                    }
                }
                Text(
                    text = headerCaption,
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 0.4.sp,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    ),
                    color = if (isPrimaryInput) {
                        MaterialTheme.colorScheme.secondary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = if (isPrimaryInput) TextAlign.Start else TextAlign.End
                )

                // Currency Selector Button (unsized M3 Surface preserves 48dp touch target)
                Surface(
                    onClick = onCurrencyClick,
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(pickerTestTag)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = if (isPrimaryInput) Arrangement.Start else Arrangement.End,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        FlagBadge(
                            flagEmoji = currency?.info?.flagEmoji ?: "🌍",
                            currencyCode = currency?.info?.code ?: "---",
                            size = 26.dp,
                            highlighted = isPrimaryInput
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = currency?.info?.code ?: "---",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = MaterialTheme.typography.titleLarge.fontFamily,
                                fontSize = 15.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = pickerContentDescription,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Hero Amount Display (uses full card width, unobstructed by swap button above)
            Box(
                contentAlignment = if (isPrimaryInput) Alignment.CenterStart else Alignment.CenterEnd,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp)
                    .then(
                        if (onAmountClick != null) {
                            Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onAmountClick)
                                .padding(top = 4.dp, bottom = 2.dp)
                        } else {
                            Modifier.padding(top = 4.dp, bottom = 2.dp)
                        }
                    )
            ) {
                Text(
                    text = annotatedAmount,
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontSize = fittedDigitSize,
                        lineHeight = (fittedDigitSize.value + 4f).sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFeatureSettings = "tnum"
                    ),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Clip,
                    textAlign = if (isPrimaryInput) TextAlign.Start else TextAlign.End,
                    onTextLayout = { result ->
                        if (result.didOverflowWidth && fittedDigitSize.value > 13f) {
                            fittedDigitSize = (fittedDigitSize.value - 2f).coerceAtLeast(13f).sp
                        }
                    },
                    modifier = Modifier.testTag(amountTestTag)
                )
            }
        }
    }
}

@Composable
private fun ExchangeRateDualRow(uiState: CashUiState) {
    val fromCode = uiState.fromCurrency?.info?.code ?: return
    val toCode = uiState.toCurrency?.info?.code ?: return

    val forwardRateText = remember(fromCode, toCode, uiState.unitRate) {
        CurrencyFormatter.formatSmartPairEquality(
            fromCode = fromCode,
            toCode = toCode,
            unitRate = uiState.unitRate
        )
    }
    val reverseRateText = remember(fromCode, toCode, uiState.inverseUnitRate) {
        CurrencyFormatter.formatSmartPairEquality(
            fromCode = toCode,
            toCode = fromCode,
            unitRate = uiState.inverseUnitRate
        )
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("exchange_rate_banner")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Text(
                text = forwardRateText,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFamily = MaterialTheme.typography.titleLarge.fontFamily,
                    fontSize = 12.sp
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Start,
                modifier = Modifier
                    .weight(1f)
                    .testTag("forward_rate_text")
            )

            Icon(
                imageVector = Icons.Rounded.SwapHoriz,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier
                    .padding(horizontal = 6.dp)
                    .size(16.dp)
            )

            Text(
                text = reverseRateText,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFamily = MaterialTheme.typography.titleLarge.fontFamily,
                    fontSize = 12.sp
                ),
                color = MaterialTheme.colorScheme.secondary,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.End,
                modifier = Modifier
                    .weight(1f)
                    .testTag("reverse_rate_text")
            )
        }
    }
}

@Composable
private fun CurrencyNumpad(
    highlightTripleZero: Boolean,
    onDigitPressed: (String) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onSwap: () -> Unit,
    onCopy: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val keyHeight = 54.dp
    val spacing = 6.dp

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("currency_numpad")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(spacing),
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
        ) {
            // Row 1: 7 8 9 Backspace
            Row(horizontalArrangement = Arrangement.spacedBy(spacing)) {
                NumpadDigitKey("7", Modifier.weight(1f).height(keyHeight)) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onDigitPressed("7")
                }
                NumpadDigitKey("8", Modifier.weight(1f).height(keyHeight)) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onDigitPressed("8")
                }
                NumpadDigitKey("9", Modifier.weight(1f).height(keyHeight)) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onDigitPressed("9")
                }
                NumpadIconKey(
                    icon = Icons.AutoMirrored.Rounded.Backspace,
                    contentDescription = stringResource(R.string.action_backspace),
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    tag = "numpad_backspace",
                    modifier = Modifier.weight(1f).height(keyHeight)
                ) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onBackspace()
                }
            }

            // Row 2: 4 5 6 Clear
            Row(horizontalArrangement = Arrangement.spacedBy(spacing)) {
                NumpadDigitKey("4", Modifier.weight(1f).height(keyHeight)) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onDigitPressed("4")
                }
                NumpadDigitKey("5", Modifier.weight(1f).height(keyHeight)) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onDigitPressed("5")
                }
                NumpadDigitKey("6", Modifier.weight(1f).height(keyHeight)) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onDigitPressed("6")
                }
                NumpadActionTextKey(
                    text = "C",
                    contentDescription = stringResource(R.string.action_clear),
                    containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f),
                    contentColor = MaterialTheme.colorScheme.error,
                    tag = "numpad_clear",
                    modifier = Modifier.weight(1f).height(keyHeight)
                ) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onClear()
                }
            }

            // Row 3: 1 2 3 Swap
            Row(horizontalArrangement = Arrangement.spacedBy(spacing)) {
                NumpadDigitKey("1", Modifier.weight(1f).height(keyHeight)) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onDigitPressed("1")
                }
                NumpadDigitKey("2", Modifier.weight(1f).height(keyHeight)) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onDigitPressed("2")
                }
                NumpadDigitKey("3", Modifier.weight(1f).height(keyHeight)) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onDigitPressed("3")
                }
                NumpadIconKey(
                    icon = Icons.Rounded.SwapHoriz,
                    contentDescription = stringResource(R.string.action_swap),
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    tag = "numpad_swap",
                    modifier = Modifier.weight(1f).height(keyHeight)
                ) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSwap()
                }
            }

            // Row 4: 000 | 0 | , | Copy
            Row(horizontalArrangement = Arrangement.spacedBy(spacing)) {
                val tripleZeroBg = if (highlightTripleZero) {
                    MaterialTheme.colorScheme.secondary
                } else {
                    MaterialTheme.colorScheme.secondaryContainer
                }
                val tripleZeroFg = if (highlightTripleZero) {
                    MaterialTheme.colorScheme.onSecondary
                } else {
                    MaterialTheme.colorScheme.onSecondaryContainer
                }

                NumpadActionTextKey(
                    text = "000",
                    contentDescription = stringResource(R.string.action_triple_zero),
                    containerColor = tripleZeroBg,
                    contentColor = tripleZeroFg,
                    tag = "numpad_000",
                    modifier = Modifier.weight(1f).height(keyHeight)
                ) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onDigitPressed("000")
                }
                NumpadDigitKey("0", Modifier.weight(1f).height(keyHeight)) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onDigitPressed("0")
                }
                NumpadActionTextKey(
                    text = ",",
                    contentDescription = "Komma",
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    tag = "numpad_decimal",
                    modifier = Modifier.weight(1f).height(keyHeight)
                ) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onDigitPressed(".")
                }
                NumpadIconKey(
                    icon = Icons.Rounded.ContentCopy,
                    contentDescription = stringResource(R.string.action_copy_result),
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    tag = "numpad_copy",
                    modifier = Modifier.weight(1f).height(keyHeight)
                ) {
                    onCopy()
                }
            }
        }
    }
}

@Composable
private fun NumpadDigitKey(
    digit: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 1.dp,
        modifier = modifier.testTag("numpad_$digit")
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = digit,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = MaterialTheme.typography.titleLarge.fontFamily
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun NumpadActionTextKey(
    text: String,
    contentDescription: String,
    containerColor: Color,
    contentColor: Color,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(15.dp),
        color = containerColor,
        modifier = modifier
            .testTag(tag)
            .semantics { semanticsContentDescription = contentDescription }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = text,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = if (text == "000") 19.sp else 22.sp
                ),
                color = contentColor
            )
        }
    }
}

@Composable
private fun NumpadIconKey(
    icon: ImageVector,
    contentDescription: String,
    containerColor: Color,
    contentColor: Color,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(15.dp),
        color = containerColor,
        modifier = modifier.testTag(tag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = contentColor,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}
