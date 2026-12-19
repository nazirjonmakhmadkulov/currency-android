package com.developer.converter

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.developer.designsystem.components.EmptyState
import com.developer.designsystem.components.FintechHeader
import com.developer.designsystem.components.FlagImage
import com.developer.designsystem.components.HeaderIconButton
import com.developer.designsystem.components.PrimaryButton

@Composable
fun ConverterScreen(
    onEditCurrencies: () -> Unit,
    viewModel: ConverterViewModel = hiltViewModel(),
) {
    val currencies by viewModel.currencies.collectAsStateWithLifecycle()
    val converted by viewModel.foreignCurrencyState.collectAsStateWithLifecycle(initialValue = emptyList())
    val tjsValue by viewModel.nationalCurrencyState.collectAsStateWithLifecycle(initialValue = "")
    var focusedId by remember { mutableStateOf<Int?>(null) }
    var input by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val items = if (converted.isNotEmpty()) converted else currencies

    LaunchedEffect(focusedId) {
        if (focusedId != null) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    fun submit(id: Int, raw: String) {
        val amount = raw.toDoubleOrNull() ?: 0.0
        if (id == 0) {
            viewModel.submitConverterInput(0, amount, 1, 0.0)
        } else {
            val base = currencies.firstOrNull { it.id == id } ?: return
            val rate = (base.value2.ifBlank { base.value }).replace(',', '.').toDoubleOrNull() ?: return
            viewModel.submitConverterInput(id, amount, base.nominal, rate)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        FintechHeader(
            title = stringResource(R.string.currency_converter),
            actions = {
                HeaderIconButton(
                    iconRes = R.drawable.ic_edit,
                    contentDescription = stringResource(R.string.edit_converter),
                    onClick = onEditCurrencies,
                )
            },
        )
        if (currencies.isEmpty()) {
            EmptyState(
                title = stringResource(R.string.converter_empty),
                message = stringResource(R.string.picker_subtitle),
                modifier = Modifier.padding(top = 32.dp),
                action = {
                    PrimaryButton(
                        text = stringResource(R.string.choose_currencies),
                        onClick = onEditCurrencies,
                        modifier = Modifier.fillMaxWidth(0.8f),
                    )
                },
            )
            return@Column
        }
        ConverterAmountCard(
            flag = "TJS",
            code = "TJS",
            name = stringResource(R.string.tjs_name),
            displayValue = tjsValue.ifBlank { "0.0" },
            highlighted = true,
            isFocused = focusedId == 0,
            input = input,
            focusRequester = focusRequester,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp),
            onClick = {
                focusManager.clearFocus()
                focusedId = 0
                input = ""
                submit(0, "")
            },
            onInputChange = { raw ->
                val sanitized = sanitizeAmount(raw)
                input = sanitized
                submit(0, sanitized)
            },
            onFocusLost = {
                if (focusedId == 0) {
                    focusedId = null
                    input = ""
                }
            },
            onDone = {
                focusManager.clearFocus()
                focusedId = null
                input = ""
            },
        )
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(items, key = { it.id }) { currency ->
                val display = converted.firstOrNull { it.id == currency.id }?.value ?: "0.0"
                val isFocused = focusedId == currency.id
                ConverterAmountCard(
                    flag = currency.charCode,
                    code = currency.charCode,
                    name = currency.name,
                    displayValue = display,
                    highlighted = false,
                    isFocused = isFocused,
                    input = input,
                    focusRequester = focusRequester,
                    onClick = {
                        focusManager.clearFocus()
                        focusedId = currency.id
                        input = ""
                        submit(currency.id, "")
                    },
                    onInputChange = { raw ->
                        val sanitized = sanitizeAmount(raw)
                        input = sanitized
                        submit(currency.id, sanitized)
                    },
                    onFocusLost = {
                        if (focusedId == currency.id) {
                            focusedId = null
                            input = ""
                        }
                    },
                    onDone = {
                        focusManager.clearFocus()
                        focusedId = null
                        input = ""
                    },
                )
            }
        }
    }
}

@Composable
private fun ConverterAmountCard(
    flag: String,
    code: String,
    name: String,
    displayValue: String,
    highlighted: Boolean,
    isFocused: Boolean,
    input: String,
    focusRequester: FocusRequester,
    onClick: () -> Unit,
    onInputChange: (String) -> Unit,
    onFocusLost: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(20.dp)
    val background = if (highlighted) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerLowest
    }
    val contentColor = if (highlighted) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val secondaryColor = if (highlighted) {
        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    var hadFocus by remember { mutableStateOf(false) }
    val borderColor = if (isFocused) {
        MaterialTheme.colorScheme.primary
    } else if (highlighted) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(background)
            .border(if (isFocused) 2.dp else 1.dp, borderColor, shape)
            .then(if (isFocused) Modifier else Modifier.clickable(onClick = onClick))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FlagImage(charCode = flag)
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = code,
                style = MaterialTheme.typography.titleLarge,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (name.isNotBlank()) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.bodySmall,
                    color = secondaryColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        if (isFocused) {
            BasicTextField(
                value = input,
                onValueChange = onInputChange,
                singleLine = true,
                textStyle = TextStyle(
                    color = contentColor,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.End,
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { onDone() }),
                modifier = Modifier
                    .width(150.dp)
                    .focusRequester(focusRequester)
                    .onFocusChanged { state ->
                        if (state.isFocused) {
                            hadFocus = true
                        } else if (hadFocus) {
                            hadFocus = false
                            onFocusLost()
                        }
                    },
                decorationBox = { innerTextField ->
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.CenterEnd,
                    ) {
                        if (input.isEmpty()) {
                            Text(
                                text = "0.0",
                                style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
                                color = secondaryColor,
                                textAlign = TextAlign.End,
                            )
                        }
                        innerTextField()
                    }
                },
            )
        } else {
            Text(
                text = displayValue,
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
                color = if (displayValue == "0.0") secondaryColor else contentColor,
                maxLines = 1,
                textAlign = TextAlign.End,
                modifier = Modifier.width(150.dp),
            )
        }
    }
}

private fun sanitizeAmount(raw: String): String {
    val normalized = raw.replace(',', '.').filter { it.isDigit() || it == '.' }.take(12)
    val firstDot = normalized.indexOf('.')
    if (firstDot == -1) return normalized
    return normalized.substring(0, firstDot + 1) + normalized.substring(firstDot + 1).filter { it != '.' }
}
